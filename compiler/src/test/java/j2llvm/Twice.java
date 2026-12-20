package j2llvm;

import module java.base;
import module java.compiler;
import javax.tools.ToolProvider;
import java.lang.reflect.Method;
import j2n.*;

/** One program, compiled by javac once and run twice: on this JVM, and as native code from the same class files. */
final class Twice implements AutoCloseable {
	final Arena arena = Arena.ofShared(); final Map<String, Method> java = new TreeMap<>(); final Map<String, MethodHandle> natives = new TreeMap<>(); final Path folder, library;

	/** Where the JVM finds Address and the annotations. */
	static final Path NAMES; static { try { NAMES = Path.of(Address.class.getProtectionDomain().getCodeSource().getLocation().toURI()); } catch (URISyntaxException e) { throw new ExceptionInInitializerError(e); } }

	/** The sources, by file name. */
	Twice(String name, Map<String, String> sources, String cpu) throws Exception { this(name, sources, cpu, false); }
	Twice(String name, Map<String, String> sources, String cpu, boolean heap) throws Exception {
		folder = Path.of("target", "twice", name + (heap ? "-heap" : "")).toAbsolutePath(); var classes = javac(folder, sources);
		library = folder.resolve(name + ".dll"); var b = new Build(); b.heap = heap; if ("smallest".equals(cpu)) b.level = "z"; else b.cpu = cpu != null && Target.host().arm() ? "native" : cpu; b.keep = Boolean.getBoolean("keep"); b.run(List.of(classes), library); if (Boolean.getBoolean("times")) System.out.println(name + " " + b.took);
		var loader = loader(classes); var found = SymbolLookup.libraryLookup(library, arena);
		try (var all = Files.walk(classes)) {
			for (var f : all.filter(f -> f.toString().endsWith(".class")).toList()) for (var m : loader.loadClass(classes.relativize(f).toString().replace(".class", "").replace('\\', '.').replace('/', '.')).getDeclaredMethods()) {
				var e = m.getAnnotation(Export.class); if (e == null) continue; m.setAccessible(true); java.put(e.name(), m);
				var ps = Arrays.stream(m.getParameterTypes()).map(Twice::layout).toArray(MemoryLayout[]::new); natives.put(e.name(), Linker.nativeLinker().downcallHandle(found.findOrThrow(e.name()), m.getReturnType() == void.class ? FunctionDescriptor.ofVoid(ps) : FunctionDescriptor.of(layout(m.getReturnType()), ps)));
			}
		}
	}
	private static MemoryLayout layout(Class<?> c) { return switch (c.descriptorString()) { case "I" -> ValueLayout.JAVA_INT; case "J" -> ValueLayout.JAVA_LONG; case "F" -> ValueLayout.JAVA_FLOAT; case "D" -> ValueLayout.JAVA_DOUBLE; case "B" -> ValueLayout.JAVA_BYTE; case "S" -> ValueLayout.JAVA_SHORT; case "C" -> ValueLayout.JAVA_CHAR; case "Z" -> ValueLayout.JAVA_BOOLEAN; default -> ValueLayout.JAVA_LONG; }; }

	/** The program as the plain JVM sees it, its C functions included. */
	static ClassLoader loader(Path classes) throws IOException { return new Loader(new URLClassLoader(new URL[] { classes.toUri().toURL() }, Twice.class.getClassLoader())); }

	static Path javac(Path folder, Map<String, String> sources) throws IOException {
		if (Files.exists(folder)) try (var old = Files.walk(folder)) { for (var f : old.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(f); }
		var classes = Files.createDirectories(folder.resolve("classes")); var files = new ArrayList<Path>();
		for (var s : sources.entrySet()) { var f = folder.resolve(s.getKey()); Files.writeString(f, s.getValue()); files.add(f); }
		var javac = ToolProvider.getSystemJavaCompiler(); var said = new StringWriter();
		if (!javac.getTask(said, null, null, List.of("-g", "-d", classes.toString(), "-cp", System.getProperty("java.class.path"), "-proc:none", "-nowarn", "-XDsuppressNotes"), null, javac.getStandardFileManager(null, null, null).getJavaFileObjects(files.toArray(Path[]::new))).call()) throw new IllegalStateException(folder + "\n" + said);
		return classes;
	}

	/** Runs both. Throws what the JVM threw, without running the native code, which would end this process. */
	String differs(String name, Object... args) throws Throwable {
		var mine = memory(args); var theirs = memory(args); Object a;
		try { a = java.get(name).invoke(null, with(args, mine, true)); } catch (InvocationTargetException e) { throw e.getCause(); }
		var b = natives.get(name).invokeWithArguments(with(args, theirs, false));
		for (int i = 0; i < mine.size(); i++) { var at = mine.get(i).mismatch(theirs.get(i)); if (at >= 0) return name + show(args) + ": memory differs at byte " + at + " (" + folder + ")"; }
		return bits(a).equals(bits(b)) ? null : name + show(args) + ": the JVM says " + a + ", native says " + b + " (" + folder + ")";
	}
	private static String show(Object[] args) { return Arrays.stream(args).map(x -> x instanceof byte[] b ? "bytes " + Arrays.hashCode(b) : x.toString()).collect(Collectors.joining(", ", "(", ")")); }
	private List<MemorySegment> memory(Object[] args) { return Arrays.stream(args).filter(x -> x instanceof byte[]).map(x -> arena.allocate(((byte[]) x).length, 4096).copyFrom(MemorySegment.ofArray((byte[]) x))).toList(); }
	private static Object[] with(Object[] args, List<MemorySegment> memory, boolean java) { var m = memory.iterator(); return Arrays.stream(args).map(x -> !(x instanceof byte[]) ? x : java ? Address.fromLong(m.next().address()) : (Object) m.next().address()).toArray(); }

	/** NaN is one value here: its spare bits depend on the processor, on the JVM as well. */
	private static Object bits(Object v) { return switch (v) { case null -> "void"; case Float f -> Float.floatToIntBits(f); case Double d -> Double.doubleToLongBits(d); case Address p -> p.toLong(); default -> v; }; }
	@Override public void close() { arena.close(); }
}
