package j2llvm;

import module java.base;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

/** Java sources given to the compiler itself, and the mode in which it stays and builds again. */
class SourcesTest {
	static final String KERNEL = "package kernel; import j2n.*; class Kernel { @Export(name = \"value\") static int value(int n) { return Other.more(n) + 1; } }", OTHER = "package kernel; class Other { static int more(int n) { return n * 10; } }", APP = "package app; class App { int n = kernel.KernelNative.value(3); }";
	static Path project(String name) throws IOException {
		var f = Path.of("target", "sources", name).toAbsolutePath(); if (Files.exists(f)) try (var all = Files.walk(f)) { for (var x : all.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(x); }
		write(f, "kernel/Kernel.java", KERNEL); write(f, "kernel/Other.java", OTHER); write(f, "app/App.java", APP); return f;
	}
	static void write(Path folder, String file, String text) throws IOException { var f = folder.resolve("src").resolve(file); Files.createDirectories(f.getParent()); Files.writeString(f, text); }
	static int value(Path library, int n) throws Throwable { var copy = Files.copy(library, library.resolveSibling("copy" + System.nanoTime() + ".dll")); try (var a = Arena.ofConfined()) { return (int) Linker.nativeLinker().downcallHandle(SymbolLookup.libraryLookup(copy, a).findOrThrow("value"), FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT)).invokeExact(n); } }

	@Test void sources() throws Throwable {
		var f = project("plain"); var out = f.resolve("out.dll"); var b = new Build(); b.run(List.of(f.resolve("src")), out); assertEquals(31, value(out, 3)); assertEquals(Set.of(f.resolve("src/kernel/Kernel.java"), f.resolve("src/kernel/Other.java")), b.used);
		var one = Files.readAllBytes(out); new Build().run(List.of(f.resolve("src/kernel/Kernel.java")), out); assertArrayEquals(one, Files.readAllBytes(out));          // one file, and its package found around it
		var classes = Twice.javac(f.resolve("by-hand"), Map.of("Kernel.java", KERNEL, "Other.java", OTHER)); new Build().run(List.of(classes), out); assertArrayEquals(one, Files.readAllBytes(out));
		try (var all = Files.list(f)) { assertEquals(List.of(), all.filter(x -> x.getFileName().toString().startsWith(".j2llvm")).toList()); }
	}
	/** Classes of a library of Java: those that are used come along, and what the library itself exports does not. */
	@Test void classpath() throws Throwable {
		var f = project("classpath"); var library = Twice.javac(f.resolve("library"), Map.of("Scale.java", "package lib; public record Scale(int by) implements Scaling { public int of(int n) { return More.add(n) * by; } }", "Scaling.java", "package lib; public interface Scaling { int of(int n); }", "More.java", "package lib; class More { static int add(int n) { return n + 100; } @j2n.Export(name = \"more\") static int more() { return 1; } }", "Kind.java", "package lib; public enum Kind { ONE, TWO }", "Unused.java", "package lib; public class Unused { @j2n.Export(name = \"bad\") static String bad() { return null; } }"));
		var jar = f.resolve("lib.jar"); try (var z = new ZipOutputStream(Files.newOutputStream(jar)); var all = Files.walk(library)) { for (var c : all.filter(Files::isRegularFile).toList()) { z.putNextEntry(new ZipEntry(library.relativize(c).toString().replace('\\', '/'))); Files.copy(c, z); } }
		write(f, "kernel/Other.java", "package kernel; class Other { static int more(int n) { lib.Scaling s = new lib.Scale(n); return s.of(n) + lib.Kind.values().length - 2; } }");
		for (var p : List.of(library, jar)) { var out = f.resolve("out.dll"); var b = new Build(); b.classpath = List.of(p); b.run(List.of(f.resolve("src")), out); assertEquals(103 * 3 + 1, value(out, 3)); try (var a = Arena.ofConfined()) { var copy = Files.copy(out, f.resolve("exports.dll"), StandardCopyOption.REPLACE_EXISTING); assertTrue(SymbolLookup.libraryLookup(copy, a).find("more").isEmpty()); } }
	}
	/** A project that is a Java module: what it requires is known to Maven, and here everything on the class path is there anyway. */
	@Test void module() throws Throwable {
		var f = project("module"); write(f, "module-info.java", "module demo { requires j2n; requires some.other; exports kernel; }"); var out = f.resolve("out.dll"); new Build().run(List.of(f.resolve("src")), out); assertEquals(31, value(out, 3));
	}
	@Test void program() throws Exception {
		var f = project("program"); write(f, "tool/Tool.java", "package tool; public class Tool { public static void main(String[] args) { System.out.println(Part.text() + args.length); } }"); write(f, "tool/Part.java", "package tool; class Part { static String text() { return \"part \"; } }");
		var b = new Build(); b.main = "tool.Tool"; var exe = f.resolve("tool.exe"); b.run(List.of(f.resolve("src")), exe); assertEquals(new StartedTest.Said(0, "part 2\n"), StartedTest.run(Map.of(), List.of(exe.toString(), "a", "b")));
	}
	@Test void wrong() throws IOException {
		var f = project("wrong"); write(f, "kernel/Other.java", OTHER.replace("n * 10", "\"text\"")); var out = f.resolve("out.dll"); var e = assertThrows(Sources.Wrong.class, () -> new Build().run(List.of(f.resolve("src")), out)); assertTrue(e.getMessage().contains("Other.java:1: error: incompatible types"), e.getMessage()); assertFalse(Files.exists(out));
		assertTrue(assertThrows(IllegalArgumentException.class, () -> new Build().run(List.of(f.resolve("src/app")), out)).getMessage().contains("no method is marked @Export below")); assertTrue(assertThrows(IllegalArgumentException.class, () -> new Build().run(List.of(f.resolve("none")), out)).getMessage().contains("is not there"));
	}

	/** A function of a library that the linker never sees: @Import says what it is called. */
	@Test void ownLibrary() throws Exception {
		var f = project("own"); write(f, "kernel/Other.java", OTHER.replace("class Other {", "class Other { @j2n.Export(name = \"other\") static int other(int n) { return n + 50; }")); new Build().run(List.of(f.resolve("src")), f.resolve(j2n.Names.library("helper", j2n.Names.system()))); write(f, "Go.java", "import j2n.*; class Go { @Import(name = \"value\", module = \"helper\") static native int value(int n); @Import(name = \"other\", module = \"helper\") static native int other(int n); @Export(name = \"go\") static int go() { return value(4) + other(1); } }");

		var b = new Build(); b.entry = "go"; var exe = f.resolve("go.exe"); b.run(List.of(f.resolve("src/Go.java")), exe); assertEquals(92, StartedTest.run(Map.of("LD_LIBRARY_PATH", f.toString()), List.of(exe.toString())).code());
	}

	@Test @Timeout(120) void watched() throws Throwable {
		var f = project("watched"); var src = f.resolve("src"); var out = f.resolve("out.dll"); var b = new Build(); var built = new LinkedBlockingQueue<String>(); var stop = new AtomicBoolean();
		var watch = new Watch(List.of(src), () -> b.used, () -> { try { b.run(List.of(src), out); built.add("built"); } catch (Sources.Wrong | Refused e) { built.add("wrong"); } catch (Exception e) { built.add(e.toString()); } }, stop::get);
		var t = Thread.ofPlatform().start(() -> { try { watch.run(); } catch (Exception e) { built.add(e.toString()); } });
		try (var arena = Arena.ofConfined()) {
			assertEquals("built", next(built)); assertEquals(31, value(out, 3)); SymbolLookup.libraryLookup(out, arena);          // from here on the library is in use
			write(f, "kernel/Other.java", OTHER.replace("10", "20")); assertEquals("built", next(built)); assertEquals(61, value(out, 3));
			write(f, "app/App.java", APP + " class More { }"); assertNull(built.poll(2500, TimeUnit.MILLISECONDS));          // does not belong to the library
			write(f, "kernel/Other.java", OTHER.replace("10", "nothing")); assertEquals("wrong", next(built)); assertEquals(61, value(out, 3));
			write(f, "new/New.java", "package new_; class New { @j2n.Export(name = \"more\") static int more() { return 5; } }"); assertEquals("wrong", next(built));
			var slow = Files.newOutputStream(src.resolve("kernel/Other.java")); for (var part : OTHER.split("(?<= )")) { slow.write(part.getBytes()); slow.flush(); Thread.sleep(4); } slow.close(); String last; do last = next(built); while (last.equals("wrong")); assertEquals("built", last); assertEquals(31, value(out, 3));
		} finally { stop.set(true); t.join(); }
		assertTrue(built.stream().allMatch("built"::equals), built.toString());
	}
	private static String next(BlockingQueue<String> built) throws InterruptedException { return built.poll(30, TimeUnit.SECONDS); }
}
