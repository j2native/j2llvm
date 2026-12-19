package j2llvm;

import module java.base;

/** What javac leaves to a bootstrap method: pattern switches, and equals and hashCode of records. Lambdas are classes by now. */
abstract class Switches extends Values {
	Switches(Compiler c, Method m) { super(c, m); }

	void dynamic(InvokeDynamicInstruction d) {
		var boot = d.bootstrapMethod(); var args = d.bootstrapArgs();
		if (Lambdas.is(d)) { var k = w.lambda(m.owner(), d, line); invoke(Opcode.INVOKESTATIC, k, "make", d.typeSymbol()); return; }
		switch (World.name(boot.owner()) + "." + (boot.methodName().equals("bootstrap") ? d.name().stringValue() : boot.methodName())) {
			case "java/lang/runtime/SwitchBootstraps.typeSwitch", "java/lang/runtime/SwitchBootstraps.enumSwitch" -> {
				var from = num(); var o = pop(); if (w.heap) { push(Ty.I32, firstOrNull(o, from, args)); return; }
				if (!object(o.t())) throw new Refusal(Rule.STRING, "switch on a string"); push(Ty.I32, first(o, from, args));
			}
			case "java/lang/runtime/ObjectMethods.equals" -> equal(World.name((ClassDesc) args.getFirst()));
			case "java/lang/runtime/ObjectMethods.hashCode" -> hash(World.name((ClassDesc) args.getFirst()));
			case "java/lang/runtime/ObjectMethods.toString" -> {
				if (w.heap) { shown(World.name((ClassDesc) args.getFirst())); return; } throw new Refusal(Rule.STRING, "toString of " + w.title(World.name((ClassDesc) args.getFirst())));
			}
			case "java/lang/invoke/StringConcatFactory.makeConcatWithConstants" -> {
				if (w.heap) { joined((String) args.getFirst(), d.typeSymbol(), args.subList(1, args.size())); return; }
				for (var _ : d.typeSymbol().parameterList()) pop(); push(joined(((String) args.getFirst()).replace('\1', '?')), "null");
			}
			default -> throw new Refusal(Rule.UNSUPPORTED, "the bootstrap method " + boot.owner().displayName() + "." + boot.methodName());
		}
	}

	/** The number of the first case, counting from 'from', that the object matches; the number of cases when none does. */
	private String first(Val o, String from, List<ConstantDesc> labels) {
		var r = String.valueOf(labels.size());
		for (int k = labels.size() - 1; k >= 0; k--) {
			var hit = matches(o, labels.get(k));
			r = let("select i1 " + let("select i1 " + let("icmp sle i32 " + from + ", " + k) + ", i1 " + hit + ", i1 false") + ", i32 " + k + ", i32 " + r);
		}
		return r;
	}
	private String firstOrNull(Val o, String from, List<ConstantDesc> labels) {
		if (w.kind(o.t()) == Kind.NULL) return "-1"; var n = tmp++; var r = slot("f" + n, "i32"); ln("store i32 -1, ptr " + r);
		ln("br i1 " + let("icmp eq ptr " + o.v() + ", null") + ", label %Q" + n + ", label %P" + n);
		mark("P" + n); ln("store i32 " + first(o, from, labels) + ", ptr " + r); end("br label %Q" + n); mark("Q" + n); return let("load i32, ptr " + r);
	}
	private String matches(Val o, ConstantDesc label) {
		return switch (label) {
			case ClassDesc t when !t.isPrimitive() -> is(o, World.name(t));
			case String s when w.heap && !w.isEnum(o.t().cls) -> !o.t().can.contains(World.STRING) ? "false" : check(is(o, World.STRING), () -> let("icmp ne i32 " + both("same", "Z", o, new Val(o.t(), c.data.text(s.intern()))) + ", 0"));
			case String name -> constant(o, w.enumOf(o.t().cls), name);                          // enumSwitch: the name of a constant
			case Integer v -> {
				var t = o.t().can.stream().filter(x -> x.equals("java/lang/Integer") || x.equals("java/lang/Character")).toList();
				if (w.heap) { var r = "false"; for (var x : t) { var hit = check(is(o, x), () -> let("icmp eq i32 " + let("load i32, ptr " + at(o.v(), c.layout.place(x, "value").at())) + ", " + v)); r = r.equals("false") ? hit : let("or i1 " + r + ", " + hit); } yield r; }
				if (t.size() > 1) throw new Refusal(Rule.UNSUPPORTED, "a switch on an object that may be an Integer or a Character");
				yield t.isEmpty() ? "false" : let("select i1 " + is(o, t.getFirst()) + ", i1 " + let("icmp eq i32 " + ordinal(o.v()) + ", " + v) + ", i1 false");
			}
			case DynamicConstantDesc<?> e when e.bootstrapArgsList().size() == 3 && e.bootstrapArgsList().get(2) instanceof String name -> constant(o, ((String) ((DynamicConstantDesc<?>) e.bootstrapArgsList().get(1)).bootstrapArgsList().getLast()).replace('.', '/'), name);
			default -> throw new Refusal(Rule.UNSUPPORTED, "this kind of case label: " + label);
		};
	}
	private String constant(Val o, String type, String name) {
		var names = w.get(type).fields().stream().filter(f -> f.flags().has(AccessFlag.ENUM)).map(f -> f.fieldName().stringValue()).toList();
		if (!names.contains(name)) throw new Refusal(Rule.UNSUPPORTED, "the case label " + name);
		if (w.heap) return check(is(o, type), () -> let("icmp eq i32 " + ordinal(o.v()) + ", " + names.indexOf(name)));
		return let("select i1 " + is(o, type) + ", i1 " + let("icmp eq i32 " + ordinal(o.v()) + ", " + names.indexOf(name)) + ", i1 false");
	}

	private String check(String known, java.util.function.Supplier<String> then) { return known.equals("false") ? known : known.equals("true") ? then.get() : when(known, then); }

	/** What an object says of itself, null when there is none or it says so. */
	private Val text(Ty t, ClassDesc d, String v) {
		if (t.cls == null) { var n = switch (d.descriptorString()) { case "J", "F", "D", "Z", "C" -> d; default -> ConstantDescs.CD_int; }; invoked(Opcode.INVOKESTATIC, World.STRING, "valueOf", MethodTypeDesc.of(ConstantDescs.CD_String, n), null, new Val(t, v)); return pop(); }
		if (w.kind(t) == Kind.POINTER) throw new Refusal(Rule.POINTER, "joined to a string"); if (t.can.isEmpty()) return new Val(c.layout.ref(World.STRING, Set.of()), "null");
		if (t.can.equals(Set.of(World.STRING))) return new Val(t, v);
		var n = tmp++; var r = slot("x" + n, "ptr"); ln("store ptr null, ptr " + r); var o = new Val(t.fresh(true), v);
		ln("br i1 " + let("icmp eq ptr " + v + ", null") + ", label %Z" + n + ", label %Y" + n);
		mark("Y" + n); virtual(World.OBJECT, "toString", MethodTypeDesc.of(ConstantDescs.CD_String), o); ln("store ptr " + num() + ", ptr " + r); end("br label %Z" + n);
		mark("Z" + n); return new Val(c.layout.ref(World.STRING, Set.of(World.STRING)), let("load ptr, ptr " + r));
	}
	/** One string out of several: a call of 'joined' with two to four at a time. */
	private void join(List<Val> all) {
		while (all.size() > 1) {
			var n = Math.min(4, all.size()); var now = all.subList(0, n).toArray(Val[]::new);
			var one = call(World.STRING, "joined(" + "Ljava/lang/String;".repeat(n) + ")Ljava/lang/String;", now); all.subList(0, n).clear(); all.addFirst(one);
		}
		push(all.getFirst().t(), all.getFirst().v());
	}
	private Val literal(String s) { return new Val(c.layout.ref(World.STRING, Set.of(World.STRING)).fresh(true), c.data.text(s.intern())); }
	private void joined(String recipe, MethodTypeDesc d, List<ConstantDesc> constants) {
		var args = new Val[d.parameterCount()]; for (int i = args.length - 1; i >= 0; i--) args[i] = pop(); var all = new ArrayList<Val>(); var so = new StringBuilder(); int i = 0, k = 0;
		for (var ch : recipe.toCharArray()) {
			if (ch == '\2') so.append(constants.get(k++)); else if (ch != '\1') so.append(ch);
			else { if (!so.isEmpty()) { all.add(literal(so.toString())); so.setLength(0); } all.add(text(args[i].t(), d.parameterType(i), args[i].v())); i++; }
		}
		if (!so.isEmpty()) all.add(literal(so.toString())); if (all.size() == 1) all.add(literal("")); join(all);
	}
	private void shown(String k) {
		var a = pop(); var all = new ArrayList<Val>(); var so = w.simple(k) + "[";
		for (var f : (Iterable<FieldModel>) w.fields(k)::iterator) {
			var n = f.fieldName().stringValue(); all.add(literal(so + n + "=")); var p = c.layout.place(k, n);
			all.add(text(c.layout.held(k + "." + n, p), f.fieldTypeSymbol(), let("load " + p.type().ll + ", ptr " + at(a.v(), p.at())))); so = ", ";
		}
		all.add(literal(all.isEmpty() ? so + "]" : "]")); join(all);
	}

	/** A record is equal to another of its class when every part is: floats as Float.compare sees them, objects by their own equals. */
	private void equal(String k) {
		var b = pop(); var a = pop(); if (w.kind(b.t()) == Kind.NULL) { push(Ty.I32, "0"); return; }
		var n = tmp++;
		var r = slot("eq" + n, "i32");
		ln("store i32 0, ptr " + r);
		ln("br i1 " + (w.heap ? some(b, k) : is(b, k)) + ", label %E" + n + "_0, label %E" + n + "_no");
		var i = 0;
		var depth = stack.size();
		for (var p : c.layout.of(k).entrySet()) {
			mark("E" + n + "_" + i++); var t = c.layout.held(p.getKey(), p.getValue()); var x = at(a.v(), p.getValue().at()); var y = at(b.v(), p.getValue().at()); String hit;
			switch (w.kind(t)) {
				case VALUE -> { part(k, p.getKey(), "equals", "(Ljava/lang/Object;)Z", new Val(t, x), new Val(t, y)); hit = let("icmp ne i32 " + num() + ", 0"); }
				case OBJECT -> hit = alike(new Val(t, let("load ptr, ptr " + x)), new Val(t, let("load ptr, ptr " + y)));
				case TEXT -> hit = let("icmp ne i32 " + both("same", "Z", new Val(t, let("load ptr, ptr " + x)), new Val(t, let("load ptr, ptr " + y))) + ", 0");
				case NUMBER, POINTER -> {
					x = let("load " + t.ll + ", ptr " + x);
					y = let("load " + t.ll + ", ptr " + y);
					hit = t.real() ? alike(t, x, y) : let("icmp eq " + t.ll + " " + x + ", " + y);
				}
				default -> throw new Refusal(Rule.IDENTITY, "equals of a record that holds an array");
			}
			ln("br i1 " + hit + ", label %E" + n + "_" + i + ", label %E" + n + "_no");
		}
		mark("E" + n + "_" + i);
		ln("store i32 1, ptr " + r);
		ln("br label %E" + n + "_no");
		mark("E" + n + "_no"); while (stack.size() > depth) stack.removeLast();
		push(Ty.I32, let("load i32, ptr " + r));
	}
	/** Objects.equals, for the classes that get to this place. */
	private String alike(Val a, Val b) {
		if (a.t().can.isEmpty()) return let("icmp eq ptr " + a.v() + ", " + b.v());
		if (a.t().can.equals(Set.of(World.STRING)) && World.STRING.equals(a.t().cls)) return let("icmp ne i32 " + both("same", "Z", a, b) + ", 0");
		var same = let("icmp eq ptr " + a.v() + ", " + b.v());
		var other = when(let("and i1 " + let("icmp ne ptr " + a.v() + ", null") + ", " + let("xor i1 " + same + ", true")), () -> { virtual(World.OBJECT, "equals", MethodTypeDesc.of(ConstantDescs.CD_boolean, ConstantDescs.CD_Object), new Val(a.t().fresh(true), a.v()), b); return let("icmp ne i32 " + num() + ", 0"); });
		return let("or i1 " + same + ", " + other);
	}
	/** One of String's own static helpers, for which null is a string like any other. */
	String both(String name, String result, Val... s) { invoked(Opcode.INVOKESTATIC, World.STRING, name, MethodTypeDesc.ofDescriptor("(" + "Ljava/lang/String;".repeat(s.length) + ")" + result), null, s); return num(); }
	private void part(String k, String field, String name, String type, Val self, Val... args) {
		try { virtual(self.t().cls, name, MethodTypeDesc.ofDescriptor(type), self, args); }
		catch (Refusal r) {
			if (r.rule != Rule.IDENTITY) throw r;
			throw new Refusal(Rule.IDENTITY, name + " of " + w.title(k) + ", through its part '" + field.substring(field.lastIndexOf('.') + 1) + "',");
		}
	}
	/** The same bits, or both NaN: so 0.0 is not -0.0. */
	private String alike(Ty t, String x, String y) {
		var i = t.wide() ? "i64" : "i32";
		var bits = let("icmp eq " + i + " " + let("bitcast " + t.ll + " " + x + " to " + i) + ", " + let("bitcast " + t.ll + " " + y + " to " + i));
		return let("or i1 " + bits + ", " + let("and i1 " + let("fcmp uno " + t.ll + " " + x + ", " + x) + ", " + let("fcmp uno " + t.ll + " " + y + ", " + y)));
	}

	/** 31 * (the hash so far) + the hash of the next part, as the JDK does it. */
	private void hash(String k) {
		var a = pop(); var r = "0";
		for (var f : (Iterable<FieldModel>) w.fields(k)::iterator) {
			var p = c.layout.place(k, f.fieldName().stringValue()); var t = c.layout.held(k + "." + f.fieldName().stringValue(), p); var d = f.fieldTypeSymbol(); var x = at(a.v(), p.at());
			switch (w.kind(t)) {
				case VALUE -> part(k, "." + f.fieldName().stringValue(), "hashCode", "()I", new Val(t, x));
				case OBJECT -> {
					var o = new Val(t.fresh(true), let("load ptr, ptr " + x)); var n = tmp++; var h = slot("h" + n, "i32"); ln("store i32 0, ptr " + h);
					ln("br i1 " + let("icmp eq ptr " + o.v() + ", null") + ", label %I" + n + ", label %H" + n);
					mark("H" + n);
					if (t.can.isEmpty()) end("unreachable"); else { virtual(World.OBJECT, "hashCode", MethodTypeDesc.of(ConstantDescs.CD_int), o); ln("store i32 " + num() + ", ptr " + h); end("br label %I" + n); }
					mark("I" + n); push(Ty.I32, let("load i32, ptr " + h));
				}
				case TEXT -> push(Ty.I32, both("hash", "I", new Val(t, let("load ptr, ptr " + x))));
				case NUMBER -> {
					push(t, let("load " + t.ll + ", ptr " + x));
					var box = World.name(d.equals(ConstantDescs.CD_int) ? ConstantDescs.CD_Integer : d.equals(ConstantDescs.CD_char) ? ConstantDescs.CD_Character : ClassDesc.of("java.lang." + Character.toUpperCase(d.displayName().charAt(0)) + d.displayName().substring(1)));
					invoke(Opcode.INVOKESTATIC, box, "hashCode", MethodTypeDesc.of(ConstantDescs.CD_int, d));
				}
				default -> throw new Refusal(Rule.IDENTITY, "hashCode of an Address or an array");
			}
			r = let("add i32 " + let("mul i32 " + r + ", 31") + ", " + num());
		}
		push(Ty.I32, r);
	}

	/** Text that exists only as the message of an exception: what is in it is known as far as it can be while compiling. */
	static Ty joined(String text) { return new Ty(World.BUILDER, Set.of(), 0).text(text); }

	abstract void invoke(Opcode op, String owner, String name, MethodTypeDesc d);
	abstract void invoked(Opcode op, String owner, String name, MethodTypeDesc d, Val self, Val... args);
	abstract void virtual(String owner, String name, MethodTypeDesc d, Val self, Val... args);
}
