package tjdk.java.lang;

import static j2llvm.rt.Here.*;

public final class TShort extends Number implements Comparable<Short> {
	private final short value;
	private TShort(short value) { this.value = value; }

	public static Short valueOf(short v) { return v >= -128 && v <= 127 ? (Short) small(v + 128) : (Short) (Object) new TShort(v); }
	@Override public int intValue() { return value; }
	@Override public long longValue() { return value; }
	@Override public float floatValue() { return value; }
	@Override public double doubleValue() { return value; }
	@Override public boolean equals(Object o) { return o instanceof Short v && v.shortValue() == value; }
	@Override public int hashCode() { return value; }
	@Override public int compareTo(Short o) { return value - o.shortValue(); }
	@Override public String toString() { return toString(value); }
	public static String toString(short v) { return Long.toString(v); }
}
