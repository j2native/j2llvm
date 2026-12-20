package j2llvm;

import module java.base;
import module java.compiler;
import javax.tools.ToolProvider;

/** What the compiler reads: class files as they are, and Java sources through javac, in this JVM and without writing a class file. */
public final class Sources {
	/** The program's class files, the sources that some of them came from, and the classes that were taken from a library of Java because the program needs them. */
	record Read(List<byte[]> classes, Set<Path> used, Set<String> taken) { }
	/** javac's own words on what is wrong. */
	public static final class Wrong extends IllegalArgumentException { Wrong(String said) { super(said); } }

	private static final Pattern PACKAGE = Pattern.compile("^\\s*package\\s+([\\w.]+)\\s*;", Pattern.MULTILINE), EXPORT = Pattern.compile("@(?:\\w+\\.)*Export\\b");
	private static StandardJavaFileManager files;          // kept: javac reads the JDK once, and from then on starts warm

	static Read read(List<Path> places, List<Path> classpath, String main) throws IOException {
		var sources = places.stream().filter(Sources::is).toList(); var others = places.stream().filter(p -> !is(p)).toList(); var r = classes(others); var used = new TreeSet<Path>();
		if (!sources.isEmpty()) r.addAll(javac(sources, Stream.concat(others.stream(), classpath.stream()).toList(), main, used)); return new Read(r, used, take(r, classpath));
	}
	/** Adds what the program uses of the libraries on the class path, and what that uses again. */
	private static Set<String> take(List<byte[]> program, List<Path> classpath) throws IOException {
		var taken = new TreeSet<String>(); if (classpath.isEmpty() || program.isEmpty()) return taken; var urls = new ArrayList<URL>(); for (var p : classpath) urls.add(p.toUri().toURL()); var known = new HashSet<String>(); for (var b : program) known.add(ClassFile.of().parse(b).thisClass().asInternalName());
		try (var libraries = new URLClassLoader(urls.toArray(URL[]::new), null)) {
			for (int i = 0; i < program.size(); i++) for (var e : ClassFile.of().parse(program.get(i)).constantPool()) {
				if (!(e instanceof ClassEntry k)) continue; var c = k.asInternalName(); if (c.startsWith("[") || c.startsWith("java/") || c.startsWith("j2n/") || c.startsWith("org/teavm/interop/") || !known.add(c)) continue;
				var at = libraries.findResource(c + ".class"); if (at != null) try (var in = at.openStream()) { program.add(in.readAllBytes()); taken.add(c); }
			}
		}
		return taken;
	}
	private static List<byte[]> classes(List<Path> places) throws IOException {
		var r = new ArrayList<byte[]>();
		for (var p : places) if (Files.isDirectory(p)) { for (var f : below(p, ".class")) r.add(Files.readAllBytes(f)); } else if (!Files.exists(p)) throw new IllegalArgumentException(p + " is not there"); else try (var zip = FileSystems.newFileSystem(p)) { r.addAll(classes(List.of(zip.getPath("/")))); }
		return r;
	}
	static List<Path> below(Path folder, String end) throws IOException { try (var all = Files.walk(folder)) { return all.filter(f -> f.toString().endsWith(end)).sorted().toList(); } }
	/** A source file, or a folder with sources and no class files. */
	static boolean is(Path p) {
		if (!Files.isDirectory(p)) return p.toString().endsWith(".java");
		try (var all = Files.walk(p)) { var i = all.iterator(); var found = false; while (i.hasNext()) { var n = i.next().toString(); if (n.endsWith(".class")) return false; found |= n.endsWith(".java"); } return found; } catch (IOException e) { throw new UncheckedIOException(e); }
	}
	static boolean exports(Path source) throws IOException { return EXPORT.matcher(Files.readString(source)).find(); }

	/** The files javac begins with: those with exported methods, or the one with the main class. What they use is found from there, so the rest of a project may call this very library. */
	private static List<Path> first(Path place, String main) throws IOException {
		if (!Files.isDirectory(place)) return List.of(place); if (main != null) { var f = place.resolve(main.replaceAll("\\$.*", "").replace('.', '/') + ".java"); return Files.exists(f) ? List.of(f) : List.of(); }
		var r = new ArrayList<Path>(); for (var f : below(place, ".java")) if (exports(f)) r.add(f); return r;
	}
	/** Where a file's package begins. */
	private static Path root(Path place) throws IOException {
		if (Files.isDirectory(place)) return place; var m = PACKAGE.matcher(Files.readString(place)); var folder = place.toAbsolutePath().getParent(); if (!m.find()) return folder;
		var pack = Path.of(m.group(1).replace('.', '/')); if (!folder.endsWith(pack)) return folder; for (var _ : pack) folder = folder.getParent(); return folder;
	}
	private static synchronized List<byte[]> javac(List<Path> sources, List<Path> others, String main, Set<Path> used) throws IOException {
		var javac = ToolProvider.getSystemJavaCompiler(); if (javac == null) throw new IllegalArgumentException("Java sources need a JDK, and this is only a JRE"); if (files == null) files = javac.getStandardFileManager(null, Locale.ROOT, StandardCharsets.UTF_8);
		var begin = new LinkedHashSet<Path>(); var roots = new LinkedHashSet<Path>(); for (var s : sources) { begin.addAll(first(s, main)); roots.add(root(s)); }
		if (begin.isEmpty()) throw new IllegalArgumentException(main != null ? "no source of " + main + " below " + sources : "no method is marked @Export below " + sources);
		var out = new ArrayList<Made>(); var keep = new ForwardingJavaFileManager<JavaFileManager>(files) {
			@Override public JavaFileObject getJavaFileForOutput(Location l, String name, JavaFileObject.Kind kind, FileObject from) { var m = new Made(name, kind); out.add(m); return m; }
			@Override public boolean isSameFile(FileObject a, FileObject b) { return a.equals(b); }
			// the native part of a project is compiled without its module-info: what it uses is on the class path
			@Override public JavaFileObject getJavaFileForInput(Location l, String name, JavaFileObject.Kind kind) throws IOException { return l == StandardLocation.SOURCE_PATH && name.equals("module-info") ? null : super.getJavaFileForInput(l, name, kind); }

		};
		files.setLocationFromPaths(StandardLocation.SOURCE_PATH, roots); files.setLocationFromPaths(StandardLocation.CLASS_PATH, Stream.concat(others.stream(), Stream.of(names())).toList()); files.setLocationFromPaths(StandardLocation.CLASS_OUTPUT, List.of(Path.of(System.getProperty("java.io.tmpdir"))));
		var said = new StringWriter(); var task = (com.sun.source.util.JavacTask) javac.getTask(said, keep, null, List.of("-g", "-proc:none", "-implicit:class", "-nowarn", "-Xlint:none", "-XDsuppressNotes"), null, files.getJavaFileObjectsFromPaths(begin));
		task.addTaskListener(new com.sun.source.util.TaskListener() { @Override public void started(com.sun.source.util.TaskEvent e) { if (e.getKind() == com.sun.source.util.TaskEvent.Kind.PARSE && e.getSourceFile() != null) used.add(Path.of(e.getSourceFile().toUri())); } });
		if (!task.call()) throw new Wrong(said.toString().stripTrailing()); return out.stream().map(m -> m.bytes.toByteArray()).toList();
	}
	/** Where @Export and Address are: in this compiler's own jar, or in the jar of j2n beside it. */
	private static Path names() { try { return Path.of(j2n.Export.class.getProtectionDomain().getCodeSource().getLocation().toURI()); } catch (URISyntaxException e) { throw new IllegalStateException(e); } }

	private static final class Made extends SimpleJavaFileObject {
		final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		Made(String name, Kind kind) { super(URI.create("made:///" + name.replace('.', '/') + kind.extension), kind); }
		@Override public OutputStream openOutputStream() { return bytes; }
	}
}
