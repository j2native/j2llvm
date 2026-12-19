package j2n;

import module java.base;
import static java.lang.foreign.ValueLayout.*;

/**
 * A C pointer. Compiled by j2llvm each method is one instruction and an Address is a plain number; on the JVM it is this class, over the
 * Foreign Function and Memory API. Reads and writes are not checked against any size, as in C. Two addresses are compared with equals or toLong.
 * The names are those of TeaVM's org.teavm.interop.Address.
 */
public final class Address {
	private static final MemorySegment ALL = MemorySegment.NULL.reinterpret(Long.MAX_VALUE);
	private final long at;
	private Address(long at) { this.at = at; }

	public static Address fromLong(long v) { return new Address(v); }
	public static Address fromInt(int v) { return new Address(v); }
	public long toLong() { return at; }
	public int toInt() { return (int) at; }
	public Address add(int n) { return new Address(at + n); }
	public Address add(long n) { return new Address(at + n); }
	public long diff(Address o) { return at - o.at; }
	public boolean isLessThan(Address o) { return Long.compareUnsigned(at, o.at) < 0; }
	/** The next address at or after this one that is a multiple of n. */
	public static Address align(Address a, int n) { return new Address(Long.divideUnsigned(a.at + n - 1, n) * n); }
	/** The size of a pointer. */
	public static int sizeOf() { return 8; }

	public byte getByte() { return ALL.get(JAVA_BYTE, at); }
	public void putByte(byte v) { ALL.set(JAVA_BYTE, at, v); }
	public short getShort() { return ALL.get(JAVA_SHORT_UNALIGNED, at); }
	public void putShort(short v) { ALL.set(JAVA_SHORT_UNALIGNED, at, v); }
	public char getChar() { return ALL.get(JAVA_CHAR_UNALIGNED, at); }
	public void putChar(char v) { ALL.set(JAVA_CHAR_UNALIGNED, at, v); }
	public int getInt() { return ALL.get(JAVA_INT_UNALIGNED, at); }
	public void putInt(int v) { ALL.set(JAVA_INT_UNALIGNED, at, v); }
	public long getLong() { return ALL.get(JAVA_LONG_UNALIGNED, at); }
	public void putLong(long v) { ALL.set(JAVA_LONG_UNALIGNED, at, v); }
	public float getFloat() { return ALL.get(JAVA_FLOAT_UNALIGNED, at); }
	public void putFloat(float v) { ALL.set(JAVA_FLOAT_UNALIGNED, at, v); }
	public double getDouble() { return ALL.get(JAVA_DOUBLE_UNALIGNED, at); }
	public void putDouble(double v) { ALL.set(JAVA_DOUBLE_UNALIGNED, at, v); }
	public Address getAddress() { return new Address(getLong()); }
	public void putAddress(Address v) { putLong(v == null ? 0 : v.at); }

	public static void fill(Address a, byte v, int n) { ALL.asSlice(a.at, n).fill(v); }
	public static void fillZero(Address a, int n) { fill(a, (byte) 0, n); }
	/** Copies n bytes; the two blocks may overlap. */
	public static void moveMemoryBlock(Address from, Address to, int n) { MemorySegment.copy(ALL, from.at, ALL, to.at, n); }

	@Override public boolean equals(Object o) { return o instanceof Address a && a.at == at; }
	@Override public int hashCode() { return Long.hashCode(at); }
	@Override public String toString() { return "0x" + Long.toHexString(at); }
}
