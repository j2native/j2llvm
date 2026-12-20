package tjdk.java.lang;

public abstract class TEnum<E extends TEnum<E>> implements Comparable<E> {
	private final String name;
	private final int ordinal;
	protected TEnum(String name, int ordinal) { this.name = name; this.ordinal = ordinal; }

	public final String name() { return name; }
	public final int ordinal() { return ordinal; }
	@Override public String toString() { return name; }
	@Override public final int compareTo(E o) { return ordinal - ((TEnum<?>) o).ordinal; }
	@Override public final boolean equals(Object o) { return this == o; }
	@Override public final int hashCode() { return super.hashCode(); }

	/** What the compiler makes of valueOf. */
	static TEnum<?> find(TEnum<?>[] all, String name, Class<?> type) {
		if (name == null) throw new NullPointerException("Name is null"); for (var e : all) if (e.name.equals(name)) return e;
		throw new IllegalArgumentException("No enum constant " + type.getName().replace('$', '.') + "." + name);
	}
}
