import j2n.*;

/** A critical call must not come back into Java, and a function that is known only by its address may be Java. */
class Critical {
	static abstract class Each extends Function { abstract int take(int n); }
	interface Step { int of(int n); }
	record Outside(Address f) implements Step { public int of(int n) { return deep(f, n); } }
	record Plus(int k) implements Step { public int of(int n) { return n + k; } }
	static int deep(Address f, int n) { return n > 5 ? 0 : ((Each) (Object) f).take(n); } // N5-critical
	static int other(Address f, int n) { return ((Each) (Object) f).take(n) + 1; }
	@Export(name = "a", critical = true) static int itself(Address f) { return ((Each) (Object) f).take(1); } // N5-critical
	@Export(name = "b", critical = true) static int far(Address f, int n) { Step s = n > 3 ? new Outside(f) : new Plus(n); return s.of(n); }
	@Export(name = "c") static int allowed(Address f) { return other(f, 2); }
	@Export(name = "d", critical = false) static int said(Address f) { return other(f, 3); }
	@Export(name = "e", critical = true) static int none(int n) { Step s = new Plus(n); return s.of(n); }
}
