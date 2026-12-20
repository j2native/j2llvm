package j2llvm;

import module java.base;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

/** The same sources with TeaVM's names for Address, @Export and @Import, as code that also builds with TeaVM has them. */
class TeavmNamesTest {
	static Map<String, String> theirs(String program) throws IOException {
		var r = new HashMap<String, String>(); for (var f : List.of("Address", "Export", "Import")) r.put(f + ".java", Files.readString(Path.of("../j2n/src/main/java/j2n", f + ".java")).replace("package j2n;", "package org.teavm.interop;").replace("{@link Loader}", "a loader"));
		r.put("Function.java", "package org.teavm.interop; public abstract class Function { public static native <T extends Function> T get(Class<T> type, Class<?> owner, String method); }");
		r.put("Memory.java", program.replace("import j2n.*;", "import org.teavm.interop.*;")); return r;
	}
	@Test void same() throws Throwable {
		var program = Files.readString(Path.of("src/test/programs/Memory.java")); var r = new Random(5);
		var more = "@Export(name = \"null_is_zero\") static boolean zero(Address p, int n) { Address q = null; if (n > 5) q = p; return q == null; }\n\t@Export(name = \"zero_is_null\") static boolean none(Address p, int n) { return (n > 5 ? p : Address.fromInt(0)) == null; }\n}";
		try (var t = new Twice("TeavmNames", theirs(program.substring(0, program.lastIndexOf('}')) + more), null)) {
			assertTrue(t.java.size() > 10); for (var f : t.java.entrySet()) if (!f.getKey().equals("zero_is_null")) for (int k = 0; k < 50; k++) assertNull(t.differs(f.getKey(), Arrays.stream(f.getValue().getParameterTypes()).map(p -> p.isPrimitive() ? Numbers.value(p, r) : ProgramsTest.bytes(r)).toArray()));
			assertTrue((boolean) t.natives.get("zero_is_null").invoke(1L, 1));          // TeaVM's meaning, where the JVM would say no
		}
	}
}
