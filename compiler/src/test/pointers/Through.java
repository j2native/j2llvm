import j2n.*;

/** C functions called by their address. Only natively: on the JVM an Address is no object of these classes. */
class Through {
	record Both(ByteFn first, ShortFn second) { }

	@Export(name = "all") static long all(Address f, byte a, short b, char c, boolean d, int e, long g, float h, double i, Address j) { return ((AllFn) (Object) f).call(a, b, c, d, e, g, h, i, j); }
	@Export(name = "more") static long more(Address fn, long a, int b, long c, long d, long e, long f, long g, byte h, short i, char j, boolean k, byte l, int m, short n, long o, byte p) { return ((MoreFn) (Object) fn).call(a, b, c, d, e, f, g, h, i, j, k, l, m, n, o, p) + p; }
	@Export(name = "a_byte") static int one(Address f, int v) { return ((ByteFn) (Object) f).call(v); }
	@Export(name = "a_short") static int two(Address f, int v) { return ((ShortFn) (Object) f).call(v); }
	@Export(name = "a_char") static int three(Address f, int v) { return ((CharFn) (Object) f).call(v); }
	@Export(name = "a_boolean") static int four(Address f, int v) { return ((BooleanFn) (Object) f).call(v) ? 1 : 0; }
	@Export(name = "a_double") static double five(Address f, double v, float w) { return ((DoubleFn) (Object) f).call(v, w); }
	@Export(name = "nothing") static void six(Address f, Address p, int v) { ((VoidFn) (Object) f).call(p, v); }
	@Export(name = "an_address") static Address seven(Address f, Address p) { return ((AddressFn) (Object) f).call(p).add(1); }
	@Export(name = "in_a_record") static int eight(Address f, Address g, int v) { var b = new Both((ByteFn) (Object) f, (ShortFn) (Object) g); return pick(b, v) * 3; }
	static int pick(Both b, int v) { return v > 0 ? b.first().call(v) : b.second().call(v); }
	@Export(name = "chosen") static int nine(Address f, Address g, int n) { var r = 0; for (int i = 0; i < n; i++) { var h = (ByteFn) (Object) f; if (i % 3 == 0) h = (ByteFn) (Object) g; r = r * 31 + h.call(i); } return r; }
	@Export(name = "missing") static int missing() { return ((ByteFn) (Object) Address.fromLong(0)).call(1); }
}
