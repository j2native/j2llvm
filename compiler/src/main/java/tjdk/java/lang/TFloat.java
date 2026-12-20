package tjdk.java.lang;

public final class TFloat extends Number implements Comparable<Float> {
	private final float value;
	private TFloat(float value) { this.value = value; }

	public static Float valueOf(float v) { return (Float) (Object) new TFloat(v); }
	@Override public int intValue() { return (int) value; }
	@Override public long longValue() { return (long) value; }
	@Override public float floatValue() { return (float) value; }
	@Override public double doubleValue() { return value; }
	@Override public boolean equals(Object o) { return o instanceof Float v && Float.compare(v.floatValue(), value) == 0; }
	@Override public int hashCode() { return Float.hashCode(value); }
	@Override public int compareTo(Float o) { return Float.compare(value, o.floatValue()); }
	@Override public String toString() { return toString(value); }
	public static String toString(float v) { return TDecimals.of(v); }
	public boolean isNaN() { return value != value; }
}
