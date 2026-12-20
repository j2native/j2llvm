package j2n;

import module java.base;

/** What code rewritten by {@link Loader} calls: C functions by name or by address, and Java methods as C functions. */
public final class Bind {
	private static final Linker C = Linker.nativeLinker();
	private static final MethodHandle TO_LONG = handle("number", MethodType.methodType(long.class, Address.class)), OF_FUNCTION = handle("number", MethodType.methodType(long.class, Function.class)), TO_ADDRESS = handle("pointer", MethodType.methodType(Address.class, long.class));
	private static final List<String> LIBRARIES = Stream.concat(Stream.of(System.getProperty("j2n.libraries", "").split("[;,]")), Stream.of(System.getProperty("os.name").startsWith("Windows") ? "kernel32" : "")).filter(s -> !s.isEmpty()).toList();

	static long number(Address a) { return a == null ? 0 : a.toLong(); }
	static long number(Function f) { return f == null ? 0 : f.at; }
	static Address pointer(long v) { return Address.fromLong(v); }
	private static MethodHandle handle(String name, MethodType t) { try { return MethodHandles.lookup().findStatic(Bind.class, name, t); } catch (ReflectiveOperationException e) { throw new ExceptionInInitializerError(e); } }

	/** The bootstrap method of a call to an @Import method. */
	public static CallSite function(MethodHandles.Lookup l, String name, MethodType t, String module, int variadic) {
		var dots = variadic >= 0 ? variadic : Names.dots(name, module); var n = t.parameterCount(); if (variadic > n) throw new IllegalArgumentException("variadic = " + variadic + " for " + name + ", which has " + n + " parameters");
		if (dots < 0 || dots >= n) return new ConstantCallSite(java(C.downcallHandle(find(name, module), descriptor(t)), t));
		var c = t; for (int i = dots; i < n; i++) c = c.changeParameterType(i, behind(t.parameterType(i)));
		return new ConstantCallSite(MethodHandles.explicitCastArguments(java(C.downcallHandle(find(name, module), descriptor(c), Linker.Option.firstVariadicArg(dots)), c), t));
	}
	/** What C makes of a number in the place of the dots. */
	private static Class<?> behind(Class<?> c) { return c == float.class ? double.class : c == byte.class || c == short.class || c == char.class || c == boolean.class ? int.class : c; }
	/** The bootstrap method of a call through a Function: the first argument is that object. */
	public static CallSite through(MethodHandles.Lookup l, String name, MethodType t) throws ReflectiveOperationException {
		var plain = t.dropParameterTypes(0, 1);
		var at = MethodHandles.lookup().findStatic(Bind.class, "target", MethodType.methodType(MemorySegment.class, Function.class));
		return new ConstantCallSite(MethodHandles.filterArguments(java(C.downcallHandle(descriptor(plain)), plain.insertParameterTypes(0, MemorySegment.class)), 0, at).asType(t));
	}
	static MemorySegment target(Function f) { return MemorySegment.ofAddress(f.at); }

	private static MemorySegment find(String name, String module) {
		var forms = Names.forms(name, Names.system(), System.getProperty("os.arch").equals("aarch64"));
		for (var lib : module.isEmpty() ? LIBRARIES : List.of(module)) { var in = SymbolLookup.libraryLookup(Names.library(lib, Names.system()), Arena.global()); for (var n : forms) { var f = in.find(n); if (f.isPresent()) return f.get(); } }
		return SymbolLookup.loaderLookup().find(name).or(() -> forms.stream().flatMap(n -> C.defaultLookup().find(n).stream()).findFirst()).orElseThrow(() -> new UnsatisfiedLinkError("no C function '" + name + "' in " + (module.isEmpty() ? LIBRARIES : module) + "; name its library with -Dj2n.libraries=<names> or @Import(module = ...)"));
	}
	private static MethodHandle java(MethodHandle c, MethodType t) {
		for (int i = 0; i < t.parameterCount(); i++) { var p = t.parameterType(i); if (p == Address.class) c = MethodHandles.filterArguments(c, i, TO_LONG); else if (Function.class.isAssignableFrom(p)) c = MethodHandles.filterArguments(c, i, OF_FUNCTION.asType(MethodType.methodType(long.class, p))); }
		return t.returnType() == Address.class ? MethodHandles.filterReturnValue(c, TO_ADDRESS) : c;
	}
	private static FunctionDescriptor descriptor(MethodType t) {
		var ps = t.parameterList().stream().map(Bind::layout).toArray(MemoryLayout[]::new);
		return t.returnType() == void.class ? FunctionDescriptor.ofVoid(ps) : FunctionDescriptor.of(layout(t.returnType()), ps);
	}
	private static MemoryLayout layout(Class<?> c) {
		if (Function.class.isAssignableFrom(c)) return ValueLayout.JAVA_LONG;
		return switch (c.descriptorString()) {
			case "I" -> ValueLayout.JAVA_INT; case "J" -> ValueLayout.JAVA_LONG; case "F" -> ValueLayout.JAVA_FLOAT; case "D" -> ValueLayout.JAVA_DOUBLE;
			case "B" -> ValueLayout.JAVA_BYTE; case "S" -> ValueLayout.JAVA_SHORT; case "C" -> ValueLayout.JAVA_CHAR; case "Z" -> ValueLayout.JAVA_BOOLEAN;
			case "Lj2n/Address;" -> ValueLayout.JAVA_LONG; default -> throw new IllegalArgumentException("C knows numbers and Address, not " + c.getName());
		};
	}

	/** A cast to a Function class: an Address becomes an object that calls the function there. */
	public static Object as(Object o, Class<? extends Function> type) { return o instanceof Address a ? a.toLong() == 0 ? null : at(type, a.toLong()) : o; }
	/** A cast to Address: a Function becomes the address of its function. */
	public static Address address(Object o) { return o instanceof Function f ? Address.fromLong(f.at) : (Address) o; }

	static <T extends Function> T back(Class<T> type, Class<?> owner, String name) {
		try {
			var how = declared(type); var t = MethodType.methodType(how.getReturnType(), how.getParameterTypes());
			var target = MethodHandles.privateLookupIn(owner, MethodHandles.lookup()).findStatic(owner, name, t);
			for (int i = 0; i < t.parameterCount(); i++) if (t.parameterType(i) == Address.class) target = MethodHandles.filterArguments(target, i, TO_ADDRESS);
			if (t.returnType() == Address.class) target = MethodHandles.filterReturnValue(target, TO_LONG);
			return at(type, C.upcallStub(target, descriptor(t), Arena.global()).address());
		} catch (ReflectiveOperationException e) { throw new IllegalArgumentException(owner.getName() + "." + name + " cannot stand for a " + type.getName(), e); }
	}
	private static java.lang.reflect.Method declared(Class<?> type) { return Arrays.stream(type.getDeclaredMethods()).filter(m -> Modifier.isAbstract(m.getModifiers())).findFirst().orElseThrow(() -> new IllegalArgumentException(type.getName() + " has no abstract method")); }

	private static final ClassValue<MethodHandle> MADE = new ClassValue<>() { @Override protected MethodHandle computeValue(Class<?> type) { return implement(type); } };
	private static <T extends Function> T at(Class<T> type, long at) {
		try { var f = type.cast(MADE.get(type).invoke()); ((Function) f).at = at; return f; } catch (Throwable e) { throw new IllegalStateException(e); }
	}
	/** The constructor of a class that fills in the one abstract method with a call to the address. */
	private static MethodHandle implement(Class<?> type) {
		try {
			var m = declared(type); var up = type.describeConstable().orElseThrow(); var self = ClassDesc.of(type.getName() + "$C");
			var t = MethodType.methodType(m.getReturnType(), m.getParameterTypes()).describeConstable().orElseThrow();
			var boot = MethodHandleDesc.ofMethod(DirectMethodHandleDesc.Kind.STATIC, ClassDesc.of("j2n.Bind"), "through", MethodTypeDesc.ofDescriptor("(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;"));
			var b = ClassFile.of().build(self, c -> c.withSuperclass(up).withFlags(ClassFile.ACC_PUBLIC)
				.withMethodBody("<init>", ConstantDescs.MTD_void, ClassFile.ACC_PUBLIC, k -> k.aload(0).invokespecial(up, "<init>", ConstantDescs.MTD_void).return_())
				.withMethodBody(m.getName(), t, ClassFile.ACC_PUBLIC, k -> {
					k.aload(0); for (int i = 0, at = 1; i < t.parameterCount(); i++) { var kind = TypeKind.from(t.parameterType(i)); k.loadLocal(kind, at); at += kind.slotSize(); }
					k.invokedynamic(DynamicCallSiteDesc.of(boot, "call", t.insertParameterTypes(0, ClassDesc.of("j2n.Function")))).return_(TypeKind.from(t.returnType()));
				}));
			if (!(type.getClassLoader() instanceof Loader l)) throw new IllegalStateException("a Function class works on the JVM only with -Djava.system.class.loader=j2n.Loader");
			return MethodHandles.publicLookup().findConstructor(l.define(b), MethodType.methodType(void.class));
		} catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
	}
}
