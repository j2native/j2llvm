package j2llvm;

import module java.base;
import static java.lang.constant.ConstantDescs.*;

/** Every lambda becomes an ordinary class: a final field for each captured variable, and one method that calls the body javac wrote. */
final class Lambdas {
	static boolean is(InvokeDynamicInstruction d) { return d.bootstrapMethod().owner().descriptorString().equals("Ljava/lang/invoke/LambdaMetafactory;"); }
	static String nameOf(String owner, InvokeDynamicInstruction d) { return owner + "$$L" + d.invokedynamic().index(); }

	static byte[] build(String owner, InvokeDynamicInstruction d, String host, String source, int line) {
		var more = new ArrayList<ClassDesc>(); var shapes = new LinkedHashSet<>(List.of((MethodTypeDesc) d.bootstrapArgs().get(0))); if (!d.bootstrapMethod().methodName().equals("metafactory")) {
			var args = d.bootstrapArgs(); int flags = (Integer) args.get(3), at = 4;          // LambdaMetafactory.altMetafactory: a count and a list for each flag
			if ((flags & LambdaMetafactory.FLAG_SERIALIZABLE) != 0) more.add(ClassDesc.of("java.io.Serializable"));
			if ((flags & LambdaMetafactory.FLAG_MARKERS) != 0) for (int n = (Integer) args.get(at++); n > 0; n--) more.add((ClassDesc) args.get(at++));
			if ((flags & LambdaMetafactory.FLAG_BRIDGES) != 0) for (int n = (Integer) args.get(at++); n > 0; n--) shapes.add((MethodTypeDesc) args.get(at++));
		}
		var self = ClassDesc.ofInternalName(nameOf(owner, d)); var face = d.typeSymbol().returnType(); var kept = d.typeSymbol().parameterList();
		var impl = (DirectMethodHandleDesc) d.bootstrapArgs().get(1);
		var exact = (MethodTypeDesc) d.bootstrapArgs().get(2);
		return ClassFile.of().build(self, c -> {
			c.withFlags(AccessFlag.FINAL, AccessFlag.SYNTHETIC).withInterfaceSymbols(Stream.concat(Stream.of(face), more.stream()).toList()).with(SourceFileAttribute.of(source)).with(NestHostAttribute.of(ClassDesc.ofInternalName(host)));
			for (int i = 0; i < kept.size(); i++) c.withField("c" + i, kept.get(i), ClassFile.ACC_FINAL);
			c.withMethodBody(INIT_NAME, MethodTypeDesc.of(CD_void, kept), 0, b -> {
				b.lineNumber(line).aload(0).invokespecial(CD_Object, INIT_NAME, MTD_void); var at = 1;
				for (int i = 0; i < kept.size(); i++) {
					var k = TypeKind.from(kept.get(i)); b.aload(0).loadLocal(k, at).putfield(self, "c" + i, kept.get(i)); at += k.slotSize();
				}
				b.return_();
			});
			c.withMethodBody("make", d.typeSymbol(), ClassFile.ACC_STATIC, b -> {
				b.lineNumber(line).new_(self).dup(); var at = 0;
				for (var p : kept) { var k = TypeKind.from(p); b.loadLocal(k, at); at += k.slotSize(); }
				b.invokespecial(self, INIT_NAME, MethodTypeDesc.of(CD_void, kept)).areturn();
			});
			for (var shape : shapes) c.withMethodBody(d.name().stringValue(), shape, ClassFile.ACC_PUBLIC, b -> body(b.lineNumber(line), self, kept, shape, exact, impl));
		});
	}

	private static void body(CodeBuilder b, ClassDesc self, List<ClassDesc> kept, MethodTypeDesc sam, MethodTypeDesc exact, DirectMethodHandleDesc impl) {
		var type = impl.invocationType(); var made = impl.kind() == DirectMethodHandleDesc.Kind.CONSTRUCTOR; int to = 0, at = 1;
		if (made) b.new_(impl.owner()).dup();
		for (int i = 0; i < kept.size(); i++) b.aload(0).getfield(self, "c" + i, kept.get(i));
		to = kept.size();
		for (int i = 0; i < sam.parameterCount(); i++) {
			var p = sam.parameterType(i);
			b.loadLocal(TypeKind.from(p), at);
			at += TypeKind.from(p).slotSize();
			convert(b, p, exact.parameterType(i));
			convert(b, exact.parameterType(i), type.parameterType(to++));
		}
		var direct = MethodTypeDesc.ofDescriptor(impl.lookupDescriptor());
		switch (impl.kind()) {
			case STATIC, INTERFACE_STATIC -> b.invokestatic(impl.owner(), impl.methodName(), direct, impl.isOwnerInterface());
			case INTERFACE_VIRTUAL -> b.invokeinterface(impl.owner(), impl.methodName(), direct);
			case CONSTRUCTOR -> b.invokespecial(impl.owner(), INIT_NAME, direct);
			default -> {
				if (impl.isOwnerInterface()) b.invokeinterface(impl.owner(), impl.methodName(), direct); else b.invokevirtual(impl.owner(), impl.methodName(), direct);
			}
		}
		var got = made ? impl.owner() : type.returnType(); var want = exact.returnType();
		if (want.equals(CD_void)) { if (!got.equals(CD_void)) { if (TypeKind.from(got).slotSize() == 2) b.pop2(); else b.pop(); } b.return_(); return; }
		convert(b, got, want); b.return_(TypeKind.from(sam.returnType()));
	}

	private static final Map<String, ClassDesc> BOXES = Map.of("I", CD_Integer, "J", CD_Long, "F", CD_Float, "D", CD_Double, "S", CD_Short, "B", CD_Byte, "C", CD_Character, "Z", CD_Boolean);
	private static ClassDesc unboxed(ClassDesc d) { for (var e : BOXES.entrySet()) if (e.getValue().equals(d)) return ClassDesc.ofDescriptor(e.getKey()); return null; }

	/** What LambdaMetafactory does between two types: nothing, a cast, a wider number, into a box, or out of one. */
	private static void convert(CodeBuilder b, ClassDesc from, ClassDesc to) {
		if (from.equals(to)) return;
		if (from.isPrimitive() && to.isPrimitive()) { b.conversion(TypeKind.from(from), TypeKind.from(to)); return; }
		if (from.isPrimitive()) { var box = BOXES.get(from.descriptorString()); b.invokestatic(box, "valueOf", MethodTypeDesc.of(box, from)); return; }
		if (!to.isPrimitive()) { if (!to.equals(CD_Object)) b.checkcast(to); return; }
		var number = unboxed(from) == null ? to : unboxed(from); var box = BOXES.get(number.descriptorString());
		b.checkcast(box).invokevirtual(box, number.displayName() + "Value", MethodTypeDesc.of(number));
		convert(b, number, to);
	}
}
