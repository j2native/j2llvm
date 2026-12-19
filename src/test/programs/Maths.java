import org.teavm.interop.*;

/** What the JDK's number classes offer, compiled from the JDK's own code where it is not one instruction. */
class Maths {
	@Export(name = "ints") static int ints(int a, int b) { return Math.floorMod(a, b | 1) + Math.floorDiv(a, b | 1) * 3 + Integer.signum(a) + Integer.compare(a, b) + Math.clamp(a, Math.min(b, 5), Math.max(b, 5)) + Integer.highestOneBit(a) + Integer.reverse(b) + Math.absExact(a == Integer.MIN_VALUE ? 1 : a) + Integer.compress(a, b) + Integer.expand(a, b); }
	@Export(name = "longs") static long longs(long a, long b) { return Math.floorMod(a, b | 1) + Math.floorDiv(a, b | 1) + Long.signum(a) + Long.compare(a, b) + Math.multiplyHigh(a, b) + Math.unsignedMultiplyHigh(a, b) + Long.reverse(a) + Long.numberOfLeadingZeros(b) + Long.bitCount(a ^ b); }
	@Export(name = "unsigned") static long unsigned(int a, int b, long c, long d) { return Integer.divideUnsigned(a, b | 1) + Integer.remainderUnsigned(a, b | 1) + Long.divideUnsigned(c, d | 1) + Long.remainderUnsigned(c, d | 1) + Integer.compareUnsigned(a, b) + Long.compareUnsigned(c, d) + Integer.toUnsignedLong(a) + Byte.toUnsignedInt((byte) b); }
	@Export(name = "rounding") static double rounding(double a, float b) { return Math.floor(a) + Math.ceil(a) * 3 + Math.rint(a) * 5 + Math.round(a) + Math.round(b) + Math.signum(a) + Math.copySign(b, a); }
	@Export(name = "floats") static double floats(float a, float b, double c, double d) { return Math.ulp(a) + Math.nextUp(b) + Math.scalb(a, 3) + Math.getExponent(c) + Math.nextAfter(c, d) + Float.compare(a, b) + Double.compare(c, d) + Math.sqrt(Math.abs(d)); }
	@Export(name = "half_floats") static int half(float a, short b) { return (Float.isNaN(a) ? 0 : Float.floatToFloat16(a)) * 31 + Float.floatToIntBits(Float.float16ToFloat(b)); }
	@Export(name = "exact") static long exact(int a, int b) { return Math.addExact((long) a, b) + Math.multiplyExact((long) a, 3L) + Math.toIntExact(a) + Math.negateExact((long) b) + Math.multiplyFull(a, b); }
	@Export(name = "boxes") static int boxes(int a, long b, double c) { Integer x = a; Long y = b; Double z = c; Object o = x; return x.hashCode() + y.hashCode() + z.hashCode() + (o.equals(a) ? 1 : 0) + (x.equals(7) ? 2 : 0) + x.compareTo(9) + Boolean.hashCode(a > 3); }
}
