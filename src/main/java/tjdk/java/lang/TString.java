package tjdk.java.lang;

import static j2llvm.rt.Here.*;

/**
 * java.lang.String for compiled programs: a class number, a length and UTF-16 units in one block, so that a literal is fixed data.
 * Everything down to regionMatches works without a heap; what follows makes new strings.
 */
public final class TString implements Comparable<String>, CharSequence {
	private String me() { return (String) (Object) this; }
	/** The unit at i, which is known to be inside. */
	static char at(String s, int i) { return address(s).add(8 + i * 2L).getChar(); }
	static void put(String s, int i, char c) { address(s).add(8 + i * 2L).putChar(c); }

	public int length() { return address(this).add(4).getInt(); }
	public boolean isEmpty() { return length() == 0; }
	public char charAt(int i) { if (i < 0 || i >= length()) throw new StringIndexOutOfBoundsException("Index " + i + " out of bounds for length " + length()); return at(me(), i); }
	public int codePointAt(int i) { var c = charAt(i); return Character.isHighSurrogate(c) && i + 1 < length() && Character.isLowSurrogate(at(me(), i + 1)) ? Character.toCodePoint(c, at(me(), i + 1)) : c; }
	@Override public boolean equals(Object o) { return o instanceof String s && same(me(), s); }
	static boolean same(String a, String b) {
		if (a == b) return true; if (a == null || b == null) return false;
		var n = a.length(); if (b.length() != n) return false;
		for (int i = 0; i < n; i++) if (at(a, i) != at(b, i)) return false;
		return true;
	}
	static int hash(String s) { return s == null ? 0 : s.hashCode(); }
	@Override public int hashCode() { var h = 0; for (int i = 0, n = length(); i < n; i++) h = 31 * h + at(me(), i); return h; }
	@Override public int compareTo(String o) {
		for (int i = 0, n = Math.min(length(), o.length()); i < n; i++) { var d = at(me(), i) - at(o, i); if (d != 0) return d; }
		return length() - o.length();
	}
	@Override public String toString() { return me(); }

	public int indexOf(int c) { return indexOf(c, 0); }
	public int indexOf(int c, int from) { return indexOf(c, from, length()); }
	public int indexOf(int c, int from, int to) {
		to = Math.min(to, length()); for (int i = Math.max(from, 0); i < to; i++) if (at(me(), i) == c || c >>> 16 != 0 && i + 1 < to && codePointAt(i) == c) return i;
		return -1;
	}
	public int lastIndexOf(int c) { return lastIndexOf(c, length() - 1); }
	public int lastIndexOf(int c, int from) { for (int i = Math.min(from, length() - 1); i >= 0; i--) if (at(me(), i) == c || c >>> 16 != 0 && codePointAt(i) == c) return i; return -1; }
	public int indexOf(String s) { return indexOf(s, 0); }
	public int indexOf(String s, int from) { for (int i = Math.max(from, 0), last = length() - s.length(); i <= last; i++) if (here(s, i)) return i; return s.isEmpty() ? length() : -1; }
	public int lastIndexOf(String s) { return lastIndexOf(s, length()); }
	public int lastIndexOf(String s, int from) { for (int i = Math.min(from, length() - s.length()); i >= 0; i--) if (here(s, i)) return i; return -1; }
	private boolean here(String s, int at) { for (int i = 0, n = s.length(); i < n; i++) if (at(me(), at + i) != at(s, i)) return false; return true; }
	public boolean contains(CharSequence s) { return indexOf(s.toString()) >= 0; }
	public boolean startsWith(String s) { return startsWith(s, 0); }
	public boolean startsWith(String s, int from) { return from >= 0 && from <= length() - s.length() && here(s, from); }
	public boolean endsWith(String s) { return startsWith(s, length() - s.length()); }
	public boolean contentEquals(CharSequence s) { return same(me(), s.toString()); }
	public boolean isBlank() { return first() == length(); }
	private int first() { var i = 0; while (i < length() && Character.isWhitespace(at(me(), i))) i++; return i; }
	private int last() { var n = length(); while (n > 0 && Character.isWhitespace(at(me(), n - 1))) n--; return n; }

	public boolean equalsIgnoreCase(String s) { return s != null && s.length() == length() && regionMatches(true, 0, s, 0, length()); }
	public int compareToIgnoreCase(String s) {
		for (int i = 0, k = 0; i < length() && k < s.length(); ) { int a = codePointAt(i), b = s.codePointAt(k), d = folded(a) - folded(b); if (d != 0) return d; i += Character.charCount(a); k += Character.charCount(b); }
		return length() - s.length();
	}
	private static int folded(int c) { return Character.toLowerCase(Character.toUpperCase(c)); }
	public boolean regionMatches(int at, String s, int from, int n) { return regionMatches(false, at, s, from, n); }
	public boolean regionMatches(boolean ignoreCase, int at, String s, int from, int n) {
		if (from < 0 || at < 0 || at > (long) length() - n || from > (long) s.length() - n) return false;
		for (int i = 0; i < n; i++) {
			int a = at(me(), at + i), b = at(s, from + i); if (a == b) continue; if (!ignoreCase) return false;
			if (Character.isSurrogate((char) a) && Character.isSurrogate((char) b)) { a = around(me(), at + i, at, at + n); b = around(s, from + i, from, from + n); }
			if (folded(a) != folded(b)) return false;
		}
		return true;
	}
	/** The code point that the unit at i belongs to, as far as it lies between the two ends. */
	private static int around(String s, int i, int from, int to) {
		var c = at(s, i); if (Character.isHighSurrogate(c) && i + 1 < to && Character.isLowSurrogate(at(s, i + 1))) return Character.toCodePoint(c, at(s, i + 1));
		return Character.isLowSurrogate(c) && i > from && Character.isHighSurrogate(at(s, i - 1)) ? Character.toCodePoint(at(s, i - 1), c) : c;
	}

	static String part(String s, int from, int to) { var r = text(to - from); copy(s, from, r, 0, to - from); return r; }
	static void copy(String from, int at, String to, int into, int n) { j2n.Address.moveMemoryBlock(address(from).add(8 + at * 2L), address(to).add(8 + into * 2L), n * 2); }
	public String substring(int from) { return substring(from, length()); }
	public String substring(int from, int to) {
		if (from < 0 || from > to || to > length()) throw new StringIndexOutOfBoundsException("begin " + from + ", end " + to + ", length " + length());
		return from == 0 && to == length() ? me() : part(me(), from, to);
	}
	@Override public CharSequence subSequence(int from, int to) { return substring(from, to); }
	public String strip() { var i = first(); return i == length() ? "" : substring(i, last()); }
	public String stripLeading() { return substring(first()); }
	public String stripTrailing() { return substring(0, last()); }
	public String trim() { int i = 0, n = length(); while (i < n && at(me(), i) <= ' ') i++; while (i < n && at(me(), n - 1) <= ' ') n--; return substring(i, n); }
	public String concat(String s) { if (s.isEmpty()) return me(); var r = text(length() + s.length()); copy(me(), 0, r, 0, length()); copy(s, 0, r, length(), s.length()); return r; }
	public String repeat(int n) {
		if (n < 0) throw new IllegalArgumentException("count is negative: " + n); if (n == 1) return me(); var k = length(); if (k == 0 || n == 0) return ""; if (n > Integer.MAX_VALUE / k) throw new OutOfMemoryError("Required length exceeds implementation limit");
		var r = text(k * n); for (int i = 0; i < n; i++) copy(me(), 0, r, i * k, k); return r;
	}
	public String replace(char a, char b) { if (a == b || indexOf(a) < 0) return me(); var r = part(me(), 0, length()); for (int i = 0; i < length(); i++) if (at(r, i) == a) put(r, i, b); return r; }
}
