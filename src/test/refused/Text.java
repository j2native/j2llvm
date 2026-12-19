import org.teavm.interop.*;

class Text {
	enum Color { RED, BLUE } record Named(String name, int v) { } record P(int x) { } // H3-string
	@Export(name = "a") static int length(int n) { return ("a" + n).length(); } // H3-string
	@Export(name = "b") static int kept(int n) { return new Named("x", n).v(); }
	@Export(name = "c") static int name(int n) { return Color.RED.name().length(); } // H3-string
	@Export(name = "d") static int shown(int n) { return new P(n).toString().length(); } // H3-string
	@Export(name = "e") static int chosen(int n) { return switch (n > 3 ? "big" : "small") { case "big" -> 1; default -> 2; }; } // H3-string
	@Export(name = "f") static int built(int n) { return new StringBuilder().append(n).length(); } // H3-string
	@Export(name = "g") static boolean equal(int n) { return "a".equals(n > 3 ? "a" : "b"); } // H3-string
}
