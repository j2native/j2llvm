package j2llvm;

import module java.base;
import module java.compiler;
import javax.tools.ToolProvider;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;
import j2n.*;

/** The classes through which the JVM calls a library: right calls give the right numbers, wrong ones do not compile, and a library that was made from something else is not used. */
class BindingsTest {
	static final String SAID = "23 327670.0 truefalse -128 0 -32768 2 1.5 2199023255552 5 42 [1, 4, 6, 4]15 refused wrong 0";          // 1 - 3 + 65535 * 5 - 14 - 33 - 52 + 25.5 + 47.5 + 23
	static final Path FOLDER = Path.of("target", "bindings").toAbsolutePath(), CLASSES = FOLDER.resolve("classes"), GENERATED = FOLDER.resolve("generated"), LIBRARIES = FOLDER.resolve("resources", Library.folder(Names.system(), Target.host().arm() ? "arm64" : "x64"));

	@BeforeAll static void make() throws IOException {
		Twice.javac(FOLDER, Map.of("Sums.java", Files.readString(Path.of("src/test/bindings/Sums.java")))); Files.createDirectories(LIBRARIES); library(CLASSES, GENERATED);
		var files = new ArrayList<Path>(List.of(Path.of("src/test/bindings/Use.java"))); try (var all = Files.walk(GENERATED)) { all.filter(f -> f.toString().endsWith(".java")).forEach(files::add); } assertEquals(3, files.size()); assertEquals("", javac(files.toArray(Path[]::new)));
	}
	static void library(Path classes, Path generated) throws IOException { var b = new Build(); b.bindings = generated; b.run(List.of(classes), LIBRARIES.resolve(Names.library("sums", Names.system()))); }
	/** What the compiler says, nothing when all is well. */
	static String javac(Path... files) throws IOException {
		var javac = ToolProvider.getSystemJavaCompiler(); var said = new StringWriter();
		return javac.getTask(said, null, null, List.of("-d", CLASSES.toString(), "-cp", CLASSES + File.pathSeparator + Twice.NAMES, "-proc:none", "-Werror", "-Xlint:all,-restricted,-classfile"), null, javac.getStandardFileManager(null, null, null).getJavaFileObjects(files)).call() ? "" : said.toString();
	}
	static String java(Path place, Path home, String... options) throws Exception {
		var c = new ArrayList<>(List.of(ProcessHandle.current().info().command().orElseThrow(), "-XX:TieredStopAtLevel=1", "--enable-native-access=ALL-UNNAMED", "-Duser.home=" + home, "-cp", Stream.of(CLASSES, Twice.NAMES, place).map(Path::toString).collect(Collectors.joining(File.pathSeparator)))); c.addAll(List.of(options)); c.add("Use");
		var p = new ProcessBuilder(c).redirectErrorStream(true).start(); var said = new String(p.getInputStream().readAllBytes()); p.waitFor(); return said.strip();
	}

	@Test void found() throws Exception {
		var none = FOLDER.resolve("nowhere"); assertEquals(SAID, java(FOLDER.resolve("resources"), none)); assertEquals(SAID, java(none, none, "-Dj2n.path=" + none + File.pathSeparator + LIBRARIES)); assertFalse(Files.exists(none));
		var missing = java(none, none, "-Dj2n.path=" + none); assertTrue(missing.contains("not in -Dj2n.path=" + none + ", and the class path has no " + Library.folder(Names.system(), "")), missing);
	}
	@Test void insideAJar() throws Exception {
		var jar = FOLDER.resolve("sums.jar"); var file = LIBRARIES.resolve(Names.library("sums", Names.system())); var home = Files.createDirectories(FOLDER.resolve("home")); try (var z = new ZipOutputStream(Files.newOutputStream(jar))) { z.putNextEntry(new ZipEntry(FOLDER.resolve("resources").relativize(file).toString().replace('\\', '/'))); Files.copy(file, z); }
		assertEquals(SAID, java(jar, home)); Path copy; try (var all = Files.walk(home)) { var files = all.filter(Files::isRegularFile).toList(); assertEquals(1, files.size()); copy = files.getFirst(); }
		var was = Files.getLastModifiedTime(copy); assertEquals(SAID, java(jar, home)); assertEquals(was, Files.getLastModifiedTime(copy)); Files.write(copy, new byte[] { 1, 2, 3 }); assertEquals(SAID, java(jar, home)); assertArrayEquals(Files.readAllBytes(file), Files.readAllBytes(copy));
		var blocked = FOLDER.resolve("blocked"); Files.writeString(blocked, "a file where the folder should be"); assertEquals(SAID, java(jar, blocked));
	}
	/** A call that C would take and answer with garbage. */
	@Test void wrongCalls() throws IOException {
		for (var wrong : List.of("SumsNative.library(1.5)", "SumsNative.flip(1)", "SumsNative.put(5L, 1)", "SumsNative.put(null)", "SumsNative.next()", "int n = SumsNative.library(1)", "SumsNative.after(new byte[4], 1)", "SumsNative.next(1, 2)", "byte b = SumsNative.next(1)", "SumsNative.missing()", "new SumsNative()")) {
			var f = FOLDER.resolve("Wrong.java"); Files.writeString(f, "import made.here.*; class Wrong { static void run() { " + wrong + "; } }"); assertNotEquals("", javac(f), wrong);
		}
		var f = FOLDER.resolve("Wrong.java"); Files.writeString(f, "import made.here.*; class Wrong { static void run() { SumsNative.put(null, 1); long n = SumsNative.next(1); } }"); assertEquals("", javac(f));          // and these are right
	}
	/** The bindings of yesterday with the library of today. */
	@Test void notMadeTogether() throws Exception {
		var other = Files.createDirectories(FOLDER.resolve("other")); var source = Files.readString(Path.of("src/test/bindings/Sums.java")); var classes = Twice.javac(FOLDER.resolve("changed"), Map.of("Sums.java", source.replace("half(float FLOAT)", "half(double FLOAT)").replace("{ return FLOAT / 2; }", "{ return (float) FLOAT / 2; }")));
		var b = new Build(); b.bindings = other; b.run(List.of(classes), other.resolve(Names.library("sums", Names.system()))); var said = java(other, other, "-Dj2n.path=" + other); assertTrue(said.contains("UnsatisfiedLinkError") && said.contains("were not made together"), said);
	}
	/** The library from before a method became critical: its code may do what a critical call must not. */
	@Test void criticalSinceThen() throws Exception {
		var other = Files.createDirectories(FOLDER.resolve("before")); var source = Files.readString(Path.of("src/test/bindings/Sums.java")); var classes = Twice.javac(FOLDER.resolve("not-critical"), Map.of("Sums.java", source.replace("name = \"sum\", critical = true", "name = \"sum\"")));
		var b = new Build(); b.bindings = other; b.run(List.of(classes), other.resolve(Names.library("sums", Names.system()))); var said = java(other, other, "-Dj2n.path=" + other); assertTrue(said.contains("were not made together"), said);
		var text = Files.readString(other.resolve("made/here/SumsNative.java")); assertTrue(text.contains("LIBRARY.function(\"sum\"") && text.contains("LIBRARY.critical(\"double_all\""), text);
	}
	/** Class files that were compiled when the annotation had only a name, as TeaVM's still has. */
	@Test void onlyAName() throws IOException {
		var classes = Twice.javac(FOLDER.resolve("old"), Map.of("Export.java", "package org.teavm.interop; import java.lang.annotation.*; @Retention(RetentionPolicy.RUNTIME) public @interface Export { String name(); }", "Old.java", "package old; class Old { @org.teavm.interop.Export(name = \"twice\") static int twice(int n) { return n * 2; } }"));
		var place = FOLDER.resolve("old-generated"); var b = new Build(); b.bindings = place; b.run(List.of(classes), FOLDER.resolve("old").resolve(Names.library("old", Names.system()))); assertTrue(Files.readString(place.resolve("old/OldNative.java")).contains("LIBRARY.function(\"twice\""));
	}
	/** The methods read as in the source. */
	@Test void parameters() throws IOException {
		var s = Files.readString(GENERATED.resolve("made/here/SumsNative.java")); for (var l : List.of("public static double all(boolean a, byte b, char c, short d, int e, long f, float g, double h, MemorySegment i) {", "public static MemorySegment after(MemorySegment p, long n) {", "public static float half(float p0) {", "public static long library(long LIBRARY) {", "public static void put(MemorySegment to, int v) {", "/** {@code put}, Sums.java:" + (lineOf("\"put\"")) + " */", "/** {@code sum}, Sums.java:" + (lineOf("\"sum\"")) + ". A critical call: Java arrays may be passed", "DOUBLE_ALL = LIBRARY.critical(\"double_all\"", " PUT = LIBRARY.function(\"put\"")) assertTrue(s.contains(l), l);
	}
	private static int lineOf(String text) throws IOException { var all = Files.readAllLines(Path.of("src/test/bindings/Sums.java")); for (int i = 0; i < all.size(); i++) if (all.get(i).contains(text)) return i + 1; return 0; }
	@Test void names() { for (var p : List.of("shapes.dll shapes", "a/libshapes.so shapes", "lib.so lib", "libx.so.3 x", "plain plain")) assertEquals(p.split(" ")[1], Bindings.name(Path.of(p.split(" ")[0]))); }
	@Test void notForAProgram() { var b = new Build(); b.entry = "inner"; b.bindings = GENERATED; assertTrue(assertThrows(IllegalArgumentException.class, () -> b.run(List.of(CLASSES), FOLDER.resolve("p.exe"))).getMessage().contains("bindings are for a library")); }
}
