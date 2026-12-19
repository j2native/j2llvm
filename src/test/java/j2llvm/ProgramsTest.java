package j2llvm;

import module java.base;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;

/** One program for each feature, in src/test/programs: every exported method gives the same result on the JVM and natively. */
class ProgramsTest {
	static Stream<String> programs() throws IOException { return Files.list(Path.of("src/test/programs")).map(p -> p.getFileName().toString().replace(".java", "")).sorted(); }

	@ParameterizedTest @MethodSource("programs") void same(String name) throws Throwable { run("programs", name, false, name.equals("Fused") ? new String[] { "x86-64-v3" } : new String[] { null, "x86-64-v3", "smallest" }); }
	/** The same programs, with their objects on the heap. */
	@ParameterizedTest @MethodSource("programs") void sameOnTheHeap(String name) throws Throwable { run("programs", name, true, name.equals("Fused") ? "x86-64-v3" : null); }

	/** Programs that need a heap, in src/test/heap. */
	static Stream<String> heapPrograms() throws IOException { return Files.list(Path.of("src/test/heap")).map(p -> p.getFileName().toString().replace(".java", "")).sorted(); }
	@ParameterizedTest @MethodSource("heapPrograms") void heap(String name) throws Throwable { run("heap", name, true, null, "smallest"); }

	static void run(String folder, String name, boolean heap, String... cpus) throws Throwable {
		var bad = new ArrayList<String>(); var r = new Random(name.hashCode());
		for (var cpu : cpus == null ? new String[] { null } : cpus) try (var t = new Twice(name, Map.of(name + ".java", Files.readString(Path.of("src/test", folder, name + ".java"))), cpu, heap)) {
			for (var f : t.java.entrySet()) for (var pair : pairs(f.getValue().getParameterTypes())) { var d = t.differs(f.getKey(), pair); if (d != null) { bad.add(d); break; } }
			for (var f : t.java.entrySet()) for (int k = 0; k < 400; k++) { var d = t.differs(f.getKey(), Arrays.stream(f.getValue().getParameterTypes()).map(p -> p.isPrimitive() ? Numbers.value(p, r) : bytes(r)).toArray()); if (d != null) { bad.add(d); break; } }
		}
		assertTrue(bad.isEmpty(), () -> String.join("\n", bad));
	}
	/** For one or two numbers: every extreme one, with every other. */
	private static List<Object[]> pairs(Class<?>[] p) {
		if (p.length == 0 || p.length > 2 || !Arrays.stream(p).allMatch(Class::isPrimitive)) return List.of(); if (p.length == 1) return Arrays.stream(extremes(p[0])).map(a -> new Object[] { a }).toList();
		return Arrays.stream(extremes(p[0])).flatMap(a -> Arrays.stream(extremes(p[1])).map(b -> new Object[] { a, b })).toList();
	}
	private static Object[] extremes(Class<?> t) {
		var ints = Arrays.stream(Numbers.INTS).boxed();
		return switch (t.descriptorString()) { case "J" -> Arrays.stream(Numbers.LONGS).boxed().toArray(); case "F" -> IntStream.range(0, Numbers.FLOATS.length).mapToObj(i -> (Object) Numbers.FLOATS[i]).toArray(); case "D" -> Arrays.stream(Numbers.DOUBLES).boxed().toArray(); case "B" -> ints.map(i -> (byte) (int) i).distinct().toArray(); case "S" -> ints.map(i -> (short) (int) i).distinct().toArray(); case "C" -> ints.map(i -> (char) (int) i).distinct().toArray(); case "Z" -> new Object[] { true, false }; default -> ints.toArray(); };
	}
	/** For an Address parameter: the same bytes for both runs, compared afterwards as well. */
	static byte[] bytes(Random r) { var b = new byte[16384]; r.nextBytes(b); return b; }
}
