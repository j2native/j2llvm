package tjdk.java.util;

/** What java.util.Objects asks the JDK's inside for; its other methods come from the JDK's own class file. */
public final class TObjects {
	public static int checkIndex(int i, int n) { if (i < 0 || i >= n) throw new IndexOutOfBoundsException("Index " + i + " out of bounds for length " + n); return i; }
	public static int checkFromToIndex(int from, int to, int n) { if (from < 0 || from > to || to > n) throw new IndexOutOfBoundsException("Range [" + from + ", " + to + ") out of bounds for length " + n); return from; }
	public static int checkFromIndexSize(int from, int size, int n) { if ((n | from | size) < 0 || size > n - from) throw new IndexOutOfBoundsException("Range [" + from + ", " + from + " + " + size + ") out of bounds for length " + n); return from; }
}
