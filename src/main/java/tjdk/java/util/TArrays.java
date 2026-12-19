package tjdk.java.util;

import static j2llvm.rt.Here.like;
import java.util.*;

/** java.util.Arrays, as far as it is here. */
public final class TArrays {
	private static void range(int n, int from, int to) { if (from > to) throw new IllegalArgumentException("fromIndex(" + from + ") > toIndex(" + to + ")"); if (from < 0) throw new ArrayIndexOutOfBoundsException(from); if (to > n) throw new ArrayIndexOutOfBoundsException(to); }          // the exception makes a text of the index
	private static int part(int n, int from, int to) { if (from > to) throw new IllegalArgumentException(from + " > " + to); if (from < 0 || from > n) throw new ArrayIndexOutOfBoundsException(from); return to - from; }

	public static byte[] copyOf(byte[] a, int n) { var r = like(a, n); System.arraycopy(a, 0, r, 0, Math.min(a.length, n)); return r; }
	public static byte[] copyOfRange(byte[] a, int from, int to) { var n = part(a.length, from, to); var r = like(a, n); System.arraycopy(a, from, r, 0, Math.min(a.length - from, n)); return r; }
	public static void fill(byte[] a, byte v) { for (int i = 0; i < a.length; i++) a[i] = v; }
	public static void fill(byte[] a, int from, int to, byte v) { range(a.length, from, to); for (int i = from; i < to; i++) a[i] = v; }
	public static boolean equals(byte[] a, byte[] b) { if (a == b) return true; if (a == null || b == null || a.length != b.length) return false; for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false; return true; }
	public static int hashCode(byte[] a) { if (a == null) return 0; var h = 1; for (int i = 0; i < a.length; i++) h = 31 * h + a[i]; return h; }
	public static String toString(byte[] a) { if (a == null) return "null"; if (a.length == 0) return "[]"; var s = new StringBuilder().append('[').append(a[0]); for (int i = 1; i < a.length; i++) s.append(", ").append(a[i]); return s.append(']').toString(); }
	public static short[] copyOf(short[] a, int n) { var r = like(a, n); System.arraycopy(a, 0, r, 0, Math.min(a.length, n)); return r; }
	public static short[] copyOfRange(short[] a, int from, int to) { var n = part(a.length, from, to); var r = like(a, n); System.arraycopy(a, from, r, 0, Math.min(a.length - from, n)); return r; }
	public static void fill(short[] a, short v) { for (int i = 0; i < a.length; i++) a[i] = v; }
	public static void fill(short[] a, int from, int to, short v) { range(a.length, from, to); for (int i = from; i < to; i++) a[i] = v; }
	public static boolean equals(short[] a, short[] b) { if (a == b) return true; if (a == null || b == null || a.length != b.length) return false; for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false; return true; }
	public static int hashCode(short[] a) { if (a == null) return 0; var h = 1; for (int i = 0; i < a.length; i++) h = 31 * h + a[i]; return h; }
	public static String toString(short[] a) { if (a == null) return "null"; if (a.length == 0) return "[]"; var s = new StringBuilder().append('[').append(a[0]); for (int i = 1; i < a.length; i++) s.append(", ").append(a[i]); return s.append(']').toString(); }
	public static char[] copyOf(char[] a, int n) { var r = like(a, n); System.arraycopy(a, 0, r, 0, Math.min(a.length, n)); return r; }
	public static char[] copyOfRange(char[] a, int from, int to) { var n = part(a.length, from, to); var r = like(a, n); System.arraycopy(a, from, r, 0, Math.min(a.length - from, n)); return r; }
	public static void fill(char[] a, char v) { for (int i = 0; i < a.length; i++) a[i] = v; }
	public static void fill(char[] a, int from, int to, char v) { range(a.length, from, to); for (int i = from; i < to; i++) a[i] = v; }
	public static boolean equals(char[] a, char[] b) { if (a == b) return true; if (a == null || b == null || a.length != b.length) return false; for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false; return true; }
	public static int hashCode(char[] a) { if (a == null) return 0; var h = 1; for (int i = 0; i < a.length; i++) h = 31 * h + a[i]; return h; }
	public static String toString(char[] a) { if (a == null) return "null"; if (a.length == 0) return "[]"; var s = new StringBuilder().append('[').append(a[0]); for (int i = 1; i < a.length; i++) s.append(", ").append(a[i]); return s.append(']').toString(); }
	public static int[] copyOf(int[] a, int n) { var r = like(a, n); System.arraycopy(a, 0, r, 0, Math.min(a.length, n)); return r; }
	public static int[] copyOfRange(int[] a, int from, int to) { var n = part(a.length, from, to); var r = like(a, n); System.arraycopy(a, from, r, 0, Math.min(a.length - from, n)); return r; }
	public static void fill(int[] a, int v) { for (int i = 0; i < a.length; i++) a[i] = v; }
	public static void fill(int[] a, int from, int to, int v) { range(a.length, from, to); for (int i = from; i < to; i++) a[i] = v; }
	public static boolean equals(int[] a, int[] b) { if (a == b) return true; if (a == null || b == null || a.length != b.length) return false; for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false; return true; }
	public static int hashCode(int[] a) { if (a == null) return 0; var h = 1; for (int i = 0; i < a.length; i++) h = 31 * h + a[i]; return h; }
	public static String toString(int[] a) { if (a == null) return "null"; if (a.length == 0) return "[]"; var s = new StringBuilder().append('[').append(a[0]); for (int i = 1; i < a.length; i++) s.append(", ").append(a[i]); return s.append(']').toString(); }
	public static long[] copyOf(long[] a, int n) { var r = like(a, n); System.arraycopy(a, 0, r, 0, Math.min(a.length, n)); return r; }
	public static long[] copyOfRange(long[] a, int from, int to) { var n = part(a.length, from, to); var r = like(a, n); System.arraycopy(a, from, r, 0, Math.min(a.length - from, n)); return r; }
	public static void fill(long[] a, long v) { for (int i = 0; i < a.length; i++) a[i] = v; }
	public static void fill(long[] a, int from, int to, long v) { range(a.length, from, to); for (int i = from; i < to; i++) a[i] = v; }
	public static boolean equals(long[] a, long[] b) { if (a == b) return true; if (a == null || b == null || a.length != b.length) return false; for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false; return true; }
	public static int hashCode(long[] a) { if (a == null) return 0; var h = 1; for (int i = 0; i < a.length; i++) h = 31 * h + Long.hashCode(a[i]); return h; }
	public static String toString(long[] a) { if (a == null) return "null"; if (a.length == 0) return "[]"; var s = new StringBuilder().append('[').append(a[0]); for (int i = 1; i < a.length; i++) s.append(", ").append(a[i]); return s.append(']').toString(); }
	public static float[] copyOf(float[] a, int n) { var r = like(a, n); System.arraycopy(a, 0, r, 0, Math.min(a.length, n)); return r; }
	public static float[] copyOfRange(float[] a, int from, int to) { var n = part(a.length, from, to); var r = like(a, n); System.arraycopy(a, from, r, 0, Math.min(a.length - from, n)); return r; }
	public static void fill(float[] a, float v) { for (int i = 0; i < a.length; i++) a[i] = v; }
	public static void fill(float[] a, int from, int to, float v) { range(a.length, from, to); for (int i = from; i < to; i++) a[i] = v; }
	public static boolean equals(float[] a, float[] b) { if (a == b) return true; if (a == null || b == null || a.length != b.length) return false; for (int i = 0; i < a.length; i++) if (Float.floatToIntBits(a[i]) != Float.floatToIntBits(b[i])) return false; return true; }
	public static int hashCode(float[] a) { if (a == null) return 0; var h = 1; for (int i = 0; i < a.length; i++) h = 31 * h + Float.hashCode(a[i]); return h; }
	public static String toString(float[] a) { if (a == null) return "null"; if (a.length == 0) return "[]"; var s = new StringBuilder().append('[').append(a[0]); for (int i = 1; i < a.length; i++) s.append(", ").append(a[i]); return s.append(']').toString(); }
	public static double[] copyOf(double[] a, int n) { var r = like(a, n); System.arraycopy(a, 0, r, 0, Math.min(a.length, n)); return r; }
	public static double[] copyOfRange(double[] a, int from, int to) { var n = part(a.length, from, to); var r = like(a, n); System.arraycopy(a, from, r, 0, Math.min(a.length - from, n)); return r; }
	public static void fill(double[] a, double v) { for (int i = 0; i < a.length; i++) a[i] = v; }
	public static void fill(double[] a, int from, int to, double v) { range(a.length, from, to); for (int i = from; i < to; i++) a[i] = v; }
	public static boolean equals(double[] a, double[] b) { if (a == b) return true; if (a == null || b == null || a.length != b.length) return false; for (int i = 0; i < a.length; i++) if (Double.doubleToLongBits(a[i]) != Double.doubleToLongBits(b[i])) return false; return true; }
	public static int hashCode(double[] a) { if (a == null) return 0; var h = 1; for (int i = 0; i < a.length; i++) h = 31 * h + Double.hashCode(a[i]); return h; }
	public static String toString(double[] a) { if (a == null) return "null"; if (a.length == 0) return "[]"; var s = new StringBuilder().append('[').append(a[0]); for (int i = 1; i < a.length; i++) s.append(", ").append(a[i]); return s.append(']').toString(); }
	public static boolean[] copyOf(boolean[] a, int n) { var r = like(a, n); System.arraycopy(a, 0, r, 0, Math.min(a.length, n)); return r; }
	public static boolean[] copyOfRange(boolean[] a, int from, int to) { var n = part(a.length, from, to); var r = like(a, n); System.arraycopy(a, from, r, 0, Math.min(a.length - from, n)); return r; }
	public static void fill(boolean[] a, boolean v) { for (int i = 0; i < a.length; i++) a[i] = v; }
	public static void fill(boolean[] a, int from, int to, boolean v) { range(a.length, from, to); for (int i = from; i < to; i++) a[i] = v; }
	public static boolean equals(boolean[] a, boolean[] b) { if (a == b) return true; if (a == null || b == null || a.length != b.length) return false; for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false; return true; }
	public static int hashCode(boolean[] a) { if (a == null) return 0; var h = 1; for (int i = 0; i < a.length; i++) h = 31 * h + Boolean.hashCode(a[i]); return h; }
	public static String toString(boolean[] a) { if (a == null) return "null"; if (a.length == 0) return "[]"; var s = new StringBuilder().append('[').append(a[0]); for (int i = 1; i < a.length; i++) s.append(", ").append(a[i]); return s.append(']').toString(); }
	public static <T> T[] copyOf(T[] a, int n) { var r = like(a, n); System.arraycopy(a, 0, r, 0, Math.min(a.length, n)); return r; }
	public static <T> T[] copyOfRange(T[] a, int from, int to) { var n = part(a.length, from, to); var r = like(a, n); System.arraycopy(a, from, r, 0, Math.min(a.length - from, n)); return r; }
	public static void fill(Object[] a, Object v) { for (int i = 0; i < a.length; i++) a[i] = v; }
	public static void fill(Object[] a, int from, int to, Object v) { range(a.length, from, to); for (int i = from; i < to; i++) a[i] = v; }
	public static boolean equals(Object[] a, Object[] b) { if (a == b) return true; if (a == null || b == null || a.length != b.length) return false; for (int i = 0; i < a.length; i++) if (!Objects.equals(a[i], b[i])) return false; return true; }
	public static int hashCode(Object[] a) { if (a == null) return 0; var h = 1; for (int i = 0; i < a.length; i++) h = 31 * h + Objects.hashCode(a[i]); return h; }
	public static String toString(Object[] a) { if (a == null) return "null"; if (a.length == 0) return "[]"; var s = new StringBuilder().append('[').append(a[0]); for (int i = 1; i < a.length; i++) s.append(", ").append(a[i]); return s.append(']').toString(); }
	public static void sort(byte[] a) { sort(a, 0, a.length); }
	/** A heap sort: no more room, and equal numbers cannot be told apart. */
	public static void sort(byte[] a, int from, int to) {
		range(a.length, from, to); var n = to - from; for (int i = n / 2 - 1; i >= 0; i--) down(a, from, i, n);
		for (int i = n - 1; i > 0; i--) { var v = a[from]; a[from] = a[from + i]; a[from + i] = v; down(a, from, 0, i); }
	}
	private static void down(byte[] a, int from, int i, int n) { for (int c; (c = 2 * i + 1) < n; i = c) { if (c + 1 < n && a[from + c] < a[from + c + 1]) c++; if (!(a[from + i] < a[from + c])) return; var v = a[from + i]; a[from + i] = a[from + c]; a[from + c] = v; } }
	public static int binarySearch(byte[] a, byte key) { int low = 0, high = a.length - 1; while (low <= high) { var m = low + high >>> 1; var d = Byte.compare(a[m], key); if (d < 0) low = m + 1; else if (d > 0) high = m - 1; else return m; } return -(low + 1); }
	public static void sort(short[] a) { sort(a, 0, a.length); }
	/** A heap sort: no more room, and equal numbers cannot be told apart. */
	public static void sort(short[] a, int from, int to) {
		range(a.length, from, to); var n = to - from; for (int i = n / 2 - 1; i >= 0; i--) down(a, from, i, n);
		for (int i = n - 1; i > 0; i--) { var v = a[from]; a[from] = a[from + i]; a[from + i] = v; down(a, from, 0, i); }
	}
	private static void down(short[] a, int from, int i, int n) { for (int c; (c = 2 * i + 1) < n; i = c) { if (c + 1 < n && a[from + c] < a[from + c + 1]) c++; if (!(a[from + i] < a[from + c])) return; var v = a[from + i]; a[from + i] = a[from + c]; a[from + c] = v; } }
	public static int binarySearch(short[] a, short key) { int low = 0, high = a.length - 1; while (low <= high) { var m = low + high >>> 1; var d = Short.compare(a[m], key); if (d < 0) low = m + 1; else if (d > 0) high = m - 1; else return m; } return -(low + 1); }
	public static void sort(char[] a) { sort(a, 0, a.length); }
	/** A heap sort: no more room, and equal numbers cannot be told apart. */
	public static void sort(char[] a, int from, int to) {
		range(a.length, from, to); var n = to - from; for (int i = n / 2 - 1; i >= 0; i--) down(a, from, i, n);
		for (int i = n - 1; i > 0; i--) { var v = a[from]; a[from] = a[from + i]; a[from + i] = v; down(a, from, 0, i); }
	}
	private static void down(char[] a, int from, int i, int n) { for (int c; (c = 2 * i + 1) < n; i = c) { if (c + 1 < n && a[from + c] < a[from + c + 1]) c++; if (!(a[from + i] < a[from + c])) return; var v = a[from + i]; a[from + i] = a[from + c]; a[from + c] = v; } }
	public static int binarySearch(char[] a, char key) { int low = 0, high = a.length - 1; while (low <= high) { var m = low + high >>> 1; var d = Character.compare(a[m], key); if (d < 0) low = m + 1; else if (d > 0) high = m - 1; else return m; } return -(low + 1); }
	public static void sort(int[] a) { sort(a, 0, a.length); }
	/** A heap sort: no more room, and equal numbers cannot be told apart. */
	public static void sort(int[] a, int from, int to) {
		range(a.length, from, to); var n = to - from; for (int i = n / 2 - 1; i >= 0; i--) down(a, from, i, n);
		for (int i = n - 1; i > 0; i--) { var v = a[from]; a[from] = a[from + i]; a[from + i] = v; down(a, from, 0, i); }
	}
	private static void down(int[] a, int from, int i, int n) { for (int c; (c = 2 * i + 1) < n; i = c) { if (c + 1 < n && a[from + c] < a[from + c + 1]) c++; if (!(a[from + i] < a[from + c])) return; var v = a[from + i]; a[from + i] = a[from + c]; a[from + c] = v; } }
	public static int binarySearch(int[] a, int key) { int low = 0, high = a.length - 1; while (low <= high) { var m = low + high >>> 1; var d = Integer.compare(a[m], key); if (d < 0) low = m + 1; else if (d > 0) high = m - 1; else return m; } return -(low + 1); }
	public static void sort(long[] a) { sort(a, 0, a.length); }
	/** A heap sort: no more room, and equal numbers cannot be told apart. */
	public static void sort(long[] a, int from, int to) {
		range(a.length, from, to); var n = to - from; for (int i = n / 2 - 1; i >= 0; i--) down(a, from, i, n);
		for (int i = n - 1; i > 0; i--) { var v = a[from]; a[from] = a[from + i]; a[from + i] = v; down(a, from, 0, i); }
	}
	private static void down(long[] a, int from, int i, int n) { for (int c; (c = 2 * i + 1) < n; i = c) { if (c + 1 < n && a[from + c] < a[from + c + 1]) c++; if (!(a[from + i] < a[from + c])) return; var v = a[from + i]; a[from + i] = a[from + c]; a[from + c] = v; } }
	public static int binarySearch(long[] a, long key) { int low = 0, high = a.length - 1; while (low <= high) { var m = low + high >>> 1; var d = Long.compare(a[m], key); if (d < 0) low = m + 1; else if (d > 0) high = m - 1; else return m; } return -(low + 1); }
	public static void sort(float[] a) { sort(a, 0, a.length); }
	/** A heap sort: no more room, and equal numbers cannot be told apart. */
	public static void sort(float[] a, int from, int to) {
		range(a.length, from, to); var n = to - from; for (int i = n / 2 - 1; i >= 0; i--) down(a, from, i, n);
		for (int i = n - 1; i > 0; i--) { var v = a[from]; a[from] = a[from + i]; a[from + i] = v; down(a, from, 0, i); }
	}
	private static void down(float[] a, int from, int i, int n) { for (int c; (c = 2 * i + 1) < n; i = c) { if (c + 1 < n && Float.compare(a[from + c], a[from + c + 1]) < 0) c++; if (!(Float.compare(a[from + i], a[from + c]) < 0)) return; var v = a[from + i]; a[from + i] = a[from + c]; a[from + c] = v; } }
	public static int binarySearch(float[] a, float key) { int low = 0, high = a.length - 1; while (low <= high) { var m = low + high >>> 1; var d = Float.compare(a[m], key); if (d < 0) low = m + 1; else if (d > 0) high = m - 1; else return m; } return -(low + 1); }
	public static void sort(double[] a) { sort(a, 0, a.length); }
	/** A heap sort: no more room, and equal numbers cannot be told apart. */
	public static void sort(double[] a, int from, int to) {
		range(a.length, from, to); var n = to - from; for (int i = n / 2 - 1; i >= 0; i--) down(a, from, i, n);
		for (int i = n - 1; i > 0; i--) { var v = a[from]; a[from] = a[from + i]; a[from + i] = v; down(a, from, 0, i); }
	}
	private static void down(double[] a, int from, int i, int n) { for (int c; (c = 2 * i + 1) < n; i = c) { if (c + 1 < n && Double.compare(a[from + c], a[from + c + 1]) < 0) c++; if (!(Double.compare(a[from + i], a[from + c]) < 0)) return; var v = a[from + i]; a[from + i] = a[from + c]; a[from + c] = v; } }
	public static int binarySearch(double[] a, double key) { int low = 0, high = a.length - 1; while (low <= high) { var m = low + high >>> 1; var d = Double.compare(a[m], key); if (d < 0) low = m + 1; else if (d > 0) high = m - 1; else return m; } return -(low + 1); }
	public static void sort(Object[] a) { sort(a, null); }
	public static <T> void sort(T[] a, Comparator<? super T> by) { sort(a, 0, a.length, by); }
	public static void sort(Object[] a, int from, int to) { sort(a, from, to, null); }
	/** A merge sort: equal objects stay in their order, as Java promises. */
	public static <T> void sort(T[] a, int from, int to, Comparator<? super T> by) { range(a.length, from, to); if (to - from < 2) return; var b = new Object[to - from]; for (int i = from; i < to; i++) b[i - from] = a[i]; halves(b, new Object[b.length], 0, b.length, by); for (int i = from; i < to; i++) a[i] = TArrays.<T>as(b[i - from]); }
	@SuppressWarnings("unchecked") private static <T> T as(Object o) { return (T) o; }
	@SuppressWarnings("unchecked") private static <T> int order(Object a, Object b, Comparator<? super T> by) { return by == null ? ((Comparable<Object>) a).compareTo(b) : by.compare((T) a, (T) b); }
	private static <T> void halves(Object[] a, Object[] room, int from, int to, Comparator<? super T> by) {
		if (to - from < 7) { for (int i = from + 1; i < to; i++) { var v = a[i]; var k = i; while (k > from && order(a[k - 1], v, by) > 0) { a[k] = a[k - 1]; k--; } a[k] = v; } return; }
		var m = from + to >>> 1; halves(a, room, from, m, by); halves(a, room, m, to, by); if (order(a[m - 1], a[m], by) <= 0) return;
		System.arraycopy(a, from, room, from, m - from); for (int i = from, j = m, k = from; i < m; k++) a[k] = j < to && order(room[i], a[j], by) > 0 ? a[j++] : room[i++];
	}
	@SafeVarargs public static <T> List<T> asList(T... a) { return new TArrayView<>(a); }
}
