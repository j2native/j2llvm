package tjdk.java.lang;

import java.math.BigInteger;

/**
 * The shortest decimal that reads back as the same double or float, as the JDK writes it. Raffaello Giulietti, "The Schubfach way to render
 * doubles": the number and the two borders of its interval are scaled by a power of ten, taken from a table of 126 bits each.
 */
final class TDecimals {
	private static final int FIRST = -324, LAST = 292;
	private static final long LOW = (1L << 63) - 1;
	private static final long[] POWERS = powers();

	private static long[] powers() {
		var r = new long[(LAST - FIRST + 1) * 2];
		for (int k = FIRST; k <= LAST; k++) {
			var up = 125 - log2(-k); var ten = BigInteger.TEN.pow(Math.abs(k)); var g = (k <= 0 ? ten.shiftLeft(up) : BigInteger.ONE.shiftLeft(up).divide(ten)).add(BigInteger.ONE);
			r[(k - FIRST) * 2] = g.shiftRight(63).longValue(); r[(k - FIRST) * 2 + 1] = g.longValue() & LOW;
		}
		return r;
	}
	/** The logarithm of 10 to this power, rounded down. */
	private static int log2(int power) { return (int) (power * 913_124_641_741L >> 38); }

	static String of(double v) {
		var bits = Double.doubleToRawLongBits(v); var t = bits & (1L << 52) - 1; var e = (int) (bits >>> 52) & 0x7FF;
		return e == 0x7FF ? special(t != 0, bits < 0) : signed(bits < 0, e, t, 52, -1074, 3);
	}
	static String of(float v) {
		var bits = Float.floatToRawIntBits(v); var t = bits & (1 << 23) - 1; var e = bits >>> 23 & 0xFF;
		return e == 0xFF ? special(t != 0, bits < 0) : signed(bits < 0, e, t, 23, -149, 8);
	}
	private static String special(boolean nan, boolean minus) { return nan ? "NaN" : minus ? "-Infinity" : "Infinity"; }
	private static String signed(boolean minus, int e, long t, int p, int least, int tiny) {
		if (e == 0 && t == 0) return minus ? "-0.0" : "0.0"; var one = 1L << p; String s;
		if (e != 0) { var q = least - 1 + e; var c = one | t; s = q < 0 && q >= -p && (c & (1L << -q) - 1) == 0 ? text(c >> -q, 0) : shortest(q, c, one, least, 0); }
		else s = t < tiny ? shortest(least, 10 * t, one, least, -1) : shortest(least, t, one, least, 0);
		return minus ? "-" + s : s;
	}

	private static String shortest(int q, long c, long one, int least, int more) {
		var odd = c & 1; var even = c != one || q == least; var mid = c << 2; var low = mid - (even ? 2 : 1); var k = (int) (q * 661_971_961_083L - (even ? 0 : 274_743_187_321L) >> 41);
		var h = q + log2(-k) + 2; long g1 = POWERS[(k - FIRST) * 2], g0 = POWERS[(k - FIRST) * 2 + 1];
		long v = scaled(g1, g0, mid << h), a = scaled(g1, g0, low << h), b = scaled(g1, g0, mid + 2 << h), s = v >> 2; k += more;
		if (s >= 100) { var d = s / 10 * 10; boolean down = a + odd <= d << 2, up = (d + 10 << 2) + odd <= b; if (down != up) return text(down ? d : d + 10, k); }
		boolean down = a + odd <= s << 2, up = (s + 1 << 2) + odd <= b; if (down != up) return text(down ? s : s + 1, k);
		var near = v - (s + s + 1 << 1); return text(near < 0 || near == 0 && (s & 1) == 0 ? s : s + 1, k);
	}
	/** g * c / 2^126, with the last bit set when something was cut off. */
	private static long scaled(long g1, long g0, long c) { var z = (g1 * c >>> 1) + Math.multiplyHigh(g0, c); return Math.multiplyHigh(g1, c) + (z >>> 63) | (z & LOW) + LOW >>> 63; }

	/** n * 10^e: plain between a thousandth and ten million, otherwise with an exponent. */
	private static String text(long n, int e) {
		while (n % 10 == 0) { n /= 10; e++; } var s = Long.toString(n); var at = s.length() + e - 1;
		if (at >= 7 || at < -3) return s.substring(0, 1) + "." + (s.length() > 1 ? s.substring(1) : "0") + "E" + at;
		if (at < 0) return "0." + "0".repeat(-at - 1) + s;
		return at + 1 >= s.length() ? s + "0".repeat(at + 1 - s.length()) + ".0" : s.substring(0, at + 1) + "." + s.substring(at + 1);
	}
}
