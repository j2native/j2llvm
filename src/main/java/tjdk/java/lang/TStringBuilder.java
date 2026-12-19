package tjdk.java.lang;

import static j2llvm.rt.Here.*;

/** java.lang.StringBuilder. Its room is a string that nobody else sees, so the result is made with one copy. */
public final class TStringBuilder implements CharSequence, Comparable<TStringBuilder>, Appendable {
	private String room;
	private int n;

	public TStringBuilder() { this(16); }
	public TStringBuilder(int size) { if (size < 0) throw new NegativeArraySizeException(String.valueOf(size)); room = text(size); }
	public TStringBuilder(String s) { this(s.length() + 16); append(s); }
	public TStringBuilder(CharSequence s) { this(s.toString()); }

	private void fit(int size) { if (size < 0) throw new OutOfMemoryError("Required length exceeds implementation limit"); if (size <= room.length()) return; var r = text(Math.max(size, room.length() * 2 + 2)); TString.copy(room, 0, r, 0, n); room = r; }
	private void inside(int i) { if (i < 0 || i >= n) throw new StringIndexOutOfBoundsException("index " + i + ",length " + n); }
	private int end(int from, int to) { to = Math.min(to, n); if (from < 0 || from > to) throw new StringIndexOutOfBoundsException("start " + from + ", end " + to + ", length " + n); return to; }
	/** Makes place for k characters at i. */
	private void open(int i, int k) { if (i < 0 || i > n) throw new StringIndexOutOfBoundsException("offset " + i + ", length " + n); fit(n + k); TString.copy(room, i, room, i + k, n - i); n += k; }

	@Override public int length() { return n; }
	public int capacity() { return room.length(); }
	public void ensureCapacity(int size) { if (size > 0) fit(size); }
	public void trimToSize() { }
	@Override public boolean isEmpty() { return n == 0; }
	@Override public char charAt(int i) { inside(i); return TString.at(room, i); }
	public int codePointAt(int i) { inside(i); return toString().codePointAt(i); }
	@Override public String toString() { return TString.part(room, 0, n); }
	public String substring(int from) { return substring(from, n); }
	public String substring(int from, int to) { if (to > n) throw new StringIndexOutOfBoundsException("start " + from + ", end " + to + ", length " + n); end(from, to); return TString.part(room, from, to); }
	@Override public CharSequence subSequence(int from, int to) { return substring(from, to); }
	@Override public int compareTo(TStringBuilder o) { return toString().compareTo(o.toString()); }
	public int indexOf(String s) { return toString().indexOf(s); }
	public int indexOf(String s, int from) { return toString().indexOf(s, from); }
	public int lastIndexOf(String s) { return toString().lastIndexOf(s); }
	public int lastIndexOf(String s, int from) { return toString().lastIndexOf(s, from); }

	public TStringBuilder append(String s) { if (s == null) s = "null"; var k = s.length(); fit(n + k); TString.copy(s, 0, room, n, k); n += k; return this; }
	@Override public TStringBuilder append(char c) { fit(n + 1); TString.put(room, n++, c); return this; }
	@Override public TStringBuilder append(CharSequence s) { return append(String.valueOf(s)); }
	@Override public TStringBuilder append(CharSequence s, int from, int to) {
		var t = String.valueOf(s); if (from < 0 || from > to || to > t.length()) throw new IndexOutOfBoundsException("start " + from + ", end " + to + ", length " + t.length());
		fit(n + to - from); TString.copy(t, from, room, n, to - from); n += to - from; return this;
	}
	public TStringBuilder append(Object o) { return append(String.valueOf(o)); }
	public TStringBuilder append(StringBuffer o) { return append(String.valueOf((Object) o)); }
	public TStringBuilder append(int v) { return append(String.valueOf(v)); }
	public TStringBuilder append(long v) { return append(String.valueOf(v)); }
	public TStringBuilder append(boolean v) { return append(String.valueOf(v)); }
	public TStringBuilder append(float v) { return append(String.valueOf(v)); }
	public TStringBuilder append(double v) { return append(String.valueOf(v)); }
	public TStringBuilder append(char[] s) { return append(new String(s)); }
	public TStringBuilder append(char[] s, int from, int k) { return append(new String(s, from, k)); }
	public TStringBuilder appendCodePoint(int c) { return append(Character.toString(c)); }
	public TStringBuilder insert(int i, String s) { if (s == null) s = "null"; open(i, s.length()); TString.copy(s, 0, room, i, s.length()); return this; }
	public TStringBuilder insert(int i, char c) { open(i, 1); TString.put(room, i, c); return this; }
	public TStringBuilder insert(int i, CharSequence s) { return insert(i, String.valueOf(s)); }
	public TStringBuilder insert(int i, Object o) { return insert(i, String.valueOf(o)); }
	public TStringBuilder insert(int i, int v) { return insert(i, String.valueOf(v)); }
	public TStringBuilder insert(int i, long v) { return insert(i, String.valueOf(v)); }
	public TStringBuilder insert(int i, boolean v) { return insert(i, String.valueOf(v)); }
	public TStringBuilder insert(int i, char[] s) { return insert(i, new String(s)); }

	public TStringBuilder delete(int from, int to) { to = end(from, to); TString.copy(room, to, room, from, n - to); n -= to - from; return this; }
	public TStringBuilder deleteCharAt(int i) { inside(i); return delete(i, i + 1); }
	public TStringBuilder replace(int from, int to, String s) { to = end(from, to); var gone = to - from; if (s.length() > gone) open(to, s.length() - gone); else delete(from + s.length(), to); TString.copy(s, 0, room, from, s.length()); return this; }
	public void setCharAt(int i, char c) { inside(i); TString.put(room, i, c); }
	public void setLength(int size) { if (size < 0) throw new StringIndexOutOfBoundsException(size); fit(size); while (n < size) TString.put(room, n++, '\0'); n = size; }
	public TStringBuilder repeat(CharSequence s, int times) { if (times < 0) throw new IllegalArgumentException("count is negative: " + times); for (int i = 0; i < times; i++) append(s); return this; }
	public TStringBuilder repeat(int c, int times) { return repeat(Character.toString(c), times); }
	public TStringBuilder reverse() {
		for (int i = 0, k = n - 1; i < k; i++, k--) { var c = TString.at(room, i); TString.put(room, i, TString.at(room, k)); TString.put(room, k, c); }
		for (int i = 0; i + 1 < n; i++) { var c = TString.at(room, i); var d = TString.at(room, i + 1); if (Character.isLowSurrogate(c) && Character.isHighSurrogate(d)) { TString.put(room, i++, d); TString.put(room, i, c); } }          // a pair stays a pair
		return this;
	}
}
