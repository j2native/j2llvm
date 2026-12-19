package tjdk.java.lang;

/** java.lang.Object: without a name of its own, an object is where it lies. */
public class TObject {
	@Override public boolean equals(Object o) { return this == o; }
	@Override public int hashCode() { return System.identityHashCode(this); }
	@Override public String toString() { return getClass().getName() + "@" + Integer.toHexString(hashCode()); }
}
