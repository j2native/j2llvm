import java.util.function.*;
import org.teavm.interop.*;

class Statics_ {
	static int count; static final long START = System.nanoTime(); static final double DICE = Math.random(); static final Address NOWHERE = Address.fromLong(0); static final Integer NONE = null; static final java.util.List<Integer> LIST = java.util.List.of(1);
	static class Broken { static final int X = 1 / Integer.signum(0); }
	@Export(name = "a") static int written(int n) { count = n; return n; } // S1-static
	@Export(name = "b") static int read(int n) { return count; } // S1-static
	static class Clock { static final long T = System.currentTimeMillis(); } static class Dice { static final double D = Math.random(); } static class Null { static final Integer N = none(); static Integer none() { return null; } } static class Place { static final Address A = Address.fromLong(8); }
	static class Own { static final IntUnaryOperator F = IntUnaryOperator.identity(); }
	@Export(name = "c") static long clock(int n) { return Clock.T; } // S2-start
	@Export(name = "d") static double dice(int n) { return Dice.D; } // S2-start
	@Export(name = "e") static int broken(int n) { return Broken.X; } // S2-start
	@Export(name = "f") static int empty(int n) { return Null.N; } // V1-null
	@Export(name = "g") static long place(int n) { return Place.A.toLong(); } // S2-start
	@Export(name = "h") static int library(int n) { return Own.F.applyAsInt(n); } // S2-start
}
