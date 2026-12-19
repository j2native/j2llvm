import j2n.*;

class Text {
	enum Color { RED, BLUE } record Named(String name, int v) { } record P(int x) { } record Any(Object o) { } // H3-string
	static final String WORD = "fixed";
	@Export(name = "a") static int length(int n) { return ("a" + n).length(); } // H3-string
	@Export(name = "b") static int kept(int n) { return new Named("x", n).name().length() + Color.RED.name().length(); }
	@Export(name = "c") static int cut(int n) { return WORD.substring(n).length(); } // H3-string
	@Export(name = "d") static int shown(int n) { return new P(n).toString().length(); }
	@Export(name = "e") static int chosen(int n) { return switch (n > 3 ? "big" : "small") { case "big" -> 1; default -> 2; }; }
	@Export(name = "f") static int built(int n) { return new StringBuilder().append(n).length(); } // H3-string
	@Export(name = "g") static boolean equal(int n) { return "a".equals(n > 3 ? "a" : "b"); }
	@Export(name = "h") static int number(int n) { return String.valueOf(n).length(); } // H2-library
	@Export(name = "i") static int object(int n) { return new Any(WORD).hashCode(); } // H3-string
	@Export(name = "j") static int joined(int n) { String s = WORD; if (n > 3) s = s + n; return s.length(); } // H3-string
	@Export(name = "k") static int again(int n) { return WORD.concat("x").strip().substring(1).length(); } // H3-string
}
