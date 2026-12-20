package j2llvm;

import module java.base;

/** Exceptions with a heap: an object that travels back as a second result of every method that can fail, until a handler takes it. */
abstract class Raising extends Emit {
	List<ExceptionCatch> around = List.of();          // the handlers of the instruction that is being translated, the innermost first

	Raising(Compiler c, Method m) { super(c, m); }

	/** Whether someone up the line of callers may want to know; if not, an exception ends the program here. */
	boolean heard() { return !c.flows.get(m.key() + "#h").isEmpty(); }
	/** Whether this method can fail: then its result comes with a pointer to the exception, or null. */
	static boolean fails(Compiler c, Method t) { return !c.flows.get(t.key() + "#x").isEmpty(); }
	static String both(String result) { return result == null ? "ptr" : "{ " + result + ", ptr }"; }
	abstract String result();
	abstract void caught(Label handler, String x, Set<String> can);
	abstract String is(Val o, String wanted);

	/** Sends an exception on its way: to the handlers around this place that take it, and what is left out of the method. */
	void raise(Val x) {
		var rest = x.t().can;
		for (var h : around) {
			var type = h.catchType().map(ClassEntry::asInternalName).orElse(World.OBJECT);
			var taken = rest.stream().filter(k -> w.supers(k).contains(type)).collect(Collectors.toCollection(TreeSet::new));
			if (taken.isEmpty()) continue; if (taken.size() == rest.size()) { caught(h.handler(), x.v(), taken); return; }
			var n = tmp++; ln("br i1 " + is(new Val(x.t().as(World.THROWABLE, rest), x.v()), type) + ", label %C" + n + ", label %D" + n); mark("C" + n);
			caught(h.handler(), x.v(), taken); mark("D" + n);
			rest = new TreeSet<>(rest); rest.removeAll(taken);
		}
		if (rest.isEmpty()) { end("unreachable"); return; }
		if (!heard()) { last(new Val(x.t().as(World.THROWABLE, rest), x.v())); end("unreachable"); return; }
		c.flows.add(m.key() + "#x", rest); var r = result();
		if (r == null) end("ret ptr " + x.v()); else end("ret " + both(r) + " " + let("insertvalue " + both(r) + " poison, ptr " + x.v() + ", 1"));
	}
	/** Nobody will take it: says what happened and ends the program. */
	abstract void last(Val x);

	/** A call to a method that may fail, and what it gives when it does not. */
	String tried(Method t, String result, String call) {
		var can = c.flows.get(t.key() + "#x"); if (!around.isEmpty() || heard()) c.flows.add(t.key() + "#h", Set.of("heard"));
		if (can.isEmpty()) { if (result == null) { ln("call void " + call); return null; } return let("call " + result + " " + call); }
		var got = let("call " + both(result) + " " + call); var x = result == null ? got : let("extractvalue " + both(result) + " " + got + ", 1");
		need(let("icmp eq ptr " + x + ", null"), () -> raise(new Val(c.layout.ref(World.THROWABLE, can), x)));
		return result == null ? null : let("extractvalue " + both(result) + " " + got + ", 0");
	}
	/** The end of a method that went well. */
	void done(String result, String value) {
		if (!fails(c, m)) end(result == null ? "ret void" : "ret " + result + " " + value);
		else if (result == null) end("ret ptr null");
		else end("ret " + both(result) + " " + let("insertvalue " + both(result) + " { " + result + " poison, ptr null }, " + result + " " + value + ", 0"));
	}
}
