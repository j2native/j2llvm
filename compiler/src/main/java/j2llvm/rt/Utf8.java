package j2llvm.rt;

import j2n.Address;

/** C's texts and Java's. Bytes that are not UTF-8 become \uFFFD, as many of them as the JDK makes. */
final class Utf8 {
	/** The character at p, of which n bytes are left, and in the upper half how many bytes it takes. */
	static long at(Address p, int n) {
		int a = p.getByte() & 0xFF; if (a < 0x80) return 1L << 32 | a; var size = a < 0xC2 || a > 0xF4 ? 1 : a < 0xE0 ? 2 : a < 0xF0 ? 3 : 4; if (size == 1) return 1L << 32 | 0xFFFD;
		var c = a & 0x7F >> size;
		for (int i = 1; i < size; i++) {
			if (i == n) return (long) n << 32 | 0xFFFD; int b = p.add(i).getByte() & 0xFF;
			if ((b & 0xC0) != 0x80 || i == 1 && (a == 0xE0 && b < 0xA0 || a == 0xF0 && b < 0x90 || a == 0xF4 && b > 0x8F)) return (long) i << 32 | 0xFFFD; c = c << 6 | b & 63;
		}
		return (long) size << 32 | (c >= 0xD800 && c < 0xE000 ? 0xFFFD : c);
	}
	private static int length(Address p) { var n = 0; while (p.add(n).getByte() != 0) n++; return n; }
	/** A text that ends with 0. */
	static String text(Address p) {
		int n = length(p), units = 0; for (int i = 0; i < n; ) { var c = at(p.add(i), n - i); i += (int) (c >> 32); units += (int) c > 0xFFFF ? 2 : 1; }
		var s = Here.text(units); var to = Here.address(s).add(8);
		for (int i = 0; i < n; ) { var c = at(p.add(i), n - i); i += (int) (c >> 32); var v = (int) c; if (v > 0xFFFF) { to.putChar((char) (0xD7C0 + (v >> 10))); to = to.add(2); v = 0xDC00 + (v & 0x3FF); } to.putChar((char) v); to = to.add(2); }
		return s;
	}
	/** The place in a C text after this beginning, or 0 when it begins with something else. */
	static Address after(Address p, String s) {
		for (int i = 0; i < s.length(); ) { if (p.getByte() == 0) return Address.fromLong(0); var c = at(p, 4); if ((int) c != s.codePointAt(i)) return Address.fromLong(0); i += (int) c > 0xFFFF ? 2 : 1; p = p.add((int) (c >> 32)); }
		return p;
	}
	/** Writes one character and gives the number of its bytes. */
	static int put(Address p, int c) {
		if (c < 0x80) { p.putByte((byte) c); return 1; } var n = c < 0x800 ? 2 : c < 0x10000 ? 3 : 4;
		for (int i = n - 1; i > 0; i--) { p.add(i).putByte((byte) (0x80 | c & 63)); c >>= 6; } p.putByte((byte) (0xF00 >> n | c)); return n;
	}
	/** The character at a place in a string; half of one is a question mark, as the JDK writes it. */
	static int code(String s, int i) { int c = s.charAt(i); return !Character.isSurrogate((char) c) ? c : Character.isHighSurrogate((char) c) && i + 1 < s.length() && Character.isLowSurrogate(s.charAt(i + 1)) ? Character.toCodePoint((char) c, s.charAt(i + 1)) : '?'; }
	/** A string as C wants it, with a 0 at its end. */
	static Address bytes(String s) { var p = Heap.take(s.length() * 3L + 1 + 7 & ~7L); var n = 0; for (int i = 0; i < s.length(); i++) { var c = code(s, i); if (c > 0xFFFF) i++; n += put(p.add(n), c); } return p; }
}
