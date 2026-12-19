import org.teavm.interop.*;

/** Classes that stand for C functions, and what they cannot do. */
class Pointing {
	record P(int x) { }
	static abstract class Plain extends Function { abstract int call(int n); int twice(int n) { return call(n) * 2; } static int none(int n) { return n; } }
	static abstract class Objects_ extends Function { abstract int call(P p); abstract P made(int n); abstract String text(); }
	static class Made extends Plain { int call(int n) { return n; } }
	@Export(name = "a") static int fine(Address f) { return ((Plain) (Object) f).call(1); }
	@Export(name = "b") static int object(Address f) { return ((Objects_) (Object) f).call(new P(1)); } // N4-function
	@Export(name = "c") static int result(Address f) { return ((Objects_) (Object) f).made(1).x(); } // N4-function
	@Export(name = "d") static int text(Address f) { ((Objects_) (Object) f).text(); return 1; } // N4-function
	@Export(name = "e") static int body(Address f) { return ((Plain) (Object) f).twice(1); } // N4-function
	@Export(name = "f") static int inside(int n) { return Plain.none(n); } // N4-function
	@Export(name = "g") static int made(int n) { return new Made().call(n); } // N4-function
	@Export(name = "h") static int back(int n) { return Function.get(Plain.class, Pointing.class, "fine") == null ? 1 : 0; } // U1-unsupported
}
