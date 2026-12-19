package j2llvm;

import module java.base;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;
import j2n.*;

/** An exception that nobody catches ends a native program: as a program of its own, so that the end can be seen from outside. */
class StopsTest {
	/** Their messages name a variable or a module on the JVM. */
	static final Set<String> OTHER_WORDS = Set.of("java.lang.NullPointerException", "java.lang.ClassCastException");

	@ParameterizedTest @ValueSource(booleans = { false, true }) void stops(boolean heap) throws Exception {
		var classes = Twice.javac(Path.of("target", heap ? "stops-heap" : "stops").toAbsolutePath(), Map.of("Stops.java", Files.readString(Path.of("src/test/stops/Stops.java")))); var loader = Twice.loader(classes); var bad = new ArrayList<String>();
		for (var m : loader.loadClass("Stops").getDeclaredMethods()) {
			var e = m.getAnnotation(Export.class); if (e == null) continue; m.setAccessible(true); Throwable java = null; Object result = null; try { result = m.invoke(null); } catch (InvocationTargetException x) { java = x.getCause(); }
			var exe = classes.resolveSibling(e.name() + ".exe"); var b = new Build(); b.heap = heap; b.entry = e.name(); b.run(List.of(classes), exe); var p = new ProcessBuilder(exe.toString()).redirectErrorStream(true).start(); var said = new String(p.getInputStream().readAllBytes()).strip(); var code = p.waitFor();
			if (java == null) { if (code != (int) result || !said.isEmpty()) bad.add(e.name() + " gave " + code + " and said " + said); continue; }
			var at = Arrays.stream(java.getStackTrace()).filter(f -> f.getFileName() != null && f.getFileName().equals("Stops.java")).findFirst().orElseThrow().getLineNumber(); var type = java.getClass().getName(); if (e.name().equals("made_elsewhere") && !heap) at = 25;          // without a heap it is the line of the throw; the JVM names that of the new
			var known = heap ? !OTHER_WORDS.contains(type) : Set.of("thrown", "own_exception", "divide", "divide_long", "remainder", "through_finally").contains(e.name()); var wanted = "Stops.java:" + at + ": " + (known ? java.toString() : type);
			if (code == 0 || heap && code != 1 || !said.startsWith(e.name().equals("exact") ? "Math.java:" : e.name().equals("outside_a_text") ? "TString.java:" : wanted)) bad.add(e.name() + ": wanted [" + wanted + "], got [" + said + "], exit code " + code);
		}
		assertTrue(bad.isEmpty(), () -> String.join("\n", bad));
	}
}
