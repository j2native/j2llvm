package calc;

import calc.Calc.*;

/** From text to a tree: sums of products of single things. */
final class Reader {
	static final class Wrong extends RuntimeException { final int at; Wrong(String what, int at) { super(what); this.at = at; } }

	private final String text; private int at;
	Reader(String text) { this.text = text; }

	Expr all() { var e = sum(); if (next() != 0) throw new Wrong("this is not expected here", at); return e; }
	/** The next character that is not a space, 0 at the end. */
	private char next() { while (at < text.length() && text.charAt(at) == ' ') at++; return at < text.length() ? text.charAt(at) : 0; }
	private Expr sum() { var e = product(); for (char c; (c = next()) == '+' || c == '-'; ) { at++; e = new Two(c, e, product()); } return e; }
	private Expr product() { var e = single(); for (char c; (c = next()) == '*' || c == '/' || c == '%'; ) { at++; e = new Two(c, e, single()); } return e; }
	private Expr single() {
		var c = next(); var from = at;
		if (c == '-') { at++; return new Minus(single()); }
		if (c == '(') { at++; var e = sum(); if (next() != ')') throw new Wrong("a ) is missing", at); at++; return e; }
		while (at < text.length() && Character.isLetterOrDigit(text.charAt(at))) at++; if (at == from) throw new Wrong(c == 0 ? "something is missing" : "a number or a name is expected", from);
		var word = text.substring(from, at); if (!Character.isDigit(word.charAt(0))) return new Name(word);
		try { return new Num(Long.parseLong(word)); } catch (NumberFormatException e) { throw new Wrong("not a number, or too large", from); }
	}
}
