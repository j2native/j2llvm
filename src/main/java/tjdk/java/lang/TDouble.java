package tjdk.java.lang;

public final class TDouble extends Number implements Comparable<Double> {
	private final double value;
	private TDouble(double value) { this.value = value; }

	public static Double valueOf(double v) { return (Double) (Object) new TDouble(v); }
	@Override public int intValue() { return (int) value; }
	@Override public long longValue() { return (long) value; }
	@Override public float floatValue() { return (float) value; }
	@Override public double doubleValue() { return value; }
	@Override public boolean equals(Object o) { return o instanceof Double v && Double.compare(v.doubleValue(), value) == 0; }
	@Override public int hashCode() { return Double.hashCode(value); }
	@Override public int compareTo(Double o) { return Double.compare(value, o.doubleValue()); }
	@Override public String toString() { return toString(value); }
	public static String toString(double v) { return TDecimals.of(v); }
	public boolean isNaN() { return value != value; }
}
