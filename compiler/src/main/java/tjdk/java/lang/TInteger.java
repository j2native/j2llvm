package tjdk.java.lang;

import static j2llvm.rt.Here.*;

public final class TInteger extends Number implements Comparable<Integer> {
	private final int value;
	private TInteger(int value) { this.value = value; }

	public static Integer valueOf(int v) { return v >= -128 && v <= 127 ? (Integer) small(v + 128) : (Integer) (Object) new TInteger(v); }
	public static Integer valueOf(String s) { return parseInt(s, 10); }
	@Override public int intValue() { return value; }
	@Override public long longValue() { return value; }
	@Override public float floatValue() { return value; }
	@Override public double doubleValue() { return value; }
	@Override public boolean equals(Object o) { return o instanceof Integer v && v.intValue() == value; }
	@Override public int hashCode() { return value; }
	@Override public int compareTo(Integer o) { return Integer.compare(value, o.intValue()); }
	@Override public String toString() { return toString(value); }

	public static String toString(int v) { return Long.toString(v); }
	public static String toString(int v, int radix) { return Long.toString(v, radix); }
	public static String toHexString(int v) { return TLong.bits(v & 0xFFFFFFFFL, 4); }
	public static String toOctalString(int v) { return TLong.bits(v & 0xFFFFFFFFL, 3); }
	public static String toBinaryString(int v) { return TLong.bits(v & 0xFFFFFFFFL, 1); }
	public static int parseInt(String s) { return parseInt(s, 10); }
	public static int parseInt(String s, int radix) { return (int) TLong.parse(s, radix, Integer.MIN_VALUE, Integer.MAX_VALUE); }
}
