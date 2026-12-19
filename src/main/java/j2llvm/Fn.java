package j2llvm;

import module java.base;

/** One method, from bytecode to LLVM's text, in a single pass. */
final class Fn extends Frames {
	Fn(Compiler c, Method m) { super(c, m); }
	private int now = -1;          // the place of the instruction in the code
	/** Whether a class constant only says which function is meant, as in Function.get(MyFn.class, MyClass.class, "method"). */
	private boolean names() { for (int i = now; i < code.size(); i++) if (code.get(i) instanceof Instruction x && !(x instanceof ConstantInstruction)) return x instanceof InvokeInstruction v && v.owner().asInternalName().equals(World.FUNCTION); return false; }

	String text() {
		if (!w.heap) handlers.values().forEach(this::stops);
		for (var e : code) if (e instanceof LineNumber l) { line = l.line(); break; }
		if (m.is(AccessFlag.SYNCHRONIZED) && !w.heap) throw new Refusal(Rule.IDENTITY, "synchronized");
		var r = c.layout.of(desc.returnType(), m.key() + "#r"); var sig = new StringJoiner(", "); if (r != null && object(r)) sig.add("ptr noalias %ret");
		var stored = code.stream().filter(e -> e instanceof StoreInstruction s && s.typeKind() == TypeKind.REFERENCE).map(e -> ((StoreInstruction) e).slot()).collect(Collectors.toSet());
		int k = 0;
		if (!isStatic) {
			sig.add(w.heap ? "ptr nonnull %this" : "ptr %this"); var t = c.layout.ref(m.owner(), c.flows.get(m.key() + "#this")); k = 1;
			if (object(t)) { lent.put(0, "%this"); locals.put(0, t.from(starts ? Ty.THIS : 0)); } else parameter(0, w.heap ? t.fresh(true) : t, "%this", stored.contains(0));
		}
		for (int i = 0; i < desc.parameterCount(); i++) {
			var t = c.layout.of(desc.parameterType(i), m.key() + "#" + i); sig.add(t.ll + " %p" + i); parameter(k, t, "%p" + i, stored.contains(k)); k += t.wide() ? 2 : 1;
		}
		if (w.heap && c.doors.entered(m) && c.late(m.owner())) begun(m.owner());          // C starts here, so nobody before has used this class
		var tries = w.heap ? whole.exceptionHandlers() : List.<ExceptionCatch>of(); var inside = new LinkedHashSet<ExceptionCatch>();
		for (var e : code) { now++; switch (e) {
			case LineNumber l -> line = l.line();
			case LabelTarget t -> {
				label(t.label()); if (tries.isEmpty()) break;
				inside.removeIf(h -> h.tryEnd().equals(t.label())); tries.stream().filter(h -> h.tryStart().equals(t.label()) && !h.tryEnd().equals(t.label())).forEach(inside::add);
				around = tries.stream().filter(inside::contains).toList();
			}
			case Instruction i when open -> { var f = compared; compared = null; instruction(i, f); here.clear(); }
			default -> { }
		} }
		var gives = r == null || object(r) ? null : r.ll; var takes = m.key().startsWith(HEAP + ".take(");
		var out = new StringBuilder("define internal " + (takes ? "noalias nonnull align 8 ptr" : fails(c, m) ? both(gives) : gives == null ? "void" : gives) + " " + m.symbol() + "(" + sig + ") " + (m.owner().equals("j2llvm/rt/Stop") || m.key().startsWith(RAISE + ".uncaught(") ? "#1" : takes ? "#2" : "#0") + " {\n");
		slots.forEach((n, t) -> out.append("  ").append(n).append(" = alloca ").append(t).append('\n'));
		blocks.forEach((n, s) -> out.append("  ").append(n).append(" = alloca [").append(s).append(" x i8], align 8\n"));
		return out.append(body).append("}\n\n").toString();
	}
	private void parameter(int k, Ty t, String p, boolean stored) {
		switch (w.kind(t)) {
			case NUMBER -> ln("store " + t.ll + " " + p + ", ptr " + slot("l" + k, t.ll));
			case VALUE -> {
				if (!stored) lent.put(k, p); else if (!changing(t)) copy(block("l" + k, t.size), p, t.size); else throw shared(t, "a parameter is given a new object");
				locals.put(k, t.from(k));
			}
			case THROWN -> locals.put(k, t);
			default -> { ln("store ptr " + p + ", ptr " + slot("l" + k, "ptr")); locals.put(k, t); }
		}
	}

	private void instruction(Instruction e, String[] floats) {
		switch (e) {
			case ConstantInstruction i when i.typeKind() == TypeKind.REFERENCE -> {
				if (i.constantValue() == ConstantDescs.NULL) push(Ty.NULL, "null"); else if (i.constantValue() instanceof String s) push(c.layout.ref(World.STRING, Set.of(World.STRING)).text(s).fresh(w.heap), c.data.text(s.intern()));
				else if (w.heap && i.constantValue() instanceof ClassDesc d) { var k = World.name(d); push(c.layout.ref("java/lang/Class", Set.of("java/lang/Class")).text(k).fresh(true), c.image.described(k)); } else if (i.constantValue() instanceof ClassDesc d && names()) push(joined(World.name(d)), "null"); else throw new Refusal(Rule.UNSUPPORTED, "a class or other constant object");
			}
			case ConstantInstruction i -> push(of(i.typeKind()), Data.literal(i.constantValue()));
			case LoadInstruction i when i.typeKind() == TypeKind.REFERENCE -> load(i.slot());
			case StoreInstruction i when i.typeKind() == TypeKind.REFERENCE -> store(i.slot());
			case LoadInstruction i -> { var t = of(i.typeKind()); push(t, let("load " + t.ll + ", ptr " + slot("l" + i.slot(), t.ll))); }
			case StoreInstruction i -> { var t = of(i.typeKind()); ln("store " + t.ll + " " + num() + ", ptr " + slot("l" + i.slot(), t.ll)); }
			case IncrementInstruction i -> {
				var s = slot("l" + i.slot(), "i32"); ln("store i32 " + let("add i32 " + let("load i32, ptr " + s) + ", " + i.constant()) + ", ptr " + s);
			}
			case OperatorInstruction i -> operator(i);
			case ConvertInstruction i -> convert(i.fromType(), i.toType());
			case BranchInstruction i -> branch(i, floats);
			case TableSwitchInstruction i -> table(i.cases(), i.defaultTarget());
			case LookupSwitchInstruction i -> table(i.cases(), i.defaultTarget());
			case InvokeInstruction i -> invoke(i.opcode(), World.name(i.owner().asSymbol()), i.name().stringValue(), i.typeSymbol());
			case InvokeDynamicInstruction i -> dynamic(i);
			case FieldInstruction i -> field(i);
			case NewObjectInstruction i -> make(i.className().asInternalName(), here);
			case TypeCheckInstruction i -> { var to = World.name(i.type().asSymbol()); if (i.opcode() == Opcode.CHECKCAST) cast(to); else test(to); }
			case ArrayLoadInstruction i -> element(i);
			case ArrayStoreInstruction i when w.heap -> write(i.typeKind());
			case NewPrimitiveArrayInstruction i when w.heap -> array("[" + i.typeKind().upperBound().descriptorString(), num());
			case NewReferenceArrayInstruction i when w.heap -> array("[" + i.componentType().asSymbol().descriptorString(), num());
			case NewMultiArrayInstruction i when w.heap -> arrays(i.arrayType().asSymbol().descriptorString(), i.dimensions());
			case MonitorInstruction _ when w.heap -> sure(pop());          // there is one thread
			case ThrowInstruction _ when w.heap -> { var v = pop(); sure(v); if (open) raise(v); }
			case ArrayStoreInstruction _ -> throw new Refusal(Rule.ARRAY, "an element is stored");
			case NewPrimitiveArrayInstruction i -> throw new Refusal(Rule.ARRAY, i.typeKind().upperBound().displayName() + "[]");
			case NewReferenceArrayInstruction i -> throw new Refusal(Rule.ARRAY, World.dotted(i.componentType().asInternalName()) + "[]");
			case NewMultiArrayInstruction i -> throw new Refusal(Rule.ARRAY, i.arrayType().asSymbol().displayName());
			case MonitorInstruction _ -> throw new Refusal(Rule.IDENTITY, "synchronized");
			case ThrowInstruction _ -> {
				var v = pop();
				stop(w.kind(v.t()) == Kind.NULL ? "java.lang.NullPointerException" : v.t().text != null ? v.t().text : World.dotted(v.t().can.size() == 1 ? v.t().can.iterator().next() : v.t().cls));
			}
			case ReturnInstruction i -> giveBack(i.typeKind());
			case StackInstruction i -> shuffle(i.opcode());
			case NopInstruction _ -> { }
			default -> throw new Refusal(Rule.UNSUPPORTED, "the instruction " + e.opcode());
		}
	}

	private void branch(BranchInstruction i, String[] floats) {
		var n = i.opcode().name(); if (n.startsWith("GOTO")) { settle(); end("br " + to(i.target())); return; }
		String yes; boolean not = false;
		if (n.startsWith("IF_ACMP")) { var b = pop(); var a = pop(); yes = same(a, b); not = n.endsWith("NE"); }
		else if (n.endsWith("NULL")) {
			var v = pop();
			if (World.ADDRESS.equals(v.t().cls) && w.strict(m.owner())) throw new Refusal(Rule.POINTER, "an Address is compared with null");
			yes = switch (w.kind(v.t())) { case NULL -> "true"; case VALUE, THROWN -> "false"; case OBJECT -> v.t().fresh ? "false" : let("icmp eq ptr " + v.v() + ", null"); default -> let("icmp eq ptr " + v.v() + ", null"); };
			not = n.equals("IFNONNULL");
		}
		else yes = condition(n, floats);
		settle(); var next = "N" + tmp++; ln("br i1 " + yes + ", " + (not ? "label %" + next + ", " + to(i.target()) : to(i.target()) + ", label %" + next)); mark(next);
	}
	private void table(List<SwitchCase> cases, Label other) {
		var v = num();
		settle();
		end("switch i32 " + v + ", " + to(other) + " [" + cases.stream().map(x -> " i32 " + x.caseValue() + ", " + to(x.target())).collect(Collectors.joining()) + " ]");
	}

	private void giveBack(TypeKind k) {
		if (k == TypeKind.VOID) { done(null, null); return; }
		var v = pop(); var t = v.t(); if (k != TypeKind.REFERENCE) { done(t.ll, v.v()); return; }
		var to = World.name(desc.returnType()); fits(t, to, "as a result"); if (!object(t)) { flows(m.key() + "#r", t); done("ptr", v.v()); return; }
		if (changing(t) && !t.fresh && t.from < params) throw shared(t, "given back to the caller, who has it already");
		flows(m.key() + "#r", t); copy("%ret", v.v(), t.size); end("ret void");
	}

	private void shuffle(Opcode op) {
		var n = op.name(); var top = n.startsWith("DUP2") || n.equals("POP2") ? 2 : 1; var under = n.endsWith("X2") ? 2 : n.endsWith("X1") || n.equals("SWAP") ? 1 : 0;
		var a = take(top); var b = take(under); if (n.startsWith("POP")) return;
		if (under == 0) {
			for (int twice = 0; twice < 2; twice++) for (var v : a) push(v.t().site != 0 || !object(v.t()) ? v.t() : v.t().fresh(false), v.v());
			return;
		}
		var all = new ArrayList<>(a); all.addAll(b); if (!n.equals("SWAP")) all.addAll(a);
		for (var v : all) if (object(v.t())) {
			if (changing(v.t()) || v.t().site != 0) {
				if (a.contains(v) && !n.equals("SWAP")) throw new Refusal(Rule.UNSUPPORTED, "an assignment inside an expression, with an object that can change");
				push(v.t(), v.v()); continue;          // only moved, as in text[at++] where 'at' is a field: there is still one
			}
			var o = fresh(v.t().size);
			copy(o, v.v(), v.t().size);
			push(v.t().from(Ty.TEMP), o);
		} else push(v.t(), v.v());
	}
	private List<Val> take(int slots) { var r = new ArrayList<Val>(); for (int k = 0; k < slots; ) { var v = pop(); k += v.t().wide() ? 2 : 1; r.addFirst(v); } return r; }
}
