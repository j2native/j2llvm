package made.here;

import j2n.*;

/** Exported methods of every type C knows, with names that need care in the class that calls them. */
class Sums {
	@Export(name = "all") static double all(boolean a, byte b, char c, short d, int e, long f, float g, double h, Address i) { return (a ? 1 : 2) + b * 3.0 + c * 5.0 + d * 7.0 + e * 11.0 + f * 13.0 + g * 17.0 + h * 19.0 + i.getInt(); }
	@Export(name = "flip") static boolean flip(boolean v) { return !v; }
	@Export(name = "next-byte") static byte next(byte v) { return (byte) (v + 1); }
	@Export(name = "next.char") static char next(char v) { return (char) (v + 1); }
	@Export(name = "next_short") static short next(short v) { return (short) (v + 1); }
	@Export(name = "NEXT_SHORT") static int next(int v) { return v + 1; }
	@Export(name = "float") static float half(float FLOAT) { return FLOAT / 2; }
	@Export(name = "library") static long library(long LIBRARY) { return LIBRARY * 2; }
	@Export(name = "put") static void put(Address to, int v) { to.putInt(v); }
	@Export(name = "after") static Address after(Address p, long n) { return p.add(n); }
	static class Inner { @Export(name = "inner") static int nothing() { return 42; } }
}
