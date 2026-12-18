package j2llvm;

import module java.base;
import java.lang.classfile.Attributes;

/** The values of 'static final' fields: the class's own start-up code is run once, on this JVM, while the program is compiled. */
final class Statics extends ClassLoader {
	static final Set<String> SAME_EVERYWHERE = Set.of("java/lang/Object", "java/lang/Record", "java/lang/Enum", "java/lang/Math", "java/lang/StrictMath", "java/lang/Number", "java/lang/String", "java/lang/StringBuilder", "java/lang/CharSequence",
		"java/lang/Integer", "java/lang/Long", "java/lang/Float", "java/lang/Double", "java/lang/Short", "java/lang/Byte", "java/lang/Character", "java/lang/Boolean", "java/util/Objects", "java/util/Arrays", "java/util/List", "java/util/ArrayList", "java/util/BitSet", "java/math/BigInteger", "java/math/BigDecimal");
	final World w; final Set<String> checked = new HashSet<>();

	Statics(World w) { super(ClassLoader.getPlatformClassLoader()); this.w = w; }

	Object get(String c, String field) {
		var name = World.dotted(c) + "." + field;
		try {
			pure(name, c);
			var f = (w.user.contains(c) ? loadClass(World.dotted(c)) : Class.forName(World.dotted(c))).getDeclaredField(field); f.setAccessible(true); return f.get(null);
		} catch (ReflectiveOperationException | LinkageError | InaccessibleObjectException e) { throw new Refusal(Rule.START, name, "running its class here failed with " + (e.getCause() == null ? e : e.getCause())); }
	}
	/** The constants of an enum, in order. */
	Object[] constants(String c) { pure(World.dotted(c), c); try { return loadClass(World.dotted(c)).getEnumConstants(); } catch (ClassNotFoundException | LinkageError e) { throw new Refusal(Rule.START, World.dotted(c), "running its class here failed with " + (e.getCause() == null ? e : e.getCause())); } }

	@Override protected Class<?> findClass(String name) throws ClassNotFoundException {
		var c = name.replace('.', '/'); if (!w.user.contains(c)) throw new ClassNotFoundException(name);
		var b = w.classes.get(c); var bytes = lambdas(c).isEmpty() && kept(c).isEmpty() ? w.bytes.get(c) : rewritten(c, b);
		return defineClass(name, bytes, 0, bytes.length);
	}

	/** The same class with each lambda replaced by the class that stands for it in the compiled program, so that both hold the same objects. */
	private byte[] rewritten(String c, ClassModel m) {
		var types = ClassHierarchyResolver.ofResourceParsing((ClassDesc d) -> { var b = w.bytes.get(World.name(d)); return b == null ? null : new ByteArrayInputStream(b); }).orElse(ClassHierarchyResolver.defaultResolver());
		var kept = kept(c);
		var body = ClassTransform.transformingMethodBodies((b, e) -> { if (e instanceof InvokeDynamicInstruction d && Lambdas.is(d)) b.invokestatic(ClassDesc.ofInternalName(w.lambda(c, d, 0)), "make", d.typeSymbol()); else b.with(e); });
		var nest = ClassTransform.dropping(e -> e instanceof NestMembersAttribute && !kept.isEmpty()).andThen(ClassTransform.endHandler(b -> { if (!kept.isEmpty()) b.with(NestMembersAttribute.ofSymbols(kept)); }));
		return ClassFile.of(ClassFile.ClassHierarchyResolverOption.of(types)).transformClass(m, body.andThen(nest));
	}
	private List<String> lambdas(String c) {
		var r = new ArrayList<String>(); int[] line = { 0 };
		for (var m : w.classes.get(c).methods()) if (m.code().isPresent()) for (var e : m.code().get()) { if (e instanceof LineNumber l) line[0] = l.line(); if (e instanceof InvokeDynamicInstruction d && Lambdas.is(d)) r.add(w.lambda(c, d, line[0])); }
		return r;
	}
	/** For the outermost class: everything inside it, the lambdas too, when there are any. */
	private List<ClassDesc> kept(String c) {
		if (!w.host(c).equals(c)) return List.of();
		var made = List.copyOf(w.user).stream().filter(k -> w.host(k).equals(c)).flatMap(k -> lambdas(k).stream()).distinct().map(World::desc).toList(); if (made.isEmpty()) return made;
		var all = new LinkedHashSet<>(made); w.classes.get(c).findAttribute(Attributes.nestMembers()).ifPresent(a -> a.nestMembers().forEach(k -> all.add(k.asSymbol()))); return List.copyOf(all);
	}

	/** Refuses start-up code that could give another result on another day or machine: the clock, files, native methods. */
	private void pure(String field, String c) {
		for (var k : w.supers(c)) if (w.user.contains(k) && checked.add(k)) for (var m : w.get(k).methods()) if (m.methodName().equalsString("<clinit>")) pure(field, new Method(k, m));
	}
	private void pure(String field, Method m) {
		if (m.is(AccessFlag.NATIVE)) throw new Refusal(Rule.START, field, "its start-up code calls the native method " + World.dotted(m.owner()) + "." + m.name());
		if (m.model().code().isEmpty() || !checked.add(m.key())) return;
		var line = 0;
		for (var e : m.model().code().get()) switch (e) {
			case LineNumber l -> line = l.line();
			case InvokeInstruction i when w.user.contains(i.owner().asInternalName()) -> { var o = i.owner().asInternalName(); pure(field, o); for (var k : w.user.stream().toList()) if (w.supers(k).contains(o) || k.equals(o)) { var t = w.resolve(k, i.name().stringValue() + i.type().stringValue()); if (t != null && w.user.contains(t.owner())) pure(field, t); } }
			case InvokeInstruction i -> { var o = i.owner().asInternalName(); var n = i.name().stringValue(); if (!same(o, n)) throw new Refusal(Rule.START, field, "its start-up code calls " + World.dotted(o) + "." + n); }
			case InvokeDynamicInstruction d when Lambdas.is(d) -> { var t = w.resolve(w.lambda(m.owner(), d, line), d.name().stringValue() + ((MethodTypeDesc) d.bootstrapArgs().get(0)).descriptorString()); pure(field, t); }
			case FieldInstruction f when f.opcode() == Opcode.GETSTATIC && w.user.contains(f.owner().asInternalName()) -> pure(field, f.owner().asInternalName());
			default -> { }
		}
	}
	private boolean same(String o, String n) {
		if (n.equals("random") || n.equals("identityHashCode") || o.startsWith("[")) return o.startsWith("[");
		return SAME_EVERYWHERE.contains(o) || o.startsWith("java/util/function/") || w.supers(o).contains(World.THROWABLE) || o.equals("java/lang/System") && n.equals("arraycopy") || o.equals("java/lang/Class") && n.equals("desiredAssertionStatus");
	}
}
