package j2llvm;

import module java.base;

/** Calls. Every class is known, so a call through an interface is a switch over the class number with a direct call in each arm. */
abstract class Calls extends Pointers {
	static final Map<String, String> DIRECT = new HashMap<>();          // methods that are one LLVM operation
	static {
		for (var t : List.of("I i32", "J i64")) {
			var p = t.split(" ");
			for (var e : Map.of("max", "smax", "min", "smin").entrySet())
				DIRECT.put("java/lang/Math." + e.getKey() + "(" + p[0] + p[0] + ")" + p[0], e.getValue() + "." + p[1]);
			DIRECT.put("java/lang/Math.abs(" + p[0] + ")" + p[0], "abs." + p[1]);
		}
		for (var t : List.of("F f32", "D f64")) {
			var p = t.split(" ");
			for (var e : Map.of("max", "maximum", "min", "minimum").entrySet())
				DIRECT.put("java/lang/Math." + e.getKey() + "(" + p[0] + p[0] + ")" + p[0], e.getValue() + "." + p[1]);
			DIRECT.put("java/lang/Math.abs(" + p[0] + ")" + p[0], "fabs." + p[1]);
		}
		DIRECT.put("java/lang/Math.sqrt(D)D", "sqrt.f64");
		for (var t : List.of("Integer (I) i32", "Long (J) i64")) {
			var p = t.split(" ");
			for (var e : Map.of("bitCount", "ctpop", "numberOfLeadingZeros", "ctlz", "numberOfTrailingZeros", "cttz").entrySet())
				DIRECT.put("java/lang/" + p[0] + "." + e.getKey() + p[1] + "I", e.getValue() + "." + p[2]);
			DIRECT.put("java/lang/" + p[0] + ".reverseBytes" + p[1] + p[1].charAt(1), "bswap." + p[2]);
		}
		for (var t : List.of("Float.floatToRawIntBits(F)I", "Float.intBitsToFloat(I)F", "Double.doubleToRawLongBits(D)J", "Double.longBitsToDouble(J)D"))
			DIRECT.put("java/lang/" + t, "bitcast");
	}

	Calls(Compiler c, Method m) { super(c, m); }

	@Override void invoke(Opcode op, String owner, String name, MethodTypeDesc d) {
		if (owner.equals(World.ADDRESS)) { address(name, d); return; }
		if (owner.equals("j2llvm/rt/Here")) { here(name); return; }
		if (owner.startsWith("[") && !w.heap) throw new Refusal(Rule.ARRAY, name + " of an array");
		if (w.function(owner)) { through(op, owner, name, d); return; }
		var args = new Val[d.parameterCount()]; for (int k = args.length - 1; k >= 0; k--) args[k] = pop();
		invoked(op, owner, name, d, op == Opcode.INVOKESTATIC ? null : pop(), args);
	}
	@Override void invoked(Opcode op, String owner, String name, MethodTypeDesc d, Val self, Val... args) {
		var sig = name + d.descriptorString(); if (owner.equals("j2llvm/rt/Sys")) owner += c.target.windows() ? "Windows" : "Linux";
		if (w.heap) { onHeap(op, owner, name, d, self, args); return; } if (texts(owner, sig, self, args)) return;
		if (owner.equals("java/util/Objects") && name.equals("requireNonNull")) {          // the message, or the function that would make it, does not matter
			if (w.kind(args[0].t()) == Kind.NULL) throw new Refusal(Rule.NULL, name); if (w.kind(args[0].t()) == Kind.TEXT) exists(args[0].v());
			push(args[0].t(), args[0].v()); return;
		}
		var thrown = name.equals("<init>") && w.kind(owner) == Kind.THROWN || owner.equals(World.BUILDER);          // text for an exception: what is in it does not matter
		var known = op == Opcode.INVOKESTATIC ? w.resolve(owner, sig) : null; var toC = known != null && known.is(AccessFlag.NATIVE);          // C takes null as address 0
		for (int k = 0; k < args.length && !thrown; k++) if (args[k].t().cls != null && !(toC && w.kind(args[k].t()) == Kind.NULL)) fits(args[k].t(), World.name(d.parameterType(k)), "passed to " + name);
		if (name.equals("<init>")) { construct(owner, sig, d, self, args); return; }
		if (owner.equals(World.BUILDER) && (name.equals("append") || name.equals("toString"))) { push(joined("?"), "null"); return; }
		if (self != null) switch (w.kind(self.t())) {
			case NULL -> throw new Refusal(Rule.NULL, "calling " + name);
			case THROWN -> throw new Refusal(Rule.STRING, name + " of " + World.dotted(self.t().cls));
			default -> { if (self.t().from == Ty.THIS) throw new Refusal(Rule.THIS, World.dotted(m.owner())); }
		}
		if (self == null && name.equals("values") && args.length == 0 && w.isEnum(owner)) {
			var all = c.constants(owner);
			var what = World.dotted(owner) + ".values()";
			var v = c.data.table(all, World.name(d.returnType()), what);
			push(c.layout.ref(World.name(d.returnType()), c.data.elements(all, what)), v);
			return;
		}
		if (owner.equals("java/util/Objects") && (name.equals("equals") || name.equals("hashCode"))) {
			virtual(World.OBJECT, name, name.equals("equals") ? MethodTypeDesc.of(d.returnType(), ConstantDescs.CD_Object) : MethodTypeDesc.of(d.returnType()), args[0], Arrays.copyOfRange(args, 1, args.length));
			return;
		}
		var target = w.resolve(owner, sig); if (target == null && w.ours.contains(owner)) throw new Refusal(Rule.LIBRARY, World.dotted(owner) + "." + name);
		if (op == Opcode.INVOKESTATIC || op == Opcode.INVOKESPECIAL || target != null && (target.is(AccessFlag.PRIVATE) || target.is(AccessFlag.FINAL))) direct(target, d, null, self, args); else virtual(owner, name, d, self, args);
	}

	/** A call to a static method of the runtime or of tjdk. */
	@Override Val call(String owner, String sig, Val... args) {
		var t = w.resolve(owner, sig); if (t == null) throw new IllegalStateException(owner + "." + sig); direct(t, t.desc(), null, null, args); return t.desc().returnType().equals(ConstantDescs.CD_void) ? null : pop();
	}
	@Override void start(String k) { direct(w.resolve(k, "<clinit>()V"), ConstantDescs.MTD_void, null, null); }
	@Override void fail(String type, String message) {
		raise(call(RAISE, World.simpleOf(type) + "(Ljava/lang/String;I)Ljava/lang/Throwable;", message == null ? new Val(Ty.NULL, "null") : new Val(c.layout.ref(World.STRING, Set.of(World.STRING)), c.data.text(message.intern())), number(c.place(m, line))));
	}
	@Override void last(Val x) { var was = around; around = List.of(); call(RAISE, "uncaught(Ljava/lang/Throwable;)V", x); around = was; }          // what goes wrong there is not for the handlers here

	private void onHeap(Opcode op, String owner, String name, MethodTypeDesc d, Val self, Val[] args) {
		var sig = name + d.descriptorString(); if (owner.equals("java/lang/System") && name.equals("arraycopy")) { move(args[0], args[1], args[2], args[3], args[4]); return; }
		if (owner.startsWith("[") && name.equals("clone")) { copied(self); return; }
		var target = w.resolve(owner, sig); var toC = target != null && target.is(AccessFlag.NATIVE);
		for (int k = 0; k < args.length; k++) if (args[k].t().cls != null && !(toC && w.kind(args[k].t()) == Kind.NULL)) fits(args[k].t(), World.name(d.parameterType(k)), "passed to " + name);
		if (name.equals("<init>")) {
			if (owner.equals(World.STRING)) { text(self.t().site, d, args); return; }
			if (!owner.equals(World.OBJECT) && !owner.equals(World.RECORD)) { c.allowed(owner, name); direct(here(target, owner, name), d, null, self, args); } if (self.t().site != 0) made(self.t().site, null);
			return;
		}
		if (op == Opcode.INVOKESTATIC) {
			if (owner.equals(World.ENUM) && name.equals("valueOf") && args[0].t().text != null) { constant(args[0].t().text, args[1]); return; }
			c.allowed(here(target, owner, name).owner(), name); begin(target.owner()); direct(target, d, null, null, args); return;
		}
		if (w.kind(self.t()) == Kind.NULL) { var r = c.layout.of(d.returnType(), ""); sure(self); end("unreachable"); mark("U" + tmp++); if (r != null) push(r, r.ll.equals("ptr") ? "null" : r.real() ? "0.0" : "0"); return; }
		if (name.equals("getClass") && args.length == 0) { push(self.t(), self.v()); here("type"); return; } if (op != Opcode.INVOKESPECIAL) sure(self);
		if (op == Opcode.INVOKESPECIAL) direct(here(target, owner, name), d, null, self, args); else virtual(owner, name, d, self, args);
	}
	private Method here(Method t, String owner, String name) { if (t == null) throw new Refusal(Rule.TJDK, World.dotted(owner) + "." + name); return t; }
	/** A string is made by a static method of our own String, 'make' with the parameters of the constructor; whoever held the unfinished one gets the result. */
	private void text(int site, MethodTypeDesc d, Val[] args) {
		var s = d.changeReturnType(ConstantDescs.CD_String); var t = here(w.resolve(World.STRING, "make" + s.descriptorString()), World.STRING, "<init>"); direct(t, s, null, null, args); var v = pop();
		for (int i = 0; i < stack.size(); i++) if (stack.get(i).site == site) replace(i, v.t().fresh(true), v.v());
	}
	/** The constant of an enum by its name: javac asks with the class, which is known. */
	private void constant(String type, Val name) {
		invoked(Opcode.INVOKESTATIC, type, "values", MethodTypeDesc.of(World.desc(type).arrayType()), null); var all = pop();
		push(c.layout.ref(type, c.flows.get("[" + World.desc(type).descriptorString() + "[]")).fresh(true), call(World.ENUM, "find([Ljava/lang/Enum;Ljava/lang/String;Ljava/lang/Class;)Ljava/lang/Enum;", all, name, new Val(c.layout.ref("java/lang/Class", Set.of("java/lang/Class")).fresh(true), c.image.described(type))).v());
	}

	/** Calls on strings: there is no object around them here, and null is allowed where Java allows it. */
	private boolean texts(String owner, String sig, Val self, Val[] args) {
		if (owner.equals("java/util/Objects") && args.length > 0 && w.kind(args[0].t()) == Kind.TEXT) {
			if (sig.startsWith("equals(")) { push(Ty.I32, both("same", "Z", args)); return true; }
			if (sig.startsWith("hashCode(")) { push(Ty.I32, both("hash", "I", args)); return true; }
		}
		if (self == null || w.kind(self.t()) != Kind.TEXT) return false; exists(self.v());
		if (sig.equals("equals(Ljava/lang/Object;)Z")) { push(Ty.I32, w.kind(args[0].t()) == Kind.TEXT ? both("same", "Z", self, args[0]) : "0"); return true; }
		for (int k = 0; k < args.length; k++) if (args[k].t().cls != null) fits(args[k].t(), World.STRING, "passed to " + sig.substring(0, sig.indexOf('(')));
		var t = w.resolve(World.STRING, sig); if (t == null) throw new Refusal(Rule.LIBRARY, "java.lang.String." + sig.substring(0, sig.indexOf('(')));
		direct(t, t.desc(), null, self, args); return true;
	}

	private void construct(String owner, String sig, MethodTypeDesc d, Val self, Val[] args) {
		if (w.kind(owner) == Kind.THROWN) {
			made(self.t().site, World.dotted(self.t().cls) + Arrays.stream(args).filter(a -> (World.STRING.equals(a.t().cls) || World.BUILDER.equals(a.t().cls)) && a.t().text != null).map(a -> ": " + a.t().text).findFirst().orElse(""));
			return;
		}
		if (!owner.equals(World.OBJECT) && !owner.equals(World.RECORD)) direct(w.resolve(owner, sig), d, null, self, args);
		if (self.t().site != 0) made(self.t().site, null);
	}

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
		for (int k = 0; k < args.length; k++) {
			var p = d.parameterType(k);
			list.add(p.isPrimitive() ? args[k].t().ll + " " + args[k].v() : "ptr " + (object(args[k].t()) ? widened(args[k], c.layout.of(p, here + k).size) : args[k].v()));
		}
		var f = t.is(AccessFlag.NATIVE) ? c.imported(t) : t.symbol(); if (!t.is(AccessFlag.NATIVE)) c.need(t, this);
		if (held) {
			ln("call void " + f + list); push(r.fresh(changing(r)), out);
		} else if (w.heap && !t.is(AccessFlag.NATIVE)) { var v = tried(t, r == null ? null : r.ll, f + list); if (r != null) push(r, v); }
		else if (r == null) ln("call void " + f + list); else { push(r, let("call " + r.ll + " " + f + list)); if (t.is(AccessFlag.NATIVE)) narrowed(d.returnType()); }
	}
	/** C leaves the upper bits of a small result undefined. */
	private void narrowed(ClassDesc d) { if (stack.getLast() == Ty.I32) convert(TypeKind.INT, d.equals(ConstantDescs.CD_boolean) ? TypeKind.BYTE : TypeKind.from(d)); }

	/** A C function known only by its address: the class says what it takes and gives, and the object is that address. */
	private void through(Opcode op, String owner, String name, MethodTypeDesc d) {
		var what = World.dotted(owner) + "." + name;
		if (op == Opcode.INVOKESTATIC && owner.equals(World.FUNCTION)) {
			var method = pop().t().text; var in = pop().t().text; var type = pop().t().text; if (method == null || in == null || type == null) throw new Refusal(Rule.FUNCTION, what, "which classes and which method are meant has to be written here: Function.get(MyFn.class, MyClass.class, \"method\")");
			push(c.layout.ref(type, Set.of()), c.callback(type, in, method, this)); return;
		}
		if (op == Opcode.INVOKESTATIC || w.resolve(owner, name + d.descriptorString()) != null) throw new Refusal(Rule.FUNCTION, what, "it has a body in Java");
		var types = Stream.concat(d.parameterList().stream(), Stream.of(d.returnType()));
		types.filter(t -> !t.isPrimitive() && w.kind(World.name(t)) != Kind.POINTER).findFirst().ifPresent(t -> { throw new Refusal(Rule.FUNCTION, what, "it has the type " + t.displayName()); });
		var args = new String[d.parameterCount()]; for (int k = args.length - 1; k >= 0; k--) { var v = pop(); args[k] = v.t().ll + " " + v.v(); }
		var f = num(); need(let("icmp ne ptr " + f + ", null"), "java.lang.NullPointerException: " + what);
		var r = c.layout.of(d.returnType(), ""); var call = "call " + (r == null ? "void" : r.ll) + " " + f + "(" + String.join(", ", args) + ")";
		if (r == null) ln(call); else { push(r, let(call)); narrowed(d.returnType()); }
	}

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
			mark("V" + n + "_" + i++); while (stack.size() > depth) stack.removeLast(); direct(targets.get(a.getFirst()), d, null, new Val(self.t().as(a.getFirst(), new TreeSet<>(a)), self.v()), args); ln("br label %V" + n + "_end");
		}
		mark("V" + n + "_end"); while (stack.size() > depth) stack.removeLast(); if (r != null) stack.add(r);
	}

	/** Methods of the JDK that need no body of their own here. */
	private boolean builtin(Method t, MethodTypeDesc d, Val self, Val[] args) {
		var key = t.key().replace("java/lang/StrictMath.", "java/lang/Math."); var f = DIRECT.get(key);
		if (f != null && f.equals("bitcast")) {
			var r = c.layout.of(d.returnType(), ""); push(r, let("bitcast " + args[0].t().ll + " " + args[0].v() + " to " + r.ll)); return true;
		}
		if (f != null) {
			var ll = args[0].t().ll;
			var flag = f.startsWith("abs") || f.startsWith("ct") && !f.startsWith("ctpop");
			c.declare("llvm." + f, ll, ll + (args.length == 2 ? ", " + ll : flag ? ", i1" : ""));
			var v = let("call " + ll + " @llvm." + f + "(" + ll + " " + args[0].v() + (args.length == 2 ? ", " + ll + " " + args[1].v() : flag ? ", i1 false" : "") + ")");
			var r = c.layout.of(d.returnType(), "");
			push(r, r.ll.equals(ll) ? v : let("trunc i64 " + v + " to i32"));
			return true;
		}
		if (key.startsWith("java/lang/Math.fma(")) {
			if (!c.fused) throw new Refusal(Rule.PROCESSOR, "Math.fma");
			var r = args[0].t(); var f3 = "llvm.fma." + (r.wide() ? "f64" : "f32"); c.declare(f3, r.ll, r.ll + ", " + r.ll + ", " + r.ll);
			push(r, let("call " + r.ll + " @" + f3 + "(" + Arrays.stream(args).map(a -> r.ll + " " + a.v()).collect(Collectors.joining(", ")) + ")")); return true;
		}
		if (w.heap) return false;
		if (World.BOXES.contains(t.owner()) && t.name().equals("valueOf") && args.length == 1 && args[0].t().cls == null) {
			w.make(t.owner());
			var box = c.layout.ref(t.owner(), Set.of(t.owner()));
			var b = fresh(box.size);
			ln("store i32 " + w.id(t.owner()) + ", ptr " + b);
			ln("store " + args[0].t().ll + " " + args[0].v() + ", ptr " + at(b, c.layout.place(t.owner(), "value").at()));
			push(box, b);
			return true;
		}
		switch (t.key()) {
			case "java/lang/Enum.ordinal()I" -> push(Ty.I32, ordinal(self.v()));
			case "java/lang/Enum.name()Ljava/lang/String;", "java/lang/Enum.toString()Ljava/lang/String;" -> {
				var of = self.t().can.stream().map(w::enumOf).distinct().toList(); if (of.size() > 1) throw new Refusal(Rule.UNSUPPORTED, "the name of a constant that may belong to " + String.join(" or ", of));
				push(c.layout.ref(World.STRING, Set.of(World.STRING)), of.isEmpty() ? "null" : let("load ptr, ptr " + at(c.data.names(c.constants(of.getFirst())), let("mul i64 " + let("zext i32 " + ordinal(self.v()) + " to i64") + ", 8"))));
			}
			case "java/lang/Enum.compareTo(Ljava/lang/Enum;)I" -> push(Ty.I32, let("sub i32 " + ordinal(self.v()) + ", " + ordinal(args[0].v())));
			case "java/lang/Enum.equals(Ljava/lang/Object;)Z" -> push(Ty.I32, let("zext i1 " + same(self, args[0]) + " to i32"));
			default -> { return false; }
		}
		return true;
	}
}
