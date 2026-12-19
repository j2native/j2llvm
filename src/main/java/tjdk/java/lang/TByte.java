package tjdk.java.lang;

import static j2llvm.rt.Here.*;

public final class TByte extends Number implements Comparable<Byte> {
	private final byte value;
	private TByte(byte value) { this.value = value; }

	public static Byte valueOf(byte v) { return v >= -128 && v <= 127 ? (Byte) small(v + 128) : (Byte) (Object) new TByte(v); }
	@Override public int intValue() { return value; }
	@Override public long longValue() { return value; }
	@Override public float floatValue() { return value; }
	@Override public double doubleValue() { return value; }
	@Override public boolean equals(Object o) { return o instanceof Byte v && v.byteValue() == value; }
	@Override public int hashCode() { return value; }
	@Override public int compareTo(Byte o) { return value - o.byteValue(); }
	@Override public String toString() { return toString(value); }
	public static String toString(byte v) { return Long.toString(v); }
}
