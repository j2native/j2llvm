package j2llvm;

import module java.base;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.*;
import j2n.Address;

/** Whole programs: the same class started by java and as a native program, with the same command line and environment. */
class StartedTest {
	record Said(int code, String out) { }
	static Said run(Map<String, String> more, List<String> command) throws Exception {
		var b = new ProcessBuilder(command); b.environment().putAll(more); var error = b.redirectError(ProcessBuilder.Redirect.DISCARD).start(); var out = new String(error.getInputStream().readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n"); return new Said(error.waitFor(), out);
	}
	static Path program(String name, Path source, Path... libraries) throws Exception {
		var classes = Twice.javac(Path.of("target", "started-" + name.toLowerCase()).toAbsolutePath(), Map.of(name + ".java", Files.readString(source))); var exe = classes.resolveSibling(name.toLowerCase() + ".exe");
		var b = new Build(); b.heap = true; b.main = name; b.level = "z"; b.libraries = List.of(libraries); b.run(List.of(classes), exe); return exe;
	}

	@Test void same() throws Exception {
		var exe = program("Started", Path.of("src/test/started/Started.java")); var java = ProcessHandle.current().info().command().orElseThrow(); var r = new Random(11); var bad = new ArrayList<String>(); var code = Charset.forName(System.getProperty("sun.jnu.encoding")).newEncoder();
		var more = Map.of("J2N_PLAIN", "a value", "J2N_PLAIN2", "x=y=z", "J2N_EMPTY", "", "J2N_\u00c4\u4e2d\ud83d\ude00", "\u00e9 \ud83d\ude00 \u4e2d");
		var lines = new ArrayList<List<String>>(List.of(List.of(), List.of("exit", "0"), List.of("exit", "3"), List.of("exit", "200"), List.of("fail"), List.of("", "a b", "\u00e9\u4e2d", "\ud83d\ude00", "tab\there", "'single'", "a\\b\\", "--x=y", "%PATH%", "$HOME")));
		for (int i = 0; i < 12; i++) lines.add(IntStream.range(0, r.nextInt(12)).mapToObj(_ -> r.ints(r.nextInt(6), 0, 9).mapToObj(k -> List.of("a", " ", "\\", "\t", "\u00fc", "\u20ac", "\ud83d\ude80", "z", "'").get(k)).collect(Collectors.joining())).toList());
		for (var args : lines) {
			var theirs = new ArrayList<>(List.of(java, "-XX:TieredStopAtLevel=1", "-cp", exe.resolveSibling("classes").toString(), "Started")); theirs.addAll(args); var mine = new ArrayList<>(List.of(exe.toString())); mine.addAll(args);
			var told = new Said(args.isEmpty() ? 0 : args.getFirst().equals("exit") ? Integer.parseInt(args.get(1)) : args.getFirst().equals("fail") ? 1 : 0, args.size() + "\n0.30000000000000004 0.33333334 5\n1.0E21\n-0.0\nok\ntrue\nnull\n" + Stream.concat(args.stream(), Stream.of("a value", "", "\u00e9 \ud83d\ude00 \u4e2d", null, "x=y=z", null, null, null)).map(StartedTest::shown).collect(Collectors.joining()));
			var b = run(more, mine); if (!told.equals(b)) bad.add(args + ": wanted " + told + ", native says " + b); if (!args.stream().allMatch(code::canEncode)) continue;          // the JVM on Windows loses what its code page has no place for
			var a = run(more, theirs); if (!a.equals(b)) bad.add(args + ": the JVM says " + a + ", native says " + b);
		}
		assertTrue(bad.isEmpty(), () -> String.join("\n", bad));
	}

	private static String shown(String s) { return (s == null ? "null" : s.chars().mapToObj(c -> Integer.toHexString(c) + " ").collect(Collectors.joining())) + "\n"; }

	/** Bytes that are no text at all, as C may hand them over. */
	@Test void bytes() throws Throwable {
		var l = MethodHandles.privateLookupIn(Class.forName("j2llvm.rt.Utf8"), MethodHandles.lookup()); var at = l.findStatic(l.lookupClass(), "at", MethodType.methodType(long.class, Address.class, int.class)); var put = l.findStatic(l.lookupClass(), "put", MethodType.methodType(int.class, Address.class, int.class)); var r = new Random(5);
		var some = new int[] { 0x41, 0x7F, 0x80, 0xBF, 0xC0, 0xC1, 0xC2, 0xDF, 0xE0, 0xA0, 0x9F, 0xED, 0xEF, 0xF0, 0x90, 0x8F, 0xF4, 0xF5, 0xFF };
		try (var arena = Arena.ofConfined()) {
			var room = arena.allocate(16);
			for (int k = 0; k < 200_000; k++) {
				var b = new byte[1 + r.nextInt(8)]; for (int i = 0; i < b.length; i++) b[i] = (byte) (r.nextInt(4) == 0 ? r.nextInt(255) + 1 : some[r.nextInt(some.length)]); room.fill((byte) 0); MemorySegment.copy(b, 0, room, ValueLayout.JAVA_BYTE, 0, b.length);
				var s = new StringBuilder(); for (int i = 0; i < b.length; ) { var c = (long) at.invokeExact(Address.fromLong(room.address() + i), b.length - i); s.appendCodePoint((int) c); i += (int) (c >> 32); } assertEquals(new String(b, StandardCharsets.UTF_8), s.toString(), () -> HexFormat.of().formatHex(b));
			}
			for (int c = 1; c < 0x110000; c++) if (c < 0xD800 || c > 0xDFFF) { var n = (int) put.invokeExact(Address.fromLong(room.address()), c); assertArrayEquals(Character.toString(c).getBytes(StandardCharsets.UTF_8), room.asSlice(0, n).toArray(ValueLayout.JAVA_BYTE)); }
		}
	}

	/** What C changes in the environment is seen on macOS, where C is asked each time, and not on Linux. */
	@Test @EnabledOnOs({ OS.LINUX, OS.MAC }) void withC() throws Exception {
		var exe = program("Talks", Path.of("src/test/imports/linux/Talks.java")); var told = "from Java, one\n" + (Target.host().mac() ? "new" : "null") + "\nfrom C, %d\nnew\nC calls Java at the end\n";
		assertEquals(new Said(0, told.formatted(1)), run(Map.of(), List.of(exe.toString(), "one"))); assertEquals(3, run(Map.of(), List.of(exe.toString(), "one", "two", "three")).code());
		assertEquals(told.formatted(2), run(Map.of(), List.of(exe.toString(), "one", "two")).out());
	}
	/** The same on both sides, and right: the sizes are those of the file, and a new file has the rights that were asked for, 0640. */
	@Test @EnabledOnOs(OS.MAC) void forms() throws Exception {
		var exe = program("Forms", Path.of("src/test/imports/macos/Forms.java")); var folder = Files.createDirectories(exe.resolveSibling("folder")); Files.write(folder.resolve("file"), new byte[12345]); var args = List.of(folder.toString(), "file"); var told = new Said(0, "0:12345 0:12345 0:12345 0:12345\n0 true\n1\n0:416\n");
		var mine = new ArrayList<>(List.of(exe.toString())); mine.addAll(args); assertEquals(told, run(Map.of(), mine)); Files.delete(folder.resolve("new"));
		var theirs = new ArrayList<>(List.of(ProcessHandle.current().info().command().orElseThrow(), "-Djava.system.class.loader=j2n.Loader", "-Xlog:cds=off", "--enable-native-access=ALL-UNNAMED", "-cp", exe.resolveSibling("classes") + File.pathSeparator + Twice.NAMES, "Forms")); theirs.addAll(args); assertEquals(told, run(Map.of(), theirs));
	}

	/** What a C compiler would make of "extern char **environ; extern FILE *stdout;" and two functions that use them, each in the way that needs the most of the linker. */
	static Path data(Target t, Path folder) throws IOException {
		var ir = "target triple = \"" + t.triple + "\"\n@environ = external dso_local global ptr\n@stdout = external dso_local global ptr\ndeclare i32 @fputs(ptr, ptr)\ndefine ptr @variables() {\n  %r = load ptr, ptr @environ\n  ret ptr %r\n}\ndefine i32 @say(ptr %s) {\n  %f = load ptr, ptr @stdout\n  %r = call i32 @fputs(ptr %s, ptr %f)\n  ret i32 %r\n}\n";
		var f = Files.createDirectories(folder).resolve("data.o"); Files.write(f, Llvm.compile(Toolchain.get(System.err).llvm(), ir, t, t.cpu, "default<O2>", false)); return f;
	}
	@Test @EnabledOnOs(OS.LINUX) void ages() throws Exception {
		var exe = program("Ages", Path.of("src/test/imports/linux/Ages.java"), data(Target.host(), Path.of("target", "ages"))); var file = exe.resolveSibling("file"); Files.write(file, new byte[12345]);
		assertEquals(new Said(0, "0:12345 0:12345 0:12345 0:12345\n0 0:0 0\n27.0\n0 42 0\n1\nC's own output\n"), run(Map.of("J2N", "x"), List.of(exe.toString(), file.toString())));
	}

	/** The JVM inside a native program: what it runs sees the same as when java starts it. */
	@Test @EnabledOnOs({ OS.LINUX, OS.MAC }) void launcher() throws Exception {
		var app = program("Started", Path.of("src/test/started/Started.java")).resolveSibling("classes"); var classes = Twice.javac(Path.of("target", "launch").toAbsolutePath(), Map.of("Launch.java", Files.readString(Path.of("src/test/imports/linux/Launch.java"))));
		var exe = classes.resolveSibling("launch"); var b = new Build(); b.entry = "launch"; b.level = "z"; b.run(List.of(classes), exe); var java = Path.of(System.getProperty("java.home")); var jvm = java.resolve("lib/server").resolve(j2n.Names.library("jvm", j2n.Names.system())).toString();
		for (var args : List.of(List.<String>of(), List.of("a b", "c"), List.of("exit", "5"), List.of("fail"))) {
			var theirs = new ArrayList<>(List.of(java.resolve("bin/java").toString(), "-cp", app.toString(), "Started")); theirs.addAll(args); var mine = new ArrayList<>(List.of(exe.toString(), jvm, app.toString(), "Started")); mine.addAll(args);
			assertEquals(run(Map.of("J2N_PLAIN", "x"), theirs), run(Map.of("J2N_PLAIN", "x"), mine));
		}
		assertEquals(100, run(Map.of(), List.of(exe.toString(), "/none", "a", "b")).code()); assertEquals(102, run(Map.of(), List.of(exe.toString(), jvm, "a", "No.Such")).code());
	}

	/** C's library on Windows, under each of its names: what it holds back is not lost, and what it sends elsewhere takes Java's output along. */
	@Test @EnabledOnOs(OS.WINDOWS) void withCOnWindows() throws Exception {
		var source = Files.readString(Path.of("src/test/imports/windows/Talks.java")); var folder = Files.createDirectories(Path.of("target", "talks").toAbsolutePath());
		for (var library : List.of("ucrtbase", "msvcrt", "api-ms-win-crt")) {
			var s = library.startsWith("api") ? source.replaceAll("(name = \"(_?\\w+)\", module = )\"ucrtbase\"", "$1\"api-ms-win-crt-$2-l1-1-0\"").replace("crt-puts-", "crt-stdio-").replace("crt-malloc-", "crt-heap-").replace("crt-_open-", "crt-stdio-").replace("crt-_dup2-", "crt-stdio-").replace("crt-_setmode-", "crt-stdio-").replace("crt-_close-", "crt-stdio-") : source.replace("ucrtbase", library);
			var f = folder.resolve("Talks.java"); Files.writeString(f, s); var exe = program("Talks", f); assertEquals(new Said(0, "from C\n"), run(Map.of(), List.of(exe.toString())), library); assertEquals(new Said(3, "from C\n"), run(Map.of(), List.of(exe.toString(), "exit")), library); assertEquals(new Said(0, "-1 -1 and it goes on\nfrom C\n"), run(Map.of(), List.of(exe.toString(), "wrong")), library);
			var file = folder.resolve(library + ".txt"); Files.deleteIfExists(file); assertEquals(new Said(0, "from Java, before\n"), run(Map.of(), List.of(exe.toString(), file.toString())), library); assertEquals("from Java, after\nfrom C\n", Files.readString(file).replace("\r\n", "\n"), library);
		}
	}
	/** A program that does not use C's library hears nothing of it. */
	@Test void withoutC() throws Exception {
		var classes = Twice.javac(Path.of("target", "without-c").toAbsolutePath(), Map.of("P.java", "class P { public static void main(String[] a) { System.out.println(a.length); } }"));
		for (var t : List.of(Target.WINDOWS_X64, Target.WINDOWS_ARM64)) { var b = new Build(); b.target = t; b.main = "P"; var out = classes.resolveSibling(t.title() + ".exe"); b.run(List.of(classes), out); assertEquals(Set.of("kernel32.dll"), Support.libraries(Files.readAllBytes(out))); }
	}

	/** An object file with a constructor in it, as C++ makes them: the result of half is right only when that ran first. On Linux compilers put it into .init_array today, and into .ctors long ago. */
	private static Path early(Target t, boolean old, Path folder) throws IOException {
		var made = old || !t.linux() ? "@llvm.global_ctors = appending global [1 x { i32, ptr, ptr }] [{ i32, ptr, ptr } { i32 65535, ptr @early, ptr null }]\n" : "@begin = global ptr @early, section \".init_array\"\n";
		var ir = "target triple = \"" + t.triple + "\"\n" + made + "@n = internal global i32 0\ndefine internal void @early() {\n  store volatile i32 2, ptr @n\n  ret void\n}\ndefine i32 @half(i32 %a) {\n  %n = load volatile i32, ptr @n\n  %r = sdiv i32 %a, %n\n  ret i32 %r\n}\n";
		var f = Files.createDirectories(folder).resolve(old ? "old.o" : "new.o"); Files.write(f, Llvm.compile(Toolchain.get(System.err).llvm(), ir, t, t.cpu, "default<O2>", false)); return f;
	}
	private static int go(Path library) throws Throwable { try (var arena = Arena.ofConfined()) { return (int) Linker.nativeLinker().downcallHandle(SymbolLookup.libraryLookup(library, arena).findOrThrow("go"), FunctionDescriptor.of(ValueLayout.JAVA_INT)).invokeExact(); } }
	/** Code that C's own start would run is refused where nobody runs it: in programs for Linux, in anything for Windows, and everywhere on Linux when it is of the old kind. */
	@Test void early() throws Throwable {
		var user = Twice.javac(Path.of("target", "early").toAbsolutePath(), Map.of("P.java", "import j2n.*; class P { @Import(name = \"half\") static native int half(int a); @Export(name = \"go\") static int go() { return half(84); } }"));
		for (var t : List.of(Target.WINDOWS_X64, Target.WINDOWS_ARM64, Target.LINUX_X64, Target.LINUX_ARM64, Target.MACOS_X64, Target.MACOS_ARM64)) for (var old : new boolean[] { false, true }) for (var entry : new String[] { "go", null }) {
			var what = t.title() + (old ? "-old" : "-new") + (entry == null ? "-library" : "-program"); var folder = user.resolveSibling(t.title()); var b = new Build(); b.target = t; b.entry = entry; b.libraries = List.of(early(t, old, folder)); var out = folder.resolve(what);
			if (t.windows() || t.linux() && (old || entry != null)) { assertTrue(assertThrows(IllegalArgumentException.class, () -> b.run(List.of(user), out), what).getMessage().contains("before main"), what); continue; }
			b.run(List.of(user), out); if (t == Target.host()) assertEquals(42, entry == null ? go(out) : run(Map.of(), List.of(out.toString())).code(), what);
		}
	}
	/** A library leaves C's library as the program that loads it wants it, and a program refuses a function for C's end, which it does not have. */
	@Test void leftToC() throws Exception {
		var classes = Twice.javac(Path.of("target", "left-to-c").toAbsolutePath(), Map.of("L.java", "import j2n.*; class L { @Import(name = \"rand\", module = \"ucrtbase\") static native int any(); @Import(name = \"_crt_atexit\", module = \"ucrtbase\") static native int last(Address f); @Export(name = \"go\") static int go() { return any(); } @Export(name = \"ends\") static int ends() { return last(Address.fromLong(0)); } }"));
		var b = new Build(); b.target = Target.WINDOWS_X64; var dll = classes.resolveSibling("l.dll"); b.run(List.of(classes), dll); var file = Files.readAllBytes(dll); assertTrue(Support.libraries(file).contains("ucrtbase.dll")); assertFalse(new String(file, StandardCharsets.ISO_8859_1).contains("_set_"));
		b.entry = "ends"; assertTrue(assertThrows(Refused.class, () -> b.run(List.of(classes), classes.resolveSibling("l.exe"))).getMessage().contains("_crt_atexit in a program for Windows"));
	}
	/** A library that is part of Windows, by its name only, for methods whose @Import names none: on this processor and on the other one. */
	@Test void byName() throws Exception {
		var classes = Twice.javac(Path.of("target", "by-name").toAbsolutePath(), Map.of("Talks.java", Files.readString(Path.of("src/test/imports/windows/Talks.java")).replace(", module = \"ucrtbase\"", "")));
		for (var t : List.of(Target.WINDOWS_X64, Target.WINDOWS_ARM64)) {
			var b = new Build(); b.target = t; b.main = "Talks"; b.libraries = List.of(Path.of("ucrtbase")); var out = classes.resolveSibling(t.title() + ".exe"); if (!Target.host().windows()) { assertTrue(assertThrows(IOException.class, () -> b.run(List.of(classes), out)).getMessage().contains("module = \"ucrtbase\"")); continue; }
			b.run(List.of(classes), out); assertEquals(Set.of("kernel32.dll", "ucrtbase.dll"), Support.libraries(Files.readAllBytes(out))); if (t == Target.host()) assertEquals(new Said(0, "from C\n"), run(Map.of(), List.of(out.toString())));
		}
	}
	/** An object file, as a C compiler links it: here it goes into a program and into a library, each of which has a start of its own. */
	@Test void asAPart() throws Throwable {
		var classes = Twice.javac(Path.of("target", "part").toAbsolutePath(), Map.of("K.java", "import j2n.*; class K { @Export(name = \"half\") static int half(int a, int b) { return a / b; } @Export(name = \"length\") static int length(int n) { return (\"a\" + n).length(); } @Export(name = \"cleared\") static void cleared(Address p, int n) { Address.fillZero(p, n); } }")); var o = classes.resolveSibling("k.o"); var b = new Build(); b.heap = true; b.run(List.of(classes), o);
		var user = Twice.javac(Path.of("target", "user").toAbsolutePath(), Map.of("P.java", "import j2n.*; class P { @Import(name = \"half\") static native int half(int a, int b); @Import(name = \"length\") static native int length(int n); @Export(name = \"go\") static int go() { return half(84, 2) + length(1234); } @Export(name = \"fails\") static int fails() { return half(1, 0); } }"));
		for (var entry : List.of("go", "fails")) { var p = new Build(); p.entry = entry; p.libraries = List.of(o); var exe = user.resolveSibling(entry + ".exe"); p.run(List.of(user), exe); assertEquals(entry.equals("go") ? 47 : 1, run(Map.of(), List.of(exe.toString())).code()); }
		var library = user.resolveSibling("p.dll"); var l = new Build(); l.libraries = List.of(o); l.run(List.of(user), library); assertEquals(47, go(library));
		b.entry = "half"; assertTrue(assertThrows(IllegalArgumentException.class, () -> b.run(List.of(classes), o)).getMessage().contains("has no start of its own"));
	}
	/** A program for Linux, made on any system: alone when it needs nobody, with C's library when it asks for it, and no wrong name goes through. */
	@Test void linked() throws Exception {
		for (var t : List.of(Target.LINUX_X64, Target.LINUX_ARM64)) {
			assertEquals(List.of(), needed(elf(t, "@Export(name = \"go\") static int go() { return 3; }", "go"))); assertEquals(List.of(), needed(elf(t, "@Export(name = \"go\") static int go() { return 3; }", null)));
			assertEquals(List.of("libc.so.6"), needed(elf(t, "@Import(name = \"getpid\") static native int pid(); @Export(name = \"go\") static int go() { return pid(); }", "go")));
			assertEquals(List.of("libc.so.6", "libm.so.6", "libsome.so", "other.so.3"), needed(elf(t, "@Import(name = \"getpid\") static native int pid(); @Import(name = \"cbrt\") static native double cbrt(double v); @Import(name = \"f\", module = \"some\") static native int f(); @Import(name = \"g\", module = \"other.so.3\") static native int g(); @Export(name = \"go\") static int go() { return pid() + (int) cbrt(8) + f() + g(); }", null)));
			for (var entry : new String[] { "go", null }) assertTrue(assertThrows(IOException.class, () -> elf(t, "@Import(name = \"getpidd\") static native int pid(); @Export(name = \"go\") static int go() { return pid(); }", entry)).getMessage().contains("undefined symbol: getpidd"));
		}
		assertTrue(assertThrows(IllegalArgumentException.class, () -> elf(Target.LINUX_X64, "@Export(name = \"go\") static int go(int n) { return n; }", "go")).getMessage().contains("it must take nothing"));
	}
	/** A file for macOS, made on any system: it says in which place each library is, and no wrong name goes through. */
	@Test void forMacOS() throws Exception {
		var c = "/usr/lib/libSystem.B.dylib"; var all = "@Import(name = \"getpid\") static native int pid(); @Import(name = \"cbrt\", module = \"m\") static native double cbrt(double v); @Import(name = \"f\", module = \"some\") static native int f(); @Import(name = \"g\", module = \"/opt/one/libother.3.dylib\") static native int g(); @Import(name = \"MTLCreateSystemDefaultDevice\", module = \"Metal.framework\") static native Address gpu(); @Export(name = \"go\") static int go() { return pid() + (int) cbrt(8) + f() + g() + gpu().toInt(); }";
		for (var t : List.of(Target.MACOS_X64, Target.MACOS_ARM64)) {
			for (var entry : new String[] { "go", null }) {
				assertEquals(List.of(c), places(elf(t, "@Export(name = \"go\") static int go() { return 3; }", entry))); assertEquals(List.of("in @loader_path", "in /usr/local/lib", "in /usr/lib", "/System/Library/Frameworks/Metal.framework/Metal", "/opt/one/libother.3.dylib", c, "@rpath/libsome.dylib"), places(elf(t, all, entry)));
				assertTrue(assertThrows(IOException.class, () -> elf(t, "@Import(name = \"getpidd\") static native int pid(); @Export(name = \"go\") static int go() { return pid(); }", entry)).getMessage().contains("undefined symbol: _getpidd"));
				var one = elf(t, all, entry).array(); assertFalse(new String(one, StandardCharsets.ISO_8859_1).contains(".j2llvm"), "the folder of the build is in the file"); assertArrayEquals(one, elf(t, all, entry).array());
			}
			var file = elf(t, "@Import(name = \"stat\") static native int stat(Address file, Address answer); @Export(name = \"go\") static int go(int n, Address all) { return stat(all, all); }", "go"); assertEquals(!t.arm(), new String(file.array(), StandardCharsets.ISO_8859_1).contains("_stat$INODE64"));
		}
	}
	/** The libraries a file for macOS asks for, and the folders where it looks for those that are named without one. */
	private static List<String> places(ByteBuffer b) {
		assertEquals(0xFEEDFACF, b.getInt(0)); var r = new ArrayList<String>(); int at = 32;
		for (int i = 0; i < b.getInt(16); i++) { var kind = b.getInt(at); if (kind == 0xC || kind == 0x8000001C) { var s = new StringBuilder(); for (int p = at + b.getInt(at + 8); b.get(p) != 0; p++) s.append((char) b.get(p)); r.add((kind == 0xC ? "" : "in ") + s); } at += b.getInt(at + 4); } return r;
	}
	/** What a program needs decides how old a Linux it runs on: nothing newer than glibc 2.17, unless it calls something that came later. */
	@Test void oldest() throws Exception {
		for (var t : List.of(Target.LINUX_X64, Target.LINUX_ARM64)) {
			var classes = Twice.javac(Path.of("target", "oldest-" + t.title()).toAbsolutePath(), Map.of("Ages.java", Files.readString(Path.of("src/test/imports/linux/Ages.java")))); var b = new Build(); b.target = t; b.main = "Ages"; b.libraries = List.of(data(t, classes.resolveSibling(t.title()))); var out = classes.resolveSibling(t.title() + ".program"); b.run(List.of(classes), out); var elf = ByteBuffer.wrap(Files.readAllBytes(out)).order(ByteOrder.LITTLE_ENDIAN);
			assertEquals(List.of("libc.so.6", "libdl.so.2", "libpthread.so.0"), needed(elf)); var all = versions(elf); assertTrue(all.size() > 1 || t.arm()); for (var v : all) assertTrue(ModuleDescriptor.Version.parse(v.replace("GLIBC_", "")).compareTo(ModuleDescriptor.Version.parse("2.17")) <= 0, v);
			assertTrue(versions(elf(t, "@Import(name = \"memfd_create\") static native int memory(Address name, int how); @Export(name = \"go\") static int go() { return memory(Address.fromLong(0), 0); }", "go")).contains("GLIBC_2.27"));
			assertTrue(assertThrows(IOException.class, () -> elf(t, "@Import(name = \"dlopenn\", module = \"dl\") static native int f(); @Export(name = \"go\") static int go() { return f(); }", "go")).getMessage().contains("undefined symbol: dlopenn"));
		}
	}
	private static Set<String> versions(ByteBuffer elf) { var r = new TreeSet<String>(); var m = Pattern.compile("GLIBC_[0-9.]+").matcher(new String(elf.array(), StandardCharsets.ISO_8859_1)); while (m.find()) r.add(m.group()); return r; }
	private static ByteBuffer elf(Target t, String members, String entry) throws Exception {
		var classes = Twice.javac(Path.of("target", "linked").toAbsolutePath(), Map.of("P.java", "import j2n.*; class P { " + members + " }")); var b = new Build(); b.target = t; b.entry = entry; var out = classes.resolveSibling("p"); b.run(List.of(classes), out); return ByteBuffer.wrap(Files.readAllBytes(out)).order(ByteOrder.LITTLE_ENDIAN);
	}
	/** The libraries an ELF file asks for. */
	private static List<String> needed(ByteBuffer b) {
		int at = (int) b.getLong(32), n = b.getShort(56); var r = new TreeSet<String>(); long dynamic = -1, size = 0, names = 0; var loads = new ArrayList<long[]>();
		for (int i = 0; i < n; i++) { var p = at + i * 56; if (b.getInt(p) == 2) { dynamic = b.getLong(p + 8); size = b.getLong(p + 32); } if (b.getInt(p) == 1) loads.add(new long[] { b.getLong(p + 8), b.getLong(p + 16), b.getLong(p + 32) }); } if (dynamic < 0) return List.of();
		for (long p = dynamic; p < dynamic + size; p += 16) if (b.getLong((int) p) == 5) { var v = b.getLong((int) p + 8); for (var l : loads) if (v >= l[1] && v < l[1] + l[2]) names = v - l[1] + l[0]; }
		for (long p = dynamic; p < dynamic + size; p += 16) if (b.getLong((int) p) == 1) { var s = new StringBuilder(); for (int i = (int) (names + b.getLong((int) p + 8)); b.get(i) != 0; i++) s.append((char) b.get(i)); r.add(s.toString()); } return List.copyOf(r);
	}
}
