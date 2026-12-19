package tjdk.java.lang;

import static j2llvm.rt.Here.*;

public final class TLong extends Number implements Comparable<Long> {
	private final long value;
	private TLong(long value) { this.value = value; }

	public static Long valueOf(long v) { return v >= -128 && v <= 127 ? (Long) small((int) v + 128) : (Long) (Object) new TLong(v); }
	public static Long valueOf(String s) { return parseLong(s, 10); }
	@Override public int intValue() { return (int) value; }
	@Override public long longValue() { return value; }
	@Override public float floatValue() { return value; }
	@Override public double doubleValue() { return value; }
	@Override public boolean equals(Object o) { return o instanceof Long v && v.longValue() == value; }
	@Override public int hashCode() { return Long.hashCode(value); }
	@Override public int compareTo(Long o) { return Long.compare(value, o.longValue()); }
	@Override public String toString() { return toString(value); }

	public static String toString(long v) {
		var n = v < 0 ? 2 : 1; for (var r = v / 10; r != 0; r /= 10) n++;
		var s = text(n); if (v < 0) TString.put(s, 0, '-'); do { TString.put(s, --n, (char) ('0' + Math.abs(v % 10))); v /= 10; } while (v != 0); return s;
	}
	public static String toString(long v, int radix) {
		if (radix < 2 || radix > 36) radix = 10; var n = v < 0 ? 2 : 1; for (var r = v / radix; r != 0; r /= radix) n++;
		var s = text(n); if (v < 0) TString.put(s, 0, '-'); do { TString.put(s, --n, digit((int) Math.abs(v % radix))); v /= radix; } while (v != 0); return s;
	}
	static char digit(int d) { return (char) (d < 10 ? '0' + d : 'a' + d - 10); }
	/** The bits of v in digits of so many bits each. */
	static String bits(long v, int each) { var n = 1; for (var r = v >>> each; r != 0; r >>>= each) n++; var s = text(n); do { TString.put(s, --n, digit((int) v & (1 << each) - 1)); v >>>= each; } while (v != 0); return s; }
	public static String toHexString(long v) { return bits(v, 4); }
	public static String toOctalString(long v) { return bits(v, 3); }
	public static String toBinaryString(long v) { return bits(v, 1); }

	public static long parseLong(String s) { return parseLong(s, 10); }
	public static long parseLong(String s, int radix) { return parse(s, radix, Long.MIN_VALUE, Long.MAX_VALUE); }
	static long parse(String s, int radix, long min, long max) {
		if (s == null) throw new NumberFormatException("Cannot parse null string: null"); if (radix < 2 || radix > 36) throw new NumberFormatException("radix " + radix + (radix < 2 ? " less than Character.MIN_RADIX" : " greater than Character.MAX_RADIX"));
		var n = s.length(); var minus = n > 0 && s.charAt(0) == '-'; var i = minus || n > 0 && s.charAt(0) == '+' ? 1 : 0; var limit = minus ? min : -max; var v = 0L; if (i == n) throw wrong(s, radix);
		for (; i < n; i++) { var d = Character.digit(s.charAt(i), radix); if (d < 0 || v < (limit + d) / radix) throw wrong(s, radix); v = v * radix - d; }          // counts down, for the smallest number has no positive twin
		return minus ? v : -v;
	}
	private static NumberFormatException wrong(String s, int radix) { return new NumberFormatException("For input string: \"" + s + "\"" + (radix == 10 ? "" : " under radix " + radix)); }
}
