package j2n;

import module java.base;
import java.lang.classfile.Attributes;

/**
 * Runs code with @Import methods and Function classes on the plain JVM, without an agent: {@code java -Djava.system.class.loader=j2n.Loader ...}
 * (with -Xlog:cds=off the JVM does not remark on that).
 * While a class is loaded, an @Import method gets a body that calls the C function, and the two casts between Address and a Function class get
 * a meaning. Classes written with TeaVM's names for these types are read as well. Code that uses only Address and @Export does not need it.
 */
public final class Loader extends ClassLoader {
	private static final ClassDesc BIND = ClassDesc.of("j2n.Bind"), FUNCTION = ClassDesc.of("j2n.Function"), ADDRESS = ClassDesc.of("j2n.Address");
	private static final DirectMethodHandleDesc LINK = MethodHandleDesc.ofMethod(DirectMethodHandleDesc.Kind.STATIC, BIND, "function", MethodTypeDesc.ofDescriptor("(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/String;)Ljava/lang/invoke/CallSite;"));
	static { registerAsParallelCapable(); }
	private final Map<String, Boolean> functions = new ConcurrentHashMap<>();

	/** Takes its classes from where the parent finds them. */
	public Loader(ClassLoader parent) { super("j2n", parent); }

	@Override protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
		synchronized (getClassLoadingLock(name)) {
			var c = findLoadedClass(name); if (c != null) return c; if (name.startsWith("j2n.") || name.startsWith("org.teavm.interop.")) return super.loadClass(name, resolve);
			var b = file(name.replace('.', '/')); if (b == null) return super.loadClass(name, resolve);
			var pack = name.substring(0, Math.max(0, name.lastIndexOf('.'))); if (!pack.isEmpty() && getDefinedPackage(pack) == null) definePackage(pack, null, null, null, null, null, null, null);
			b = rewritten(Names.ours(b)); return defineClass(name, b, 0, b.length);
		}
	}
	Class<?> define(byte[] b) { return defineClass(null, b, 0, b.length); }
	/** A class of the program; null for one of the JDK. */
	private byte[] file(String c) {
		var at = getParent().getResource(c + ".class"); if (at == null || at.getProtocol().equals("jrt")) return null;
		try (var in = at.openStream()) { return in.readAllBytes(); } catch (IOException e) { throw new UncheckedIOException(e); }
	}
	private boolean function(ClassDesc d) {
		if (d.equals(FUNCTION)) return true; if (!d.isClassOrInterface() || d.equals(ConstantDescs.CD_Object)) return false;
		var c = d.descriptorString().substring(1, d.descriptorString().length() - 1); var known = functions.get(c); if (known != null) return known;
		var b = file(c); var r = b != null && ClassFile.of().parse(Names.ours(b)).superclass().filter(s -> function(s.asSymbol())).isPresent(); functions.put(c, r); return r;
	}

	private byte[] rewritten(byte[] b) {
		var m = ClassFile.of().parse(b); if (!uses(m)) return b;
		return ClassFile.of(ClassFile.ClassHierarchyResolverOption.of(ClassHierarchyResolver.ofResourceParsing(getParent()).orElse(ClassHierarchyResolver.defaultResolver()))).transformClass(m, (c, e) -> {
			if (!(e instanceof MethodModel k)) c.with(e);
			else if (k.flags().has(AccessFlag.NATIVE) && imported(k) instanceof String[] f) c.withMethodBody(k.methodName(), k.methodType(), k.flags().flagsMask() & ~ClassFile.ACC_NATIVE, x -> call(x, f, k.methodTypeSymbol()));
			else c.transformMethod(k, MethodTransform.transformingCode(this::casts));
		});
	}
	private static boolean uses(ClassModel m) { for (var e : m.constantPool()) if (e instanceof Utf8Entry u && u.stringValue().contains("j2n/")) return true; return false; }
	/** The name and the library of a C function. */
	private static String[] imported(MethodModel m) {
		var a = m.findAttribute(Attributes.runtimeVisibleAnnotations()).stream().flatMap(x -> x.annotations().stream()).filter(x -> x.className().equalsString("Lj2n/Import;")).findFirst().orElse(null);
		if (a == null) return null;
		var r = new String[] { "", "" }; for (var e : a.elements()) r[e.name().equalsString("name") ? 0 : 1] = ((AnnotationValue.OfString) e.value()).stringValue(); return r;
	}
	private static void call(CodeBuilder b, String[] f, MethodTypeDesc t) {
		for (int i = 0, at = 0; i < t.parameterCount(); i++) { var k = TypeKind.from(t.parameterType(i)); b.loadLocal(k, at); at += k.slotSize(); }
		b.invokedynamic(DynamicCallSiteDesc.of(LINK, f[0], t, f[1])).return_(TypeKind.from(t.returnType()));
	}
	private void casts(CodeBuilder b, CodeElement e) {
		if (!(e instanceof TypeCheckInstruction t) || t.opcode() != Opcode.CHECKCAST) { b.with(e); return; }
		var to = t.type().asSymbol();
		if (to.equals(ADDRESS)) b.invokestatic(BIND, "address", MethodTypeDesc.of(ADDRESS, ConstantDescs.CD_Object));
		else if (function(to)) b.ldc(to).invokestatic(BIND, "as", MethodTypeDesc.of(ConstantDescs.CD_Object, ConstantDescs.CD_Object, ConstantDescs.CD_Class)).with(e);
		else b.with(e);
	}
}
