package j2llvm;

import module java.base;

/** What a call means: of a Java method, of an Address, of a C function known only by its address. */
abstract class Calls extends HeapCalls {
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
		var sig = name + d.descriptorString(); if (owner.equals("j2llvm/rt/Sys")) owner += c.target.windows() ? "Windows" : c.target.mac() ? "Mac" : "Linux";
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

	/** A C function known only by its address: the class says what it takes and gives, and the object is that address. */
	private void through(Opcode op, String owner, String name, MethodTypeDesc d) {
		var what = World.dotted(owner) + "." + name;
		if (op == Opcode.INVOKESTATIC && owner.equals(World.FUNCTION)) {
			var method = pop().t().text; var in = pop().t().text; var type = pop().t().text;
			if (method == null || in == null || type == null) throw new Refusal(Rule.FUNCTION, what, "which classes and which method are meant has to be written here: Function.get(MyFn.class, MyClass.class, \"method\")");
			push(c.layout.ref(type, Set.of()), c.doors.callback(type, in, method, this)); return;
		}
		if (op == Opcode.INVOKESTATIC || w.resolve(owner, name + d.descriptorString()) != null) throw new Refusal(Rule.FUNCTION, what, "it has a body in Java");
		var types = Stream.concat(d.parameterList().stream(), Stream.of(d.returnType()));
		types.filter(t -> !t.isPrimitive() && w.kind(World.name(t)) != Kind.POINTER).findFirst().ifPresent(t -> { throw new Refusal(Rule.FUNCTION, what, "it has the type " + t.displayName()); });
		var args = new String[d.parameterCount()]; for (int k = args.length - 1; k >= 0; k--) { var v = pop(); args[k] = given(d.parameterType(k), v); }
		c.through.put(m.key(), c.locate(m, line)); var f = num(); need(let("icmp ne ptr " + f + ", null"), "java.lang.NullPointerException: " + what);
		var r = c.layout.of(d.returnType(), ""); var call = "call " + (r == null ? "void" : r.ll) + " " + f + "(" + String.join(", ", args) + ")";
		if (r == null) ln(call); else { push(r, let(call)); narrowed(d.returnType()); }
	}
}
