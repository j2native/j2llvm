package j2llvm;

import module java.base;

/**
 * The state of one method while it is translated. Stack entries, locals and objects all live in allocas; LLVM's first pass turns them
 * into registers, so no data-flow analysis is needed here. An object on the stack is a pointer to its bytes, wherever they are.
 */
abstract class Emit {
	final Compiler c;
	final World w;
	final Method m;
	final StringBuilder body = new StringBuilder();
	final Map<String, String> slots = new TreeMap<>();
	final Map<String, Integer> blocks = new TreeMap<>();
	final List<Ty> stack = new ArrayList<>();
	final Map<Integer, Ty> locals = new TreeMap<>();
	final Map<Integer, String> lent = new HashMap<>();   // lent: objects that stay in the caller's memory
	int tmp, line; boolean open = true;

	Emit(Compiler c, Method m) { this.c = c; this.w = c.w; this.m = m; }
	/** The classes that reach a place grow by those of this value. */
	void flows(String place, Ty t) { if (t.cls != null) c.flows.add(place, t.can); }

	void ln(String s) { body.append("  ").append(s).append('\n'); }
	void mark(String label) { body.append(label).append(":\n"); open = true; }
	void end(String s) { ln(s); open = false; }
	String let(String s) { var r = "%t" + tmp++; ln(r + " = " + s); return r; }
	String slot(String n, String ll) { var s = "%" + n + "_" + ll; slots.put(s, ll); return s; }
	String block(String n, int size) { blocks.merge("%" + n, Math.max(size, 8), Math::max); return "%" + n; }
	String fresh(int size) { return block("o" + tmp++, size); }
	String at(String p, Object offset) { return let("getelementptr inbounds i8, ptr " + p + ", i64 " + offset); }
	/** Source and target may be the same place, or one inside the other. */
	void copy(String to, String from, int size) {
		c.declare("llvm.memmove.p0.p0.i64", "void", "ptr, ptr, i64, i1");
		ln("call void @llvm.memmove.p0.p0.i64(ptr align 8 " + to + ", ptr align 4 " + from + ", i64 " + size + ", i1 false)");
	}

	void push(Ty t, String v) { ln("store " + t.ll + " " + v + ", ptr " + slot("s" + stack.size(), t.ll)); stack.add(t); }
	String top(int depth, Ty t) { return let("load " + t.ll + ", ptr " + slot("s" + depth, t.ll)); }
	Val pop() { var t = stack.removeLast(); return new Val(t, top(stack.size(), t)); }
	String num() { return pop().v(); }
	void replace(int depth, Ty t, String v) { ln("store ptr " + v + ", ptr " + slot("s" + depth, "ptr")); stack.set(depth, t); }

	/** Stops the program, with Java's own words for what went wrong. */
	void stop(String text) {
		if (w.heap) { var at = text.indexOf(": "); fail(at < 0 ? text : text.substring(0, at), at < 0 ? null : text.substring(at + 2)); return; }
		ln("call void " + c.stop(c.where(m, line) + ": " + text, this) + " noreturn"); end("unreachable"); }
	/** Throws an exception of the runtime's own, with a heap. */
	abstract void fail(String type, String message);
	/** Goes on only when ok is true. */
	void need(String ok, String otherwise) { need(ok, () -> stop(otherwise)); }
	void need(String ok, Runnable otherwise) {
		if (ok.equals("true")) return;
		var n = tmp++; ln("br i1 " + ok + ", label %K" + n + ", label %F" + n + (w.heap ? ", !prof !0" : "")); mark("F" + n); otherwise.run(); if (open) end("br label %K" + n); mark("K" + n);
	}
	/** A yes or no that can be worked out only when the condition holds; "false" otherwise. */
	String when(String condition, java.util.function.Supplier<String> value) {
		var n = tmp++; var r = slot("w" + n, "i1"); ln("store i1 false, ptr " + r); ln("br i1 " + condition + ", label %W" + n + ", label %X" + n);
		mark("W" + n); ln("store i1 " + value.get() + ", ptr " + r); end("br label %X" + n); mark("X" + n); return let("load i1, ptr " + r);
	}

	/** A table can be null, and LLVM may assume that nobody reads through null. */
	void exists(String table) { need(let("icmp ne ptr " + table + ", null"), "java.lang.NullPointerException"); }

	Refusal shared(Ty t, String how) {
		var lambda = t.cls.contains("$L") ? t.cls : m.owner().contains("$L") ? m.owner() : null; if (lambda == null) return new Refusal(Rule.SHARED, w.title(t.cls), how);
		return new Refusal(Rule.SHARED, w.fields(lambda).map(f -> World.name(f.fieldTypeSymbol())).filter(w::changing).findFirst().map(w::title).orElse(w.title(t.cls)), "captured by a lambda");
	}
	boolean object(Ty t) { return w.kind(t) == Kind.VALUE; }
	boolean changing(Ty t) { return object(t) && w.changing(t.cls); }

	/** Checks that a value may go where a 'to' is expected: null, an Address or a string cannot stand for an object. */
	void fits(Ty t, String to, String how) {
		var a = w.kind(t); var b = w.kind(to);
		if (a == Kind.NULL) { if (b == Kind.VALUE) throw new Refusal(Rule.NULL, how); if (to.equals(World.ADDRESS) && w.strict(m.owner())) throw new Refusal(Rule.POINTER, "null for an Address, " + how); return; }
		if (a == Kind.THROWN && b != a || a == Kind.TEXT && b != a || b == Kind.TEXT && a != b) throw new Refusal(Rule.STRING, how);
		if (a == Kind.POINTER && b != a) throw new Refusal(Rule.POINTER, how);
		if (a == Kind.TABLE && b != a) throw new Refusal(Rule.ARRAY, "used as an object, " + how);
		if (a == Kind.OBJECT && b == Kind.POINTER) throw new Refusal(Rule.POINTER, how);
		if (a != Kind.VALUE) return;
		if (t.from == Ty.THIS) throw new Refusal(Rule.THIS, World.dotted(m.owner()));
		if (w.changing(t.cls) && !w.changing(to)) throw shared(t, "known only as " + World.dotted(to) + ", " + how);
	}

	/** The other side may copy more bytes than this object has: then it moves to a place with enough room. */
	String widened(Val v, int size) {
		if (size <= v.t().size || changing(v.t())) return v.v();
		var b = fresh(size); copy(b, v.v(), v.t().size); return b;
	}

	void load(int k) {
		var t = locals.get(k);
		switch (w.kind(t)) {
			case VALUE -> push(t, lent.getOrDefault(k, "%l" + k)); case THROWN -> push(t, "null"); default -> push(t, let("load ptr, ptr " + slot("l" + k, "ptr")));
		}
	}
	void store(int k) {
		var v = pop(); var t = v.t();
		switch (w.kind(t)) {
			case VALUE -> {
				if (t.from == Ty.THIS) throw new Refusal(Rule.THIS, World.dotted(m.owner()));
				if (changing(t) && (!t.fresh || k < params())) throw shared(t, "stored in a second variable");
				detach(k, changing(t)); copy(block("l" + k, t.size), v.v(), t.size); locals.put(k, t.from(k));
			}
			case THROWN -> locals.put(k, t);
			default -> { ln("store ptr " + v.v() + ", ptr " + slot("l" + k, "ptr")); locals.put(k, t); }
		}
	}
	abstract int params();

	/** A local is about to change while its old object is still waiting on the stack, as in f(a, a = b): the old one moves away first. */
	private void detach(int k, boolean changing) {
		for (int i = 0; i < stack.size(); i++) {
			var t = stack.get(i); if (!object(t) || t.from != k && !(changing && t.from == Ty.UNKNOWN)) continue;
			if (changing(t)) throw shared(t, "replaced while it is in use");
			var b = fresh(t.size); copy(b, top(i, t), t.size); replace(i, t.from(Ty.TEMP), b);
		}
	}
	/** Before a jump: every object on the stack moves to the block of its depth, so that all ways into a label agree. */
	void settle() {
		for (int i = 0; i < stack.size(); i++) {
			var t = stack.get(i);
			if (!object(t) || t.site != 0 || changing(t)) continue;
			var b = block("b" + i, t.size);
			copy(b, top(i, t), t.size);
			replace(i, t.from(Ty.TEMP), b);
		}
	}
}
