package j2llvm;

import module java.base;

/** Calls in a program with a heap: null is noticed, a string is made by a method of its own, and exceptions come from tjdk. */
abstract class HeapCalls extends Dispatch {
	HeapCalls(Compiler c, Method m) { super(c, m); }

	/** A call to a static method of the runtime or of tjdk. */
	@Override Val call(String owner, String sig, Val... args) {
		var t = w.resolve(owner, sig); if (t == null) throw new IllegalStateException(owner + "." + sig); direct(t, t.desc(), null, null, args);
		return t.desc().returnType().equals(ConstantDescs.CD_void) ? null : pop();
	}
	@Override void start(String k) { direct(w.resolve(k, "<clinit>()V"), ConstantDescs.MTD_void, null, null); }
	@Override void fail(String type, String message) {
		raise(call(RAISE, World.simpleOf(type) + "(Ljava/lang/String;I)Ljava/lang/Throwable;", message == null ? new Val(Ty.NULL, "null") : new Val(c.layout.ref(World.STRING, Set.of(World.STRING)), c.data.text(message.intern())), number(c.place(m, line))));
	}
	@Override void last(Val x) { var was = around; around = List.of(); call(RAISE, "uncaught(Ljava/lang/Throwable;)V", x); around = was; }          // what goes wrong there is not for the handlers here

	void onHeap(Opcode op, String owner, String name, MethodTypeDesc d, Val self, Val[] args) {
		var sig = name + d.descriptorString(); if (owner.equals("java/lang/System") && name.equals("arraycopy")) { move(args[0], args[1], args[2], args[3], args[4]); return; }
		if (owner.startsWith("[") && name.equals("clone")) { copied(self); return; }
		var target = w.resolve(owner, sig); var toC = target != null && target.is(AccessFlag.NATIVE);
		for (int k = 0; k < args.length; k++) if (args[k].t().cls != null && !(toC && w.kind(args[k].t()) == Kind.NULL)) fits(args[k].t(), World.name(d.parameterType(k)), "passed to " + name);
		if (name.equals("<init>")) {
			if (owner.equals(World.STRING)) { text(self.t().site, d, args); return; }
			if (!owner.equals(World.OBJECT) && !owner.equals(World.RECORD)) { c.allowed(owner, name); direct(here(target, owner, name), d, null, self, args); }
			if (self.t().site != 0) made(self.t().site, null);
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
		var s = d.changeReturnType(ConstantDescs.CD_String); var t = here(w.resolve(World.STRING, "make" + s.descriptorString()), World.STRING, "<init>");
		direct(t, s, null, null, args); var v = pop();
		for (int i = 0; i < stack.size(); i++) if (stack.get(i).site == site) replace(i, v.t().fresh(true), v.v());
	}
	/** The constant of an enum by its name: javac asks with the class, which is known. */
	private void constant(String type, Val name) {
		invoked(Opcode.INVOKESTATIC, type, "values", MethodTypeDesc.of(World.desc(type).arrayType()), null); var all = pop();
		push(c.layout.ref(type, c.flows.get("[" + World.desc(type).descriptorString() + "[]")).fresh(true), call(World.ENUM, "find([Ljava/lang/Enum;Ljava/lang/String;Ljava/lang/Class;)Ljava/lang/Enum;", all, name, new Val(c.layout.ref("java/lang/Class", Set.of("java/lang/Class")).fresh(true), c.image.described(type))).v());
	}
}
