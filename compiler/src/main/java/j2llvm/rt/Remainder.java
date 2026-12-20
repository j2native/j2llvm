package j2llvm.rt;

/** x % y for floats, exact as Java defines it, by long division on the bits. LLVM would call C's fmod, and there is no C library here. */
final class Remainder {
	static double of(double x, double y) {
		long a = Double.doubleToRawLongBits(x), b = Double.doubleToRawLongBits(y), sign = a & Long.MIN_VALUE; a ^= sign; b &= Long.MAX_VALUE;
		if (b == 0 || a >= 0x7FF0000000000000L || b > 0x7FF0000000000000L) return x * y / (x * y);
		if (a < b) return x;
		if (a == b) return Double.longBitsToDouble(sign);
		int ea = (int) (a >>> 52), eb = (int) (b >>> 52); a &= 0xFFFFFFFFFFFFFL; b &= 0xFFFFFFFFFFFFFL;
		if (ea == 0) { int n = Long.numberOfLeadingZeros(a) - 11; a <<= n; ea = 1 - n; } else a |= 1L << 52;
		if (eb == 0) { int n = Long.numberOfLeadingZeros(b) - 11; b <<= n; eb = 1 - n; } else b |= 1L << 52;
		for (; ea > eb; ea--) { if (a >= b) a -= b; a <<= 1; }
		if (a >= b) a -= b;
		if (a == 0) return Double.longBitsToDouble(sign);
		int n = Long.numberOfLeadingZeros(a) - 11; a <<= n; ea -= n;
		a = ea > 0 ? a ^ 1L << 52 | (long) ea << 52 : a >>> 1 - ea;
		return Double.longBitsToDouble(a | sign);
	}
}
