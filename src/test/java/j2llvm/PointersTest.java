package j2llvm;

import module java.base;
import static java.lang.foreign.ValueLayout.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

/** C functions that the program knows only by their address: here they are Java methods, given to it as C functions, so what arrives can be looked at. */
class PointersTest {
	static final List<Object> seen = new ArrayList<>();
	static long all(byte a, short b, char c, boolean d, int e, long f, float g, double h, long i) { seen.addAll(List.of(a, b, c, d, e, f, g, h, i)); return a * 3L + f; }
	static int dirty(int v) { return v; }          // stands for a C function with a small result, which leaves the upper bits as they are
	static double plus(double a, float b) { return a - b; }
	static void put(long p, int v) { org.teavm.interop.Address.fromLong(p).putInt(v); }
	static long next(long p) { return p + 7; }

	@Test void called() throws Throwable {
		var sources = new HashMap<String, String>(); try (var all = Files.list(Path.of("src/test/pointers"))) { for (var f : all.toList()) sources.put(f.getFileName().toString(), Files.readString(f)); }
		var classes = Twice.javac(Path.of("target", "pointers").toAbsolutePath(), sources); var dll = classes.resolveSibling("through.dll"); new Build().run(List.of(classes), dll);
		try (var arena = Arena.ofConfined()) {
			var in = SymbolLookup.libraryLookup(dll, arena); var linker = Linker.nativeLinker();
			var types = new MemoryLayout[] { JAVA_BYTE, JAVA_SHORT, JAVA_CHAR, JAVA_BOOLEAN, JAVA_INT, JAVA_LONG, JAVA_FLOAT, JAVA_DOUBLE, JAVA_LONG };
			var all = stub("all", FunctionDescriptor.of(JAVA_LONG, types), arena); var call = linker.downcallHandle(in.findOrThrow("all"), FunctionDescriptor.of(JAVA_LONG, types).insertArgumentLayouts(0, JAVA_LONG));
			for (var sent : List.of(List.<Object>of((byte) -5, (short) -300, (char) 65000, true, -70000, -5_000_000_000L, 1.5f, -2.25, 77L), List.<Object>of((byte) 127, (short) 32767, 'a', false, 1, 2L, -0.0f, 1e300, -1L))) {
				seen.clear(); var args = new ArrayList<Object>(sent); args.addFirst(all); assertEquals((byte) sent.getFirst() * 3L + (long) sent.get(5), call.invokeWithArguments(args)); assertEquals(sent, seen);
			}
			var dirty = stub("dirty", FunctionDescriptor.of(JAVA_INT, JAVA_INT), arena); var small = FunctionDescriptor.of(JAVA_INT, JAVA_LONG, JAVA_INT);
			for (var v : new int[] { 0, 1, 127, 128, 255, 256, 0x1FF80, -1, 0x12348001, 65535 }) {
				assertEquals((int) (byte) v, linker.downcallHandle(in.findOrThrow("a_byte"), small).invoke(dirty, v)); assertEquals((int) (short) v, linker.downcallHandle(in.findOrThrow("a_short"), small).invoke(dirty, v));
				assertEquals((int) (char) v, linker.downcallHandle(in.findOrThrow("a_char"), small).invoke(dirty, v)); assertEquals((byte) v != 0 ? 1 : 0, linker.downcallHandle(in.findOrThrow("a_boolean"), small).invoke(dirty, v));
				assertEquals((v > 0 ? (byte) v : (short) v) * 3, linker.downcallHandle(in.findOrThrow("in_a_record"), FunctionDescriptor.of(JAVA_INT, JAVA_LONG, JAVA_LONG, JAVA_INT)).invoke(dirty, dirty, v));
			}
			assertEquals(1e18 - 0.5f, linker.downcallHandle(in.findOrThrow("a_double"), FunctionDescriptor.of(JAVA_DOUBLE, JAVA_LONG, JAVA_DOUBLE, JAVA_FLOAT)).invoke(stub("plus", FunctionDescriptor.of(JAVA_DOUBLE, JAVA_DOUBLE, JAVA_FLOAT), arena), 1e18, 0.5f));
			var room = arena.allocate(JAVA_INT); linker.downcallHandle(in.findOrThrow("nothing"), FunctionDescriptor.ofVoid(JAVA_LONG, JAVA_LONG, JAVA_INT)).invoke(stub("put", FunctionDescriptor.ofVoid(JAVA_LONG, JAVA_INT), arena), room.address(), 4711); assertEquals(4711, room.get(JAVA_INT, 0));
			assertEquals(108L, linker.downcallHandle(in.findOrThrow("an_address"), FunctionDescriptor.of(JAVA_LONG, JAVA_LONG, JAVA_LONG)).invoke(stub("next", FunctionDescriptor.of(JAVA_LONG, JAVA_LONG), arena), 100L));
			var r = 0; for (int i = 0; i < 300; i++) r = r * 31 + (byte) i; assertEquals(r, linker.downcallHandle(in.findOrThrow("chosen"), FunctionDescriptor.of(JAVA_INT, JAVA_LONG, JAVA_LONG, JAVA_INT)).invoke(dirty, dirty, 300));
		}
		var b = new Build(); b.entry = "missing"; var exe = classes.resolveSibling("missing.exe"); b.run(List.of(classes), exe); var p = new ProcessBuilder(exe.toString()).redirectErrorStream(true).start();
		var line = sources.get("Through.java").lines().takeWhile(l -> !l.contains("\"missing\"")).count() + 1; assertEquals("Through.java:" + line + ": java.lang.NullPointerException: ByteFn.call", new String(p.getInputStream().readAllBytes()).strip()); assertNotEquals(0, p.waitFor());
	}
	private static long stub(String name, FunctionDescriptor d, Arena a) throws ReflectiveOperationException {
		return Linker.nativeLinker().upcallStub(MethodHandles.lookup().findStatic(PointersTest.class, name, d.toMethodType()), d, a).address();
	}
}
