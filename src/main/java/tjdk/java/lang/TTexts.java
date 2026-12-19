package tjdk.java.lang;

import static j2llvm.rt.Here.*;

/** The longer methods of String. */
final class TTexts {
	static String replace(String s, String what, String with) {
		var n = what.length(); var r = new StringBuilder(); int from = 0, at;
		if (n == 0) { for (int i = 0; i < s.length(); i++) r.append(with).append(s.charAt(i)); return r.append(with).toString(); }
		if (!s.contains(what)) return s; while ((at = s.indexOf(what, from)) >= 0) { r.append(s, from, at).append(with); from = at + n; } return r.append(s, from, s.length()).toString();
	}

	/** Splits at a plain text. What would be a regular expression is refused, for there is none here. */
	static String[] split(String s, String by, int limit) {
		by = plain(by); var n = s.length(); var k = by.length(); var r = new String[8]; int count = 0, from = 0, at;
		while ((limit <= 0 || count < limit - 1) && (at = next(s, by, from)) >= 0) { if (count == r.length) r = more(r, count * 2); r[count++] = s.substring(from, at); from = at + k; }
		if (count == 0) return new String[] { s }; if (count == r.length) r = more(r, count + 1); r[count++] = s.substring(from);
		if (limit == 0) while (count > 0 && r[count - 1].isEmpty()) count--;
		return more(r, count);
	}
	/** Where the text is cut next. An empty separator cuts between all characters, but not before the first. */
	private static int next(String s, String by, int from) { if (!by.isEmpty()) return s.indexOf(by, from); return from + 1 < s.length() ? from + 1 : from < s.length() ? s.length() : -1; }
	private static String[] more(String[] all, int n) { var r = new String[n]; for (int i = 0; i < n && i < all.length; i++) r[i] = all[i]; return r; }
	private static String plain(String by) {
		var r = new StringBuilder(); for (int i = 0; i < by.length(); i++) {
			var c = by.charAt(i);
			if (c == '\\' && i + 1 < by.length() && !Character.isLetterOrDigit(by.charAt(i + 1))) r.append(by.charAt(++i)); else if ("\\.[]{}()*+-?^$|".indexOf(c) < 0 || c == '-' || c == ']' || c == '}') r.append(c);
			else throw new UnsupportedOperationException("String.split with the regular expression " + by);
		}
		return r.toString();
	}

	static String cased(String s, boolean upper) {
		var i = 0; var n = s.length(); while (i < n) { var c = s.codePointAt(i); if (changes(c, upper)) break; i += Character.charCount(c); } if (i == n) return s;
		var r = new StringBuilder(n + 4).append(s, 0, i);
		while (i < n) {
			var c = s.codePointAt(i); var more = c < 128 ? null : TCases.special(c, upper);
			if (c == 0x3A3 && !upper && ends(s, i)) r.append('\u03C2'); else if (more != null) r.append(more); else r.appendCodePoint(upper ? Character.toUpperCase(c) : Character.toLowerCase(c));
			i += Character.charCount(c);
		}
		return r.toString();
	}
	private static boolean changes(int c, boolean upper) { return c < 128 ? upper ? c >= 'a' && c <= 'z' : c >= 'A' && c <= 'Z' : TCases.special(c, upper) != null || (upper ? Character.toUpperCase(c) : Character.toLowerCase(c)) != c; }
	/** A sigma at the end of a word has a form of its own. */
	private static boolean ends(String s, int i) { return i > 0 && Character.isLetter(s.codePointAt(i > 1 && Character.isLowSurrogate(s.charAt(i - 1)) ? i - 2 : i - 1)) && (i + 1 == s.length() || !Character.isLetter(s.codePointAt(i + 1))); }
}
