package tjdk.java.lang;

import static j2llvm.rt.Here.*;

public final class TBoolean implements Comparable<Boolean> {
	public static final Boolean TRUE = true, FALSE = false;
	private final boolean value;
	private TBoolean(boolean value) { this.value = value; }

	public static Boolean valueOf(boolean v) { return (Boolean) small(v ? 1 : 0); }
	public static Boolean valueOf(String s) { return Boolean.parseBoolean(s); }
	public boolean booleanValue() { return value; }
	@Override public boolean equals(Object o) { return o instanceof Boolean v && v.booleanValue() == value; }
	@Override public int hashCode() { return Boolean.hashCode(value); }
	@Override public int compareTo(Boolean o) { return Boolean.compare(value, o.booleanValue()); }
	@Override public String toString() { return toString(value); }
	public static String toString(boolean v) { return v ? "true" : "false"; }
}
