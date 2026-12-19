import j2n.*;

/** Each of these ends in an exception on the JVM; the native program must stop at the same line with the same exception. */
class Stops {
	sealed interface S permits A, B { } record A(int v) implements S { A { if (v < 0) throw new IllegalArgumentException("negative: " + v); } } record B(int v) implements S { }
	static class Own extends RuntimeException { Own(String text, int code) { super(text); } }
	static class Late { A first; int n; }
	static final int[] TABLE = { 1, 2, 3 };
	static native int nowhere(int n);
	static int zero() { return TABLE[0] - 1; }
	static S some(int n) { return n == 0 ? new A(1) : new B(2); }
	static RuntimeException failure(int n) { return new IllegalStateException("made elsewhere"); }

	@Export(name = "divide") static int divide() { return 10 / zero(); }
	@Export(name = "divide_long") static int divideLong() { return (int) (10L / zero()); }
	@Export(name = "remainder") static int remainder() { return 10 % zero(); }
	@Export(name = "index") static int index() { return TABLE[zero() + 3]; }
	@Export(name = "index_below") static int below() { return TABLE[zero() - 1]; }
	@Export(name = "cast") static int cast() { return ((B) some(zero())).v(); }
	@Export(name = "thrown") static int thrown() { if (zero() == 0) throw new IllegalStateException("a plain message"); return 1; }
	@Export(name = "own_exception") static int own() { if (zero() == 0) throw new Own("my own", 3); return 1; }
	@Export(name = "in_a_constructor") static int constructor() { return new A(zero() - 5).v(); }
	@Export(name = "exact") static int exact() { return Math.addExact(Integer.MAX_VALUE, zero() + 1); }
	@Export(name = "not_set") static int late() { var l = new Late(); l.n = zero(); return l.first.v(); }
	@Export(name = "made_elsewhere") static int elsewhere() { if (zero() == 0) throw failure(1); return 1; }
	@Export(name = "through_finally") static int through() { var r = 0; try { r = 5 / zero(); } finally { r++; } return r; }
	@Export(name = "null_table") static int nothing() { int[] t = null; if (zero() > 0) t = TABLE; return t[0]; }
	@Export(name = "null_length") static int length() { int[] t = null; if (zero() > 0) t = TABLE; return t.length; }
	@Export(name = "null_text") static int text() { String s = null; if (zero() > 0) s = "some"; return s.length(); }
	@Export(name = "null_text_compared") static int compared() { String s = null; if (zero() > 0) s = "some"; return s.equals("some") ? 1 : 2; }
	@Export(name = "outside_a_text") static int outside() { return "abc".charAt(zero() + 3); }
	@Export(name = "fine") static int fine() { return 42 + zero(); }
}
