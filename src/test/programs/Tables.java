import org.teavm.interop.*;

class Tables {
	enum E { A, B, C } record P(int x, double y) { }
	static final int[] PRIMES = { 2, 3, 5, 7, 11, 13 }, SQUARES = squares(50); static final long[] LONGS = { Long.MIN_VALUE, -1, 1L << 40 }; static final byte[] BYTES = { -128, 127, 3 }; static final char[] CHARS = { 'a', '\uFFFF', 'z' }; static final short[] SHORTS = { -32768, 5 }; static final float[] FLOATS = { 0.1f, -0f, Float.NaN, 3e38f }; static final double[] DOUBLES = { 0.1, Double.MIN_VALUE, Double.NEGATIVE_INFINITY }; static final boolean[] FLAGS = { true, false, true };
	static final P[] POINTS = { new P(1, 0.5), new P(-4, 1e300), new P(7, Double.NaN) }; static final E[] ORDER = { E.C, E.A, E.A, E.B };
	static final int SEED = PRIMES[3] * 1000 + SQUARES.length, SHIFTED = Integer.rotateLeft(SEED, 5); static final double HALF = Math.sqrt(0.25); static final P BEST = POINTS[1];
	static int[] squares(int n) { var r = new int[n]; for (int i = 0; i < n; i++) r[i] = i * i; return r; }
	record Spot(Address p) { static final int[] STEPS = { 3, 1, 2 }; int read(int i) { return p.add(STEPS[Math.floorMod(i, 3)]).getByte(); } }
static int at(int[] t, int i) { return t[Math.floorMod(i, t.length)]; }

	@Export(name = "numbers") static double numbers(int i) { return at(PRIMES, i) + at(SQUARES, i) + LONGS[Math.floorMod(i, 3)] + BYTES[Math.floorMod(i, 3)] + CHARS[Math.floorMod(i, 3)] + SHORTS[i & 1] + DOUBLES[Math.floorMod(i, 3)]; }
	@Export(name = "chosen_table") static int chosen(int i) { int[] t = null; if (i > 0) t = i > 9 ? PRIMES : SQUARES; return t == null ? -1 : t[i & 3] + t.length; }
	@Export(name = "floats") static float floats(int i) { return FLOATS[i & 3]; }
	@Export(name = "flags") static boolean flags(int i) { return FLAGS[Math.floorMod(i, 3)]; }
	@Export(name = "objects") static double objects(int i) { var r = 0.0; for (var p : POINTS) r = r * 2 + p.x(); return r + POINTS[Math.floorMod(i, 3)].y() + ORDER[i & 3].ordinal(); }
	@Export(name = "constants") static double constants(int i) { return SEED + SHIFTED + HALF * i + BEST.y(); }
	@Export(name = "table_beside_an_address") static int spot(Address p, int i) { return new Spot(p.add(i & 63)).read(i); }
@Export(name = "asserted") static int asserted(int i) { assert i > 1_000_000 : "off by default, as on the JVM"; return i + 1; }
	@Export(name = "dense_switch") static int dense(int i) { return switch (i & 15) { case 0 -> 3; case 1 -> 1; case 2 -> 4; case 3 -> 1; case 4 -> 5; case 5 -> 9; case 6 -> 2; case 9 -> 6; default -> -i; }; }
}
