import org.teavm.interop.*;

class Exports {
	record P(int x) { }
	@Export(name = "a") static int object(P p) { return p.x(); } // N2-export
	@Export(name = "b") static String text(int n) { return "x"; } // N2-export
	@Export(name = "c") int method(int n) { return n; } // N2-export
	@Export(name = "d") static int once(int n) { return n; }
	@Export(name = "d") static int twice(int n) { return n; } // N2-export
}
