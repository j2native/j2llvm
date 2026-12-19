package j2llvm;

import module java.base;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

/** Random programs, on the JVM and natively. More of them: -Dprograms=1000 -Dseed=1. */
class RandomProgramsTest {
	static final int PROGRAMS = Integer.getInteger("programs", 12), FIRST = Integer.getInteger("seed", 1);

	@Test void numbers() throws Throwable { run("N", seed -> new Numbers(seed).program("N" + seed, 20)); }

	@Test void things() throws Throwable { run("T", seed -> new Things(seed).program("T" + seed, 14)); }
	@Test void thingsOnTheHeap() throws Throwable { run("T", seed -> new Things(seed).program("T" + seed, 14), true); }

	@Test void heaps() throws Throwable { run("H", seed -> new Heaps(seed).program("H" + seed, 14), true); }

	static void run(String name, LongFunction<String> source) throws Throwable { run(name, source, false); }
	static void run(String name, LongFunction<String> source, boolean heap) throws Throwable {
		var bad = new ArrayList<String>(); long runs = 0; int refused = 0;
		for (long seed = FIRST; seed < FIRST + PROGRAMS; seed++) {
			var n = name + seed;
			try (var t = new Twice(n, Map.of(n + ".java", source.apply(seed)), seed % 3 == 0 ? "x86-64-v3" : null, heap)) {
				var r = new Random(seed); Files.writeString(Path.of("target", "twice", "last.txt"), n);
				for (var f : t.java.entrySet()) for (int k = 0; k < 60; k++) { var d = t.differs(f.getKey(), Arrays.stream(f.getValue().getParameterTypes()).map(p -> Numbers.value(p, r)).toArray()); runs++; if (d != null) { bad.add(d); break; } }
			} catch (Refused e) { if (e.all.stream().allMatch(x -> x.code().equals("H4-itself"))) refused++; else bad.add(n + ": " + e.getMessage()); } catch (IllegalStateException e) { bad.add(n + ": " + e.getMessage().lines().limit(6).map(l -> l.substring(0, Math.min(300, l.length()))).collect(Collectors.joining("\n"))); }
			if (bad.size() > 10) break;
		}
		System.out.println(name + ": " + runs + " calls compared in " + PROGRAMS + " programs, " + refused + " refused because an object would hold itself"); assertTrue(refused <= PROGRAMS / 3 + 1); assertTrue(bad.isEmpty(), () -> String.join("\n", bad));
	}
}
