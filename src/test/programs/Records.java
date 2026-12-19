import org.teavm.interop.*;

class Records {
	record P(int x, int y) { P { if (x == 12345678) throw new IllegalArgumentException("no such point " + x); } P(int v) { this(v, -v); } static final P ZERO = new P(0, 0), ONE = new P(1); P swap() { return new P(y, x); } P withX(int v) { return new P(v, y); } }
	record Line(P from, P to) { long size() { return Math.abs((long) to.x - from.x) + Math.abs((long) to.y - from.y); } Line turn() { return new Line(to, from); } }
	record Mixed(byte b, short s, char c, boolean z, long l, float f, double d) { }
	record Pair<A, B>(A a, B b) { <C> Pair<C, B> first(C c) { return new Pair<>(c, b); } }
	sealed interface Maybe<T> permits Some, None { default T or(T other) { return switch (this) { case Some<T>(var v) -> v; case None<T> n -> other; }; } }
	record Some<T>(T value) implements Maybe<T> { }
	record None<T>() implements Maybe<T> { }
	record Big(long a, long b, long c, long d, long e, long f, long g, long h, Line l, Line m, Line n, Line o, Line p, Line q, Line r) { }
	record Empty() { }

	@Export(name = "parts") static long parts(int x, int y) { var l = new Line(new P(x, y), new P(y).withX(3)); return l.size() + l.turn().from().swap().x(); }
	@Export(name = "kept") static int kept(int v) { return P.ONE.y() + P.ZERO.withX(v).x(); }
	@Export(name = "equal") static int equal(int a, int b) { var p = new P(a, b); var q = new P(b, a); return (p.equals(q) ? 1 : 0) + (p.equals(q.swap()) ? 2 : 0) + (new Line(p, q).equals(new Line(q.swap(), p.swap())) ? 4 : 0) + (p.equals(P.ZERO) ? 8 : 0); }
	@Export(name = "hash") static int hash(int a, int b) { return new Line(new P(a, b), new P(b)).hashCode(); }
	@Export(name = "every_number") static int every(byte b, short s, char c, boolean z, long l, float f, double d) { var m = new Mixed(b, s, c, z, l, f, d); var n = new Mixed(b, s, c, z, l, f, d); return m.hashCode() * 2 + (m.equals(n) ? 1 : 0); }
	@Export(name = "equal_floats") static int floats(float f, float g, double d, double e) { record F(float f, double d) { } return (new F(f, d).equals(new F(g, e)) ? 1 : 0) + (new F(f, 1).equals(new F(g, 1)) ? 2 : 0) + (new F(0f, 0d).equals(new F(-0f, 0d)) ? 4 : 0) + (new F(Float.NaN, d - d).equals(new F(Float.NaN, d - d)) ? 8 : 0); }
	@Export(name = "every_nan_is_equal") static boolean nans(int a, long b) { record F(float f, double d) { } return new F(Float.intBitsToFloat(0x7FC00000 | a), Double.longBitsToDouble(0x7FF8000000000000L | b)).equals(new F(Float.NaN, Double.NaN)); }
	@Export(name = "generic") static long generic(int a, long b) { var p = new Pair<>(a, b); var q = p.first(new P(a, 7)); return p.a() + p.b() + q.a().swap().x() + q.b() + q.hashCode() + (q.equals(new Pair<>(new P(a, 7), b)) ? 1 : 0); }
	@Export(name = "generic_sealed") static long maybe(int a, long b) { Maybe<P> m = a > 0 ? new Some<>(new P(a)) : new None<>(); Maybe<Long> n = b > 0 ? new Some<>(b) : new None<>(); return m.or(P.ONE).x() + n.or(9L); }
	@Export(name = "larger_than_a_register_file") static long big(int a, long b) { Big x = make(a, b); var y = a > 3 ? x : make(a + 1, b); return y.l.size() + y.r.turn().size() + y.h + (y.equals(x) ? 1 : 0); }
	static Big make(int a, long b) { var l = new Line(new P(a), new P(a, 5)); return new Big(b, b + 1, b + 2, b, b, a, a, b * a, l, l.turn(), l, l, l, l, new Line(l.to(), P.ONE)); }
	@Export(name = "empty") static boolean empty(int a) { Object o = a > 0 ? new Empty() : new P(a); return o.equals(new Empty()) && new Empty().hashCode() == 0; }
}
