package j2llvm;

import module java.base;
import java.lang.classfile.Attributes;

/** The places where several ways meet. The stack maps javac wrote give the types there, and what came along each way says which classes they can be. */
abstract class Frames extends Calls {
	final MethodTypeDesc desc; final boolean isStatic, starts; final List<CodeElement> code; final CodeAttribute whole; final int params;
	final Map<Label, StackMapFrameInfo> frames = new HashMap<>();
	final Map<Label, Integer> handlers = new HashMap<>();
	final Map<Label, String> names = new HashMap<>();
	final Map<Label, List<Boolean>> moved = new HashMap<>();
	final List<Label> here = new ArrayList<>();

	Frames(Compiler c, Method m) {
		super(c, m); desc = m.desc(); isStatic = m.is(AccessFlag.STATIC); starts = m.name().equals("<init>") && !w.changing(m.owner());
		var model = m.model().code().orElseThrow();
		code = model.elementList();
		whole = (CodeAttribute) model;
		params = (isStatic ? 0 : 1) + desc.parameterList().stream().mapToInt(p -> TypeKind.from(p).slotSize()).sum();
		whole.findAttribute(Attributes.stackMapTable()).ifPresent(a -> a.entries().forEach(f -> frames.put(f.target(), f)));
		for (int i = 0; i < code.size(); i++) if (code.get(i) instanceof LabelTarget t) {
			var at = i; model.exceptionHandlers().stream().filter(h -> h.handler().equals(t.label())).findFirst().ifPresent(_ -> handlers.put(t.label(), at));
		}
	}
	@Override int params() { return params; }

	/** A handler that can only end in another throw changes nothing here, because the first exception has already stopped the program. */
	void stops(int at) {
		for (int i = 0; i < at; i++) if (code.get(i) instanceof LineNumber l) line = l.line();
		for (var i = at; i < code.size(); i++) switch (code.get(i)) {
			case LineNumber l -> line = l.line(); case ThrowInstruction _ -> { return; }
			case BranchInstruction _, TableSwitchInstruction _, LookupSwitchInstruction _, ReturnInstruction _ -> throw new Refusal(Rule.CATCH, "in " + m.name());
			default -> { }
		}
	}

	String place(Label l, String slot) { return m.key() + "#" + whole.labelToBci(l) + slot; }
	String name(Label l) { return names.computeIfAbsent(l, _ -> "L" + names.size()); }
	void label(Label l) {
		here.add(l); var f = frames.get(l); if (f == null || !w.heap && handlers.containsKey(l)) return;
		if (open) { settle(); meets(l); end("br label %" + name(l)); }
		if (w.heap && c.flows.get(place(l, "!")).isEmpty()) return;          // nobody comes here, as far as is known by now
		mark(name(l)); locals.clear(); stack.clear(); int k = 0;
		for (var v : f.locals()) {
			var t = type(v, l, "l" + k);
			if (t != null) {
				if (w.heap && k == 0 && !isStatic && t.cls != null) t = t.fresh(true);
				if (object(t) && t.site == 0) { if (!lent.containsKey(k)) block("l" + k, t.size); t = t.from(k == 0 && starts ? Ty.THIS : k); } locals.put(k, t);
			} k += t != null && t.wide() ? 2 : 1;
		}
		var free = moved.get(l);
		for (var v : f.stack()) {
			var i = stack.size();
			var t = type(v, l, "s" + i);
			if (object(t) && t.site == 0) { if (changing(t)) t = t.from(Ty.UNKNOWN).fresh(free != null && free.get(i)); else block("b" + i, t.size); }
			stack.add(t);
		}
	}
	/** Checks one way into a label against what the code after the label expects. */
	void meets(Label l) {
		var f = frames.get(l); int k = 0; if (w.heap) c.flows.add(place(l, "!"), Set.of("!"));
		for (var v : f.locals()) {
			var now = locals.get(k);
			if (now != null && now.cls != null) c.flows.add(place(l, "l" + k), now.can);
			var t = type(v, l, "l" + k);
			if (t != null && t.cls != null && now != null && now.from != Ty.THIS && now.site == 0) fits(now, t.cls, "where two ways meet");
			k += t != null && t.wide() ? 2 : 1;
		}
		for (int i = 0; i < stack.size(); i++) {
			flows(place(l, "s" + i), stack.get(i));
			var t = type(f.stack().get(i), l, "s" + i);
			if (t.cls != null && t.site == 0) fits(stack.get(i), t.cls, "where two ways meet");
		}
		moved.merge(l, stack.stream().map(t -> t.fresh).toList(), (a, b) -> IntStream.range(0, a.size()).mapToObj(i -> a.get(i) && b.get(i)).toList());
	}
	@Override String result() { var d = desc.returnType(); var r = d.equals(ConstantDescs.CD_void) ? null : c.layout.of(d, m.key() + "#r"); return r == null ? null : r.ll; }
	@Override void caught(Label l, String x, Set<String> can) {
		int k = 0; c.flows.add(place(l, "!"), Set.of("!")); c.flows.add(place(l, "s0"), can);
		for (var v : frames.get(l).locals()) {
			var now = locals.get(k); if (now != null && now.cls != null) c.flows.add(place(l, "l" + k), now.can);
			k += v == StackMapFrameInfo.SimpleVerificationTypeInfo.LONG || v == StackMapFrameInfo.SimpleVerificationTypeInfo.DOUBLE ? 2 : 1;
		}
		ln("store ptr " + x + ", ptr " + slot("s0", "ptr")); end("br label %" + name(l));
	}
	/** The type that the stack map gives, with the classes that came along any way into the label. */
	Ty type(StackMapFrameInfo.VerificationTypeInfo v, Label l, String slot) {
		return switch (v) {
			case StackMapFrameInfo.SimpleVerificationTypeInfo s -> switch (s) {
				case INTEGER -> Ty.I32;
				case LONG -> Ty.I64;
				case FLOAT -> Ty.F32;
				case DOUBLE -> Ty.F64;
				case NULL -> Ty.NULL;
				case UNINITIALIZED_THIS -> c.layout.ref(m.owner(), c.flows.get(m.key() + "#this"));
				default -> null;
			};
			case StackMapFrameInfo.ObjectVerificationTypeInfo o -> c.layout.ref(World.name(o.classSymbol()), c.flows.get(place(l, slot)));
			case StackMapFrameInfo.UninitializedVerificationTypeInfo u -> sites.get(u.newTarget());
		};
	}
	String to(Label l) { meets(l); return "label %" + name(l); }
}
