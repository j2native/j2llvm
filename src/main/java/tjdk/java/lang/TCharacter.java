package tjdk.java.lang;

import j2llvm.rt.Here;

/** What java.lang.Character needs the Unicode tables for. Its other methods come from the JDK's own class file. */
public final class TCharacter implements Comparable<Character> {
	private final char value;
	private TCharacter(char value) { this.value = value; }

	public static Character valueOf(char c) { return c < 128 ? (Character) Here.small(c) : (Character) (Object) new TCharacter(c); }
	public char charValue() { return value; }
	@Override public boolean equals(Object o) { return o instanceof Character c && c.charValue() == value; }
	@Override public int hashCode() { return value; }
	@Override public int compareTo(Character o) { return value - o.charValue(); }
	@Override public String toString() { return toString(value); }
	public static String toString(char c) { var s = Here.text(1); TString.put(s, 0, c); return s; }
	public static String toString(int c) { if (c >>> 16 == 0) return toString((char) c); if (c >>> 16 > 16) throw new IllegalArgumentException("Not a valid Unicode code point: 0x" + Integer.toHexString(c).toUpperCase()); var s = Here.text(2); TString.put(s, 0, Character.highSurrogate(c)); TString.put(s, 1, Character.lowSurrogate(c)); return s; }
	public static char[] toChars(int c) { return toString(c).toCharArray(); }

	public static boolean isWhitespace(char c) { return isWhitespace((int) c); }
	public static boolean isWhitespace(int c) { return c < 128 ? c == ' ' || c >= 9 && c <= 13 || c >= 28 && c <= 31 : TTables.in(TTables.SPACE, c); }
	public static boolean isDigit(char c) { return isDigit((int) c); }
	public static boolean isDigit(int c) { return c < 128 ? c >= '0' && c <= '9' : TTables.in(TTables.DIGIT, c); }
	public static boolean isLetter(char c) { return isLetter((int) c); }
	public static boolean isLetter(int c) { return c < 128 ? (c | 32) >= 'a' && (c | 32) <= 'z' : TTables.in(TTables.LETTER, c); }
	public static boolean isLetterOrDigit(char c) { return isLetterOrDigit((int) c); }
	public static boolean isLetterOrDigit(int c) { return isLetter(c) || isDigit(c); }
	public static boolean isUpperCase(char c) { return isUpperCase((int) c); }
	public static boolean isUpperCase(int c) { return c < 128 ? c >= 'A' && c <= 'Z' : TTables.in(TTables.UPPER, c); }
	public static boolean isLowerCase(char c) { return isLowerCase((int) c); }
	public static boolean isLowerCase(int c) { return c < 128 ? c >= 'a' && c <= 'z' : TTables.in(TTables.LOWER, c); }
	public static char toUpperCase(char c) { return (char) toUpperCase((int) c); }
	public static int toUpperCase(int c) { return c < 128 ? c >= 'a' && c <= 'z' ? c - 32 : c : TTables.moved(TTables.TO_UPPER, c); }
	public static char toLowerCase(char c) { return (char) toLowerCase((int) c); }
	public static int toLowerCase(int c) { return c < 128 ? c >= 'A' && c <= 'Z' ? c + 32 : c : TTables.moved(TTables.TO_LOWER, c); }
	public static int digit(char c, int radix) { return digit((int) c, radix); }
	public static int digit(int c, int radix) {
		if (radix < 2 || radix > 36) return -1; var wide = c >= 0xFF21 && c <= 0xFF3A || c >= 0xFF41 && c <= 0xFF5A ? c - 0xFEE0 : c;          // the fullwidth letters count as well
		var v = c >= '0' && c <= '9' ? c - '0' : wide < 128 && isLetter(wide) ? (wide | 32) - 'a' + 10 : c >= 128 && isDigit(c) ? TTables.value(c) : -1; return v < radix ? v : -1;
	}
}
