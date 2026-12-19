package j2llvm;

import module java.base;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;

/** One program for each feature, in src/test/programs: every exported method gives the same result on the JVM and natively. */
class ProgramsTest {
	static Stream<String> programs() throws IOException { return Files.list(Path.of("src/test/programs")).map(p -> p.getFileName().toString().replace(".java", "")).sorted(); }

	@ParameterizedTest @MethodSource("programs") void same(String name) throws Throwable {
		var bad = new ArrayList<String>(); var r = new Random(name.hashCode());
		for (var cpu : name.equals("Fused") ? new String[] { "x86-64-v3" } : new String[] { null, "x86-64-v3" }) try (var t = new Twice(name, Map.of(name + ".java", Files.readString(Path.of("src/test/programs", name + ".java"))), cpu)) {
			for (var f : t.java.entrySet()) for (int k = 0; k < 400; k++) { var d = t.differs(f.getKey(), Arrays.stream(f.getValue().getParameterTypes()).map(p -> p.isPrimitive() ? Numbers.value(p, r) : bytes(r)).toArray()); if (d != null) { bad.add(d); break; } }
		}
		assertTrue(bad.isEmpty(), () -> String.join("\n", bad));
	}
	/** For an Address parameter: the same bytes for both runs, compared afterwards as well. */
	static byte[] bytes(Random r) { var b = new byte[16384]; r.nextBytes(b); return b; }
}
