package j2llvm;

import module java.base;
import java.lang.classfile.Attributes;

/** The values of 'static final' fields: the class's own start-up code is run once, on this JVM, while the program is compiled. */
final class Statics extends ClassLoader {
	static final Set<String> SAME_EVERYWHERE = Set.of("java/lang/Object", "java/lang/Record", "java/lang/Enum", "java/lang/Math", "java/lang/StrictMath", "java/lang/Number", "java/lang/String", "java/lang/StringBuilder", "java/lang/CharSequence",
		"java/lang/Integer", "java/lang/Long", "java/lang/Float", "java/lang/Double", "java/lang/Short", "java/lang/Byte", "java/lang/Character", "java/lang/Boolean", "java/util/Objects", "java/util/Arrays", "java/util/List", "java/util/ArrayList", "java/util/BitSet", "java/math/BigInteger", "java/math/BigDecimal");
	final World w; Image image;
	private final Set<String> seen = new HashSet<>();
	private final Map<String, String> bad = new HashMap<>();          // for each class with start-up code: why it cannot be run here, or ""

	Statics(World w) { super(ClassLoader.getPlatformClassLoader()); this.w = w; }

	Object get(String c, String field) { ready(c, World.dotted(c) + "." + field); return value(c, field); }
	private Object value(String c, String field) {
		var name = World.dotted(c) + "." + field;
		try {
			var f = (w.user.contains(c) ? loadClass(World.dotted(c)) : Class.forName(w.real(c))).getDeclaredField(field); f.setAccessible(true); return f.get(null);
		} catch (ReflectiveOperationException | LinkageError | InaccessibleObjectException e) { throw new Refusal(Rule.START, name, "running its class here failed with " + (e.getCause() == null ? e : e.getCause()));
		}
	}
	/** The constants of an enum, in order. */
	Object[] constants(String c) {
		ready(c, World.dotted(c));
		try { return loadClass(World.dotted(c)).getEnumConstants(); } catch (ClassNotFoundException | LinkageError e) {
			throw new Refusal(Rule.START, World.dotted(c), "running its class here failed with " + (e.getCause() == null ? e : e.getCause()));
		}
	}

	@Override protected Class<?> findClass(String name) throws ClassNotFoundException {
		var c = name.replace('.', '/'); if (c.equals(World.ADDRESS) || c.equals(World.FUNCTION)) return nameOnly(name); if (!w.user.contains(c)) throw new ClassNotFoundException(name);
		var b = w.classes.get(c); var bytes = lambdas(c).isEmpty() && kept(c).isEmpty() ? w.bytes.get(c) : rewritten(c, b);
		return defineClass(name, bytes, 0, bytes.length);
	}

	/** So that a class with a field of this type can be loaded. Start-up code that uses an Address is refused before it runs. */
private Class<?> nameOnly(String name) { var b = ClassFile.of().build(ClassDesc.of(name), k -> k.withFlags(AccessFlag.PUBLIC, AccessFlag.ABSTRACT)); return defineClass(name, b, 0, b.length); }

/** The same class with each lambda replaced by the class that stands for it in the compiled program, so that both hold the same objects. */
	private byte[] rewritten(String c, ClassModel m) {
		var types = ClassHierarchyResolver.ofResourceParsing((ClassDesc d) -> {
			var b = w.bytes.get(World.name(d)); return b == null ? null : new ByteArrayInputStream(b);
		}).orElse(ClassHierarchyResolver.defaultResolver());
		var kept = kept(c);
		var body = ClassTransform.transformingMethodBodies((b, e) -> {
			if (e instanceof InvokeDynamicInstruction d && Lambdas.is(d)) b.invokestatic(ClassDesc.ofInternalName(w.lambda(c, d, 0)), "make", d.typeSymbol()); else b.with(e);
		});
		var nest = ClassTransform.dropping(e -> e instanceof NestMembersAttribute && !kept.isEmpty()).andThen(ClassTransform.endHandler(b -> {
			if (!kept.isEmpty()) b.with(NestMembersAttribute.ofSymbols(kept));
		}));
		return ClassFile.of(ClassFile.ClassHierarchyResolverOption.of(types)).transformClass(m, body.andThen(nest));
	}
	private List<String> lambdas(String c) {
		var r = new ArrayList<String>(); int[] line = { 0 };
		for (var m : w.classes.get(c).methods()) if (m.code().isPresent()) for (var e : m.code().get()) {
			if (e instanceof LineNumber l) line[0] = l.line(); if (e instanceof InvokeDynamicInstruction d && Lambdas.is(d)) r.add(w.lambda(c, d, line[0]));
		}
		return r;
	}
	/** For the outermost class: everything inside it, the lambdas too, when there are any. */
	private List<ClassDesc> kept(String c) {
		if (!w.host(c).equals(c)) return List.of();
		var made = List.copyOf(w.user).stream().filter(k -> w.host(k).equals(c)).flatMap(k -> lambdas(k).stream()).distinct().map(World::desc).toList();
		if (made.isEmpty()) return made;
		var all = new LinkedHashSet<>(made);
		w.classes.get(c).findAttribute(Attributes.nestMembers()).ifPresent(a -> a.nestMembers().forEach(k -> all.add(k.asSymbol())));
		return List.copyOf(all);
	}

	/**
	 * The program uses this class, so on the JVM its start-up code would run now. Here it runs while compiling, and that is right only when it
	 * does nothing but work out values, the same on every day and machine: no clock, no files, no native methods, and no exception.
	 */
	void ready(String c, String what) { var why = why(c); if (!why.isEmpty()) throw new Refusal(Rule.START, what, why); }
	private boolean mine(String c) { return w.user.contains(c) || w.heap && w.ours.contains(c); }
	/** Why its start-up code cannot run here, or "". */
	String why(String c) {
		if (w.get(c) == null || !mine(c)) return ""; var why = bad.get(c); if (why != null) return why; why = ""; seen.clear(); root = c;
		if (w.supers(c).stream().filter(this::mine).anyMatch(w::starts)) try {
			if (w.ours.contains(c)) Class.forName(w.real(c)); else pure(c, c); if (!w.ours.contains(c)) Class.forName(World.dotted(c), true, this);
			if (w.heap) for (var f : w.get(c).fields()) if (f.flags().has(AccessFlag.STATIC) && !f.fieldTypeSymbol().isPrimitive()) image.possible(value(c, f.fieldName().stringValue()), World.dotted(c), Collections.newSetFromMap(new IdentityHashMap<>()));
		} catch (Impure | Refusal e) { why = e.getMessage(); } catch (Throwable e) { why = "running its class here failed with " + (e.getCause() == null ? e : e.getCause()); }
		bad.put(c, why); return why;
	}
	private String root;
	/** With a heap, objects can change. What another class holds may have changed by the time this one starts, unless it never can. */
	private void alone(FieldInstruction f) {
		var o = f.owner().asInternalName(); if (w.supers(root).contains(o) || !mine(o)) return; var name = f.name().stringValue(); var what = World.dotted(o) + "." + name;
		if (f.opcode() == Opcode.PUTSTATIC) throw new Impure("its start-up code sets " + what);
		if (f.opcode() == Opcode.GETSTATIC && (w.get(o).fields().stream().noneMatch(x -> x.fieldName().equalsString(name) && x.flags().has(AccessFlag.FINAL)) || !still(f.typeSymbol(), new HashSet<>()))) throw new Impure("its start-up code uses " + what + ", which can change");
	}
	private boolean still(ClassDesc d, Set<String> seen) {
		if (d.isPrimitive()) return true; var c = World.name(d); if (c.equals(World.STRING) || World.BOXES.contains(c) || !seen.add(c)) return true;
		return mine(c) && !w.isInterface(c) && w.classes.values().stream().toList().stream().map(k -> k.thisClass().asInternalName()).filter(k -> w.supers(k).contains(c)).allMatch(k -> w.supers(k).stream().flatMap(w::fields).allMatch(x -> x.flags().has(AccessFlag.FINAL) && still(x.fieldTypeSymbol(), seen)));
	}

	private void pure(String field, String c) {
		for (var k : w.supers(c))
			if (mine(k) && seen.add(k)) for (var m : w.get(k).methods()) if (m.methodName().equalsString("<clinit>")) pure(field, new Method(k, m));
	}
	private void pure(String field, Method m) {
		if (m.is(AccessFlag.NATIVE)) throw new Impure("its start-up code calls the native method " + World.dotted(m.owner()) + "." + m.name());
		if (m.model().code().isEmpty() || !seen.add(m.key())) return;
		var line = 0;
		for (var e : m.model().code().get()) switch (e) {
			case LineNumber l -> line = l.line();
			case InvokeInstruction i when w.user.contains(i.owner().asInternalName()) || w.heap && w.ours.contains(m.owner()) && !w.isInterface(i.owner().asInternalName()) && !same(i.owner().asInternalName(), i.name().stringValue()) && mine(i.owner().asInternalName()) -> {
				var o = i.owner().asInternalName();
				pure(field, o);
				for (var k : w.user.contains(o) ? w.user.stream().toList() : List.of(o)) if (w.supers(k).contains(o) || k.equals(o)) {
					var t = w.resolve(k, i.name().stringValue() + i.type().stringValue()); if (t != null && mine(t.owner())) pure(field, t);
				}
			}
			case InvokeInstruction i -> {
				var o = i.owner().asInternalName(); var n = i.name().stringValue(); if (!same(o, n)) throw new Impure("its start-up code calls " + World.dotted(o) + "." + n);
			}
			case InvokeDynamicInstruction d when Lambdas.is(d) -> {
				var t = w.resolve(w.lambda(m.owner(), d, line), d.name().stringValue() + ((MethodTypeDesc) d.bootstrapArgs().get(0)).descriptorString()); pure(field, t);
			}
			case FieldInstruction f when w.heap && (f.opcode() == Opcode.PUTSTATIC || f.opcode() == Opcode.GETSTATIC) -> { alone(f); if (w.user.contains(f.owner().asInternalName())) pure(field, f.owner().asInternalName()); }
			case FieldInstruction f when f.opcode() == Opcode.GETSTATIC && w.user.contains(f.owner().asInternalName()) -> pure(field, f.owner().asInternalName());
			default -> { }
		}
	}
	private boolean same(String o, String n) {
		if (n.equals("random") || n.equals("identityHashCode") || o.startsWith("[")) return o.startsWith("[");
		if (w.heap && (o.equals(World.OBJECT) || o.equals(World.ENUM)) && (n.equals("hashCode") || n.equals("toString") && o.equals(World.OBJECT))) return false;
		return SAME_EVERYWHERE.contains(o) || o.startsWith("java/util/function/") || w.supers(o).contains(World.THROWABLE) || o.equals("java/lang/System") && n.equals("arraycopy") || o.equals("java/lang/Class") && n.equals("desiredAssertionStatus");
	}
}
