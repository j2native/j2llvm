package j2llvm;

import module java.base;

/** From a call to its targets. Every class is known, so a call through an interface is a switch over the class number with a direct call in each arm. */
abstract class Dispatch extends Builtins {
	Dispatch(Compiler c, Method m) { super(c, m); }

	/** A call whose target is known. The result, when it is an object, is written into memory of the caller: 'into', or a new place. */
	void direct(Method t, MethodTypeDesc d, String into, Val self, Val... args) {
		if (t == null) throw new Refusal(Rule.UNSUPPORTED, "a call to a method without a body");
		if (builtin(t, d, self, args)) return;
		if (self != null && changing(self.t()) && !w.changing(t.owner())) throw shared(self.t(), "known only as " + World.dotted(t.owner()) + " in " + t.name());
		var here = t.key() + "#"; if (self != null) flows(here + "this", self.t()); for (int k = 0; k < args.length; k++) flows(here + k, args[k].t());
		var list = new StringJoiner(", ", "(", ")");
		var r = c.layout.of(d.returnType(), here + "r");
		var held = r != null && object(r);
		var out = !held ? null : into != null ? into : fresh(r.size);
		if (held) list.add("ptr noalias " + out);
		if (self != null) list.add("ptr " + (t.name().equals("<init>") || !object(self.t()) ? self.v() : widened(self, c.layout.room(c.flows.get(here + "this")))));
		var dots = t.is(AccessFlag.NATIVE) ? Dots.before(t) : -1;
		for (int k = 0; k < args.length; k++) {
			var p = d.parameterType(k);
			list.add(p.isPrimitive() ? t.is(AccessFlag.NATIVE) ? dots >= 0 && k >= dots ? behind(args[k]) : given(p, args[k]) : args[k].t().ll + " " + args[k].v() : "ptr " + (object(args[k].t()) ? widened(args[k], c.layout.of(p, here + k).size) : args[k].v()));
		}
		var f = t.is(AccessFlag.NATIVE) ? c.imported(t) : t.symbol(); if (!t.is(AccessFlag.NATIVE)) c.need(t, this);
		if (held) {
			ln("call void " + f + list); push(r.fresh(changing(r)), out);
		} else if (w.heap && !t.is(AccessFlag.NATIVE)) { var v = tried(t, r == null ? null : r.ll, f + list); if (r != null) push(r, v); }
		else if (r == null) ln("call void " + f + list); else { push(r, let("call " + r.ll + " " + f + list)); if (t.is(AccessFlag.NATIVE)) narrowed(d.returnType()); }
	}
	/** A number as C takes it. */
	String given(ClassDesc d, Val v) { var small = c.small(d); return small == null ? v.t().ll + " " + v.v() : small + " " + let("trunc i32 " + v.v() + " to " + small.substring(0, small.indexOf(' '))); }
	/** A number in the place of the dots in printf(format, ...). C makes a double of a float there, and an int of everything smaller. */
	private String behind(Val v) { return v.t().ll.equals("float") ? "double " + let("fpext float " + v.v() + " to double") : v.t().ll + " " + v.v(); }
	/** C leaves the upper bits of a small result undefined. */
	void narrowed(ClassDesc d) { if (stack.getLast() == Ty.I32) convert(TypeKind.INT, d.equals(ConstantDescs.CD_boolean) ? TypeKind.BYTE : TypeKind.from(d)); }

	@Override void virtual(String owner, String name, MethodTypeDesc d, Val self, Val... args) {
		var sig = name + d.descriptorString(); var targets = new LinkedHashMap<String, Method>();
		for (var k : self.t().can) {
			var t = w.resolve(k, sig); if (t == null) throw new Refusal(Rule.UNSUPPORTED, World.dotted(k) + " has no body for " + name); targets.put(k, t);
		}
		var can = new TreeSet<String>();
		targets.values().forEach(t -> { if (c.banned(t) == null) can.addAll(c.flows.get(t.key() + "#r")); });
		var r = d.returnType().isPrimitive() ? c.layout.of(d.returnType(), "") : c.layout.ref(World.name(d.returnType()), can);
		var bad = targets.values().stream().map(c::banned).filter(java.util.Objects::nonNull).toList();
		if (targets.isEmpty() && w.heap) { end("unreachable"); mark("U" + tmp++); if (r != null) push(r, r.ll.equals("ptr") ? "null" : r.real() ? "0.0" : "0"); return; }
		if (targets.isEmpty()) {
			var t = w.resolve(owner, sig);
			if (t != null && c.banned(t) != null && !w.isInterface(owner) && !owner.equals(World.OBJECT)) throw c.banned(t);
			ln("call void @llvm.trap()");
			c.declare("llvm.trap", "void", "");
			if (r != null) push(r, r.ll.equals("ptr") ? "null" : r.real() ? "0.0" : "0");
			return;
		}
		if (bad.size() == targets.size() || w.heap && !bad.isEmpty()) throw bad.getFirst(); if (w.heap) { choose(targets, d, r, self, args); return; }
		if (targets.values().stream().map(Method::key).distinct().count() == 1) { direct(targets.firstEntry().getValue(), d, null, self, args); return; }
		var id = classOf(self.v()); var n = tmp++; var out = r != null && object(r) ? fresh(r.size) : null; var depth = stack.size(); var arms = new StringBuilder();
		targets.forEach((k, t) -> arms.append(" i32 ").append(w.id(k)).append(", label %V").append(n).append('_').append(w.id(k)));
		ln("switch i32 " + id + ", label %V" + n + "_none [" + arms + " ]"); mark("V" + n + "_none"); ln("unreachable");
		targets.forEach((k, t) -> {
			mark("V" + n + "_" + w.id(k)); while (stack.size() > depth) stack.removeLast();
			if (c.banned(t) != null) stop("java.lang.UnsupportedOperationException: " + name + " of a " + World.dotted(k)); else {
				direct(t, d, out, new Val(self.t().as(k, Set.of(k)), self.v()), args); ln("br label %V" + n + "_end");
			}
		});
		mark("V" + n + "_end"); while (stack.size() > depth) stack.removeLast(); if (r != null) stack.add(r.fresh(changing(r)));
	}

	/** One arm for each method, however many classes lead to it. */
	private void choose(Map<String, Method> targets, MethodTypeDesc d, Ty r, Val self, Val[] args) {
		var arms = new LinkedHashMap<String, List<String>>(); targets.forEach((k, t) -> arms.computeIfAbsent(t.key(), _ -> new ArrayList<>()).add(k)); var n = tmp++; var depth = stack.size();
		if (arms.size() == 1) { direct(targets.values().iterator().next(), d, null, self, args); return; }
		var cases = new StringBuilder(); var i = 0; for (var a : arms.values()) { for (var k : a) cases.append(" i32 ").append(w.id(k)).append(", label %V").append(n).append('_').append(i); i++; }
		ln("switch i32 " + classOf(self.v()) + ", label %V" + n + "_none [" + cases + " ]"); mark("V" + n + "_none"); ln("unreachable"); i = 0;
		for (var a : arms.values()) {
			mark("V" + n + "_" + i++); while (stack.size() > depth) stack.removeLast();
			direct(targets.get(a.getFirst()), d, null, new Val(self.t().as(a.getFirst(), new TreeSet<>(a)), self.v()), args); ln("br label %V" + n + "_end");
		}
		mark("V" + n + "_end"); while (stack.size() > depth) stack.removeLast(); if (r != null) stack.add(r);
	}
}
