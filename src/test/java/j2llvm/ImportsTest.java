package j2llvm;

import module java.base;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

/** @Import on both sides, and a program started on the plain JVM with j2n's loader and no agent. */
class ImportsTest {
	static final Map<String, String> SOURCE; static { try { SOURCE = Map.of("Calls.java", Files.readString(Path.of("src/test/imports", j2n.Names.system(), "Calls.java"))); } catch (IOException e) { throw new UncheckedIOException(e); } }

	@Test void same() throws Throwable {
		var r = new Random(3);
		try (var t = new Twice("Calls", SOURCE, null)) {
			assertTrue(t.java.size() > 6); assertEquals((int) ProcessHandle.current().pid(), (int) t.natives.get("process").invoke());
			for (var f : t.java.entrySet()) for (int k = 0; k < 100; k++) assertNull(t.differs(f.getKey(), Arrays.stream(f.getValue().getParameterTypes()).map(p -> p.isPrimitive() ? Numbers.value(p, r) : ProgramsTest.bytes(r)).toArray()));
		}
	}
	@Test void started() throws Exception {
		var classes = Twice.javac(Path.of("target", "started").toAbsolutePath(), SOURCE);
		var p = new ProcessBuilder(ProcessHandle.current().info().command().orElseThrow(), "-Djava.system.class.loader=j2n.Loader", "-Xlog:cds=off", "--enable-native-access=ALL-UNNAMED", "-cp", classes + File.pathSeparator + Path.of("target", "classes").toAbsolutePath(), "Calls").redirectErrorStream(true).start();
		assertEquals("6 same process", new String(p.getInputStream().readAllBytes()).strip()); assertEquals(0, p.waitFor());
	}
}
