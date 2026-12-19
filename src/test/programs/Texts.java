import j2n.*;

/** Strings without a heap: what stands in the program can be kept, passed, read and compared. */
class Texts {
	enum Color { RED, GREEN { @Override public String toString() { return "grass"; } }, BLUE; final String hex; Color() { hex = HEX[ordinal()]; } static final String NONE = "none"; } 
	static final String[] HEX = { "ff0000", "00ff00", "0000ff" }, WORDS = { "", "a", "bin", "\\bin", "Windows", "wINDOWS", "stra\u00dfe", "\u0130I\u0131i", "\ud801\udc00\ud801\udc28", "\u03a3\u03c3\u03c2", "  padded\t", "\u2003wide\u3000", "0123456789", null, "x\0y", "abcabcab" };
	static final String EMPTY = "", SAME = "bin", BUILT = new StringBuilder("b").append("in").toString();
	record Named(String name, int v) { } sealed interface Sign permits Word, Number { } record Word(String s) implements Sign { } record Number(int n) implements Sign { }
	static class Cursor { String s = "start"; int at; char next() { return s.charAt(at++ % s.length()); } }

	static String word(int i) { return WORDS[(i & 0x7FFFFFFF) % WORDS.length]; }
	static String some(int i) { var s = word(i); return s == null ? "null" : s; }
	@Export(name = "read") static long read(int i) { var s = some(i); long h = s.length(); for (int k = 0; k < s.length(); k++) h = h * 31 + s.charAt(k); return h * 2 + (s.isEmpty() ? 1 : 0); }
	@Export(name = "compared") static long compared(int i, int k) {
		String a = some(i), b = some(k); return a.compareTo(b) * 1000L + (a.equals(b) ? 1 : 0) + (a == b ? 2 : 0) + (a.equalsIgnoreCase(b) ? 4 : 0) + (a.startsWith(b) ? 8 : 0) + (a.endsWith(b) ? 16 : 0) + (a.contains(b) ? 32 : 0) + (a.equals(word(k)) ? 64 : 0) + Integer.signum(a.compareToIgnoreCase(b)) * 128;
	}
	@Export(name = "found") static long found(int i, int k, int from) { String a = some(i), b = some(k); from %= 20; return a.indexOf(b) + 31L * a.lastIndexOf(b) + 961L * a.indexOf(b, from) + 29791L * a.lastIndexOf(b, from) + 77777L * a.indexOf('b', from) + 999999L * a.lastIndexOf('i', from) + 7654321L * a.indexOf(0x10400); }
	@Export(name = "regions") static int regions(int i, int k, int a, int b, int n) { return (some(i).regionMatches(a % 4, some(k), b % 4, n % 5) ? 1 : 0) + (some(i).regionMatches(true, a % 4, some(k), b % 4, n % 5) ? 2 : 0); }
	@Export(name = "hashed") static int hashed(int i) { return some(i).hashCode() * 31 + new Named(word(i), i).hashCode() + (some(i).isBlank() ? 1 : 0); }
	@Export(name = "records") static boolean records(int i, int k) { return new Named(word(i), 1).equals(new Named(word(k), 1)); }
	@Export(name = "switched") static int switched(int i) { return switch (some(i)) { case "bin" -> 1; case "Windows", "wINDOWS" -> 2; case "" -> 3; case "null" -> 4; default -> 5; }; }
	@Export(name = "chosen") static int chosen(int a, int b) { var s = a > b ? "greater" : a < b ? "less" : "equal"; var t = s; if (a == 7) t = null; return t == null ? -1 : t.length() * 10 + t.charAt(0); }
	@Export(name = "same_place") static int place(int i) { var s = "bin"; return (s == SAME ? 1 : 0) + (s == BUILT ? 2 : 0) + (s == WORDS[2] ? 4 : 0) + (BUILT.equals(SAME) ? 8 : 0) + (EMPTY == "" ? 16 : 0); }
	@Export(name = "names") static long names(int i) { var c = Color.values()[(i & 0x7FFFFFFF) % 3]; return c.name().hashCode() + 31L * c.toString().hashCode() + 961L * c.hex.hashCode() + Color.NONE.length(); }
	@Export(name = "in_a_sealed_type") static int sign(int i) { Sign s = i > 0 ? new Word(some(i)) : new Number(i); return switch (s) { case Word(var w) when w.length() > 3 -> w.charAt(3); case Word w -> w.s().length(); case Number(var n) -> n; }; }
	@Export(name = "in_a_changing_object") static int cursor(int i) { var c = new Cursor(); var r = 0; for (int k = 0; k < 7; k++) { r = r * 31 + c.next(); if (k == (i & 7)) c.s = "changed"; } return r; }
	@Export(name = "to_memory") static void memory(Address p, int i) { var s = some(i); for (int k = 0; k < s.length(); k++) p.add(k * 2).putChar(s.charAt(k)); p.add(s.length() * 2).putChar('\0'); }
	@Export(name = "every_character") static long every(int i) {
		long h = 0; if (i != 7) return 0;
		for (int c = 0; c < 0x110000; c++) h = h * 31 + Character.toUpperCase(c) * 5L + Character.toLowerCase(c) * 3L + (Character.isWhitespace(c) ? 1 : 0) + (Character.isDigit(c) ? 2 : 0) + (Character.isLetter(c) ? 4 : 0) + (Character.isUpperCase(c) ? 8 : 0) + (Character.isLowerCase(c) ? 16 : 0) + Character.digit(c, 10) * 32 + Character.digit(c, 36) * 1024;
		return h;
	}
}
