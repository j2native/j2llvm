package j2llvm;

import module java.base;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;
import j2n.*;

/** An exception stops a native program: as a program of its own, so that the end can be seen from outside. */
class StopsTest {
	@Test void stops() throws Exception {
		var classes = Twice.javac(Path.of("target", "stops").toAbsolutePath(), Map.of("Stops.java", Files.readString(Path.of("src/test/stops/Stops.java")))); var loader = new URLClassLoader(new URL[] { classes.toUri().toURL() }, StopsTest.class.getClassLoader()); var bad = new ArrayList<String>();
		for (var m : loader.loadClass("Stops").getDeclaredMethods()) {
			var e = m.getAnnotation(Export.class); if (e == null) continue; m.setAccessible(true); Throwable java = null; Object result = null; try { result = m.invoke(null); } catch (InvocationTargetException x) { java = x.getCause(); }
			var exe = classes.resolveSibling(e.name() + ".exe"); var b = new Build(); b.entry = e.name(); b.run(List.of(classes), exe); var p = new ProcessBuilder(exe.toString()).redirectErrorStream(true).start(); var said = new String(p.getInputStream().readAllBytes()).strip(); var code = p.waitFor();
			if (java == null) { if (code != (int) result || !said.isEmpty()) bad.add(e.name() + " gave " + code + " and said " + said); continue; }
			var at = Arrays.stream(java.getStackTrace()).filter(f -> f.getFileName() != null && f.getFileName().equals("Stops.java")).findFirst().orElseThrow().getLineNumber(); var type = java.getClass().getName(); if (e.name().equals("made_elsewhere")) at = 25;          // the JVM names the line of the new, not of the throw
			var known = Set.of("thrown", "own_exception", "divide", "divide_long", "remainder", "through_finally").contains(e.name()); var wanted = "Stops.java:" + at + ": " + (known ? java.toString() : type);
			if (code == 0 || !said.startsWith(e.name().equals("exact") ? "Math.java:" : e.name().equals("outside_a_text") ? "TString.java:" : wanted)) bad.add(e.name() + ": wanted [" + wanted + "], got [" + said + "], exit code " + code);
		}
		assertTrue(bad.isEmpty(), () -> String.join("\n", bad));
	}
}
