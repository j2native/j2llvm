package tjdk.java.lang;

/** What a program can ask about a class: its names. The objects are written by the compiler, one for each class that is asked about. */
public final class TClass<T> {
	private final String name, simple;
	private TClass(String name, String simple) { this.name = name; this.simple = simple; }

	public String getName() { return name; }
	public String getSimpleName() { return simple; }
	public String getTypeName() { return name; }
	public boolean desiredAssertionStatus() { return false; }
}
