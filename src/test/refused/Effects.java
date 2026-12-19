import org.teavm.interop.*;

/** Start-up code that does something, or fails: nobody reads a field of it, and still the JVM would run it. */
class Effects {
	static class Prints { static { System.out.println("hello"); } static int one() { return 1; } }
	static class Fails { static final int X = Integer.signum(0) / Integer.signum(0); static int one() { return 1; } }
	static class Made { static final long T = System.nanoTime(); final int v = 1; }
	static class Counts { static int n = 5, m = n * 2; static int one() { return 1; } } // ok: it only works out values
	@Export(name = "a") static int prints(int n) { return Prints.one(); } // S2-start
	@Export(name = "b") static int fails(int n) { return Fails.one(); } // S2-start
	@Export(name = "c") static int made(int n) { return new Made().v; } // S2-start
	@Export(name = "d") static int counts(int n) { return Counts.one(); }
}
