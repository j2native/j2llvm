package j2llvm;

import module java.base;
import static java.lang.foreign.ValueLayout.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;
import j2n.*;

/** C functions that the program knows only by their address: here they are Java methods, given to it as C functions, so what arrives can be looked at. */
class PointersTest {
	static final List<Object> seen = new ArrayList<>();
	static long all(byte a, short b, char c, boolean d, int e, long f, float g, double h, long i) { seen.addAll(List.of(a, b, c, d, e, f, g, h, i)); return a * 3L + f; }
	static long more(long a, int b, long c, long d, long e, long f, long g, byte h, short i, char j, boolean k, byte l, int m, short n, long o, byte p) { seen.addAll(List.of(a, b, c, d, e, f, g, h, i, j, k, l, m, n, o, p)); return o; }
	static int dirty(int v) { return v; }          // stands for a C function with a small result, which leaves the upper bits as they are
	static double plus(double a, float b) { return a - b; }
	static void put(long p, int v) { j2n.Address.fromLong(p).putInt(v); }
	static long next(long p) { return p + 7; }

	@Test void called() throws Throwable {
		var sources = new HashMap<String, String>(); try (var all = Files.list(Path.of("src/test/pointers"))) { for (var f : all.toList()) sources.put(f.getFileName().toString(), Files.readString(f)); }
		var classes = Twice.javac(Path.of("target", "pointers").toAbsolutePath(), sources); var dll = classes.resolveSibling("through.dll"); new Build().run(List.of(classes), dll);
		var made = Twice.loader(classes).loadClass("Through");
		try (var arena = Arena.ofConfined()) {
			var in = SymbolLookup.libraryLookup(dll, arena);
			for (var side : List.<Side>of((name, d) -> Linker.nativeLinker().downcallHandle(in.findOrThrow(name), d), (name, _) -> onTheJvm(made, name))) both(side, arena);
		}
		var b = new Build(); b.entry = "missing"; var exe = classes.resolveSibling("missing.exe"); b.run(List.of(classes), exe); var p = new ProcessBuilder(exe.toString()).redirectErrorStream(true).start();
		var line = sources.get("Through.java").lines().takeWhile(l -> !l.contains("\"missing\"")).count() + 1; assertEquals("Through.java:" + line + ": java.lang.NullPointerException: ByteFn.call", new String(p.getInputStream().readAllBytes()).strip()); assertNotEquals(0, p.waitFor());
		assertThrows(NullPointerException.class, () -> onTheJvm(made, "missing").invoke());
	}
	interface Side { MethodHandle call(String name, FunctionDescriptor d) throws Exception; }
	private static MethodHandle onTheJvm(Class<?> c, String name) throws ReflectiveOperationException {
		var m = Arrays.stream(c.getDeclaredMethods()).filter(x -> x.isAnnotationPresent(Export.class) && x.getAnnotation(Export.class).name().equals(name)).findFirst().orElseThrow(); m.setAccessible(true);
		var l = MethodHandles.lookup(); var h = l.unreflect(m); var address = MethodHandles.lookup().findStatic(Address.class, "fromLong", MethodType.methodType(Address.class, long.class));
		for (int i = 0; i < m.getParameterCount(); i++) if (m.getParameterTypes()[i] == Address.class) h = MethodHandles.filterArguments(h, i, address);
		return m.getReturnType() == Address.class ? MethodHandles.filterReturnValue(h, l.findVirtual(Address.class, "toLong", MethodType.methodType(long.class))) : h;
	}
	private static void both(Side side, Arena arena) throws Throwable {
		var types = new MemoryLayout[] { JAVA_BYTE, JAVA_SHORT, JAVA_CHAR, JAVA_BOOLEAN, JAVA_INT, JAVA_LONG, JAVA_FLOAT, JAVA_DOUBLE, JAVA_LONG };
		var all = stub("all", FunctionDescriptor.of(JAVA_LONG, types), arena); var call = side.call("all", FunctionDescriptor.of(JAVA_LONG, types).insertArgumentLayouts(0, JAVA_LONG));
		for (var sent : List.of(List.<Object>of((byte) -5, (short) -300, (char) 65000, true, -70000, -5_000_000_000L, 1.5f, -2.25, 77L), List.<Object>of((byte) 127, (short) 32767, 'a', false, 1, 2L, -0.0f, 1e300, -1L))) {
			seen.clear(); var args = new ArrayList<Object>(sent); args.addFirst(all); assertEquals((byte) sent.getFirst() * 3L + (long) sent.get(5), call.invokeWithArguments(args)); assertEquals(sent, seen);
		}
		var many = new MemoryLayout[] { JAVA_LONG, JAVA_INT, JAVA_LONG, JAVA_LONG, JAVA_LONG, JAVA_LONG, JAVA_LONG, JAVA_BYTE, JAVA_SHORT, JAVA_CHAR, JAVA_BOOLEAN, JAVA_BYTE, JAVA_INT, JAVA_SHORT, JAVA_LONG, JAVA_BYTE };
		var more = stub("more", FunctionDescriptor.of(JAVA_LONG, many), arena); var callMore = side.call("more", FunctionDescriptor.of(JAVA_LONG, many).insertArgumentLayouts(0, JAVA_LONG));
		for (var sent : List.of(List.<Object>of(1L, -2, 3L, 4L, 5L, 6L, 7L, (byte) -8, (short) -900, (char) 65001, true, (byte) -12, -130000, (short) -14, -15_000_000_000L, (byte) -16), List.<Object>of(-1L, 2, -3L, -4L, -5L, -6L, -7L, (byte) 127, (short) 32767, 'j', false, (byte) 12, Integer.MAX_VALUE, (short) 14, 15L, (byte) 16))) {
			seen.clear(); var args = new ArrayList<Object>(sent); args.addFirst(more); assertEquals((long) sent.get(14) + (byte) sent.get(15), callMore.invokeWithArguments(args)); assertEquals(sent, seen);
		}
		var dirty = stub("dirty", FunctionDescriptor.of(JAVA_INT, JAVA_INT), arena); var small = FunctionDescriptor.of(JAVA_INT, JAVA_LONG, JAVA_INT);
		for (var v : new int[] { 0, 1, 127, 128, 255, 256, 0x1FF80, -1, 0x12348001, 65535 }) {
			assertEquals((int) (byte) v, side.call("a_byte", small).invoke(dirty, v)); assertEquals((int) (short) v, side.call("a_short", small).invoke(dirty, v));
			assertEquals((int) (char) v, side.call("a_char", small).invoke(dirty, v)); assertEquals((byte) v != 0 ? 1 : 0, side.call("a_boolean", small).invoke(dirty, v));
			assertEquals((v > 0 ? (byte) v : (short) v) * 3, side.call("in_a_record", FunctionDescriptor.of(JAVA_INT, JAVA_LONG, JAVA_LONG, JAVA_INT)).invoke(dirty, dirty, v));
		}
		assertEquals(1e18 - 0.5f, side.call("a_double", FunctionDescriptor.of(JAVA_DOUBLE, JAVA_LONG, JAVA_DOUBLE, JAVA_FLOAT)).invoke(stub("plus", FunctionDescriptor.of(JAVA_DOUBLE, JAVA_DOUBLE, JAVA_FLOAT), arena), 1e18, 0.5f));
		var room = arena.allocate(JAVA_INT); side.call("nothing", FunctionDescriptor.ofVoid(JAVA_LONG, JAVA_LONG, JAVA_INT)).invoke(stub("put", FunctionDescriptor.ofVoid(JAVA_LONG, JAVA_INT), arena), room.address(), 4711); assertEquals(4711, room.get(JAVA_INT, 0));
		assertEquals(108L, side.call("an_address", FunctionDescriptor.of(JAVA_LONG, JAVA_LONG, JAVA_LONG)).invoke(stub("next", FunctionDescriptor.of(JAVA_LONG, JAVA_LONG), arena), 100L));
		var r = 0; for (int i = 0; i < 300; i++) r = r * 31 + (byte) i; assertEquals(r, side.call("chosen", FunctionDescriptor.of(JAVA_INT, JAVA_LONG, JAVA_LONG, JAVA_INT)).invoke(dirty, dirty, 300));
	}
	private static long stub(String name, FunctionDescriptor d, Arena a) throws ReflectiveOperationException {
		return Linker.nativeLinker().upcallStub(MethodHandles.lookup().findStatic(PointersTest.class, name, d.toMethodType()), d, a).address();
	}
}
