import java.util.function.*;
import java.util.function.Function;
import org.teavm.interop.*;

class Lambdas {
	record P(int x, long y) { int sum(int k) { return x * k + (int) y; } P plus(P o) { return new P(x + o.x, y + o.y); } static P of(int v) { return new P(v, v * 3L); } }
	interface Shape { long area(int scale); }
	interface Tri<A, B, C, R> { R apply(A a, B b, C c); }
	enum Op { ADD((a, b) -> a + b), SUB((a, b) -> a - b), MAX(Math::max), TWICE(Lambdas::twice); final IntBinaryOperator f; Op(IntBinaryOperator f) { this.f = f; } }
	static final IntUnaryOperator TRIPLE = v -> v * 3, CHAIN = TRIPLE_PLUS(7);
	static IntUnaryOperator TRIPLE_PLUS(int k) { return v -> v * 3 + k; }
	static int twice(int a, int b) { return a * 2 + b; }
	private static long secret(long v) { return v ^ 0x5555; }

	@Export(name = "nothing_captured") static int none(int a, int b) { IntBinaryOperator f = (x, y) -> x * 31 + y; return f.applyAsInt(a, b); }
	@Export(name = "numbers_captured") static long numbers(int a, long b, double c, float d, byte e) { LongSupplier s = () -> a + b * 3 + (long) c + (int) d + e; return s.getAsLong(); }
	@Export(name = "objects_captured") static long objects(int a, long b) { var p = new P(a, b); Shape s = k -> p.sum(k) + p.y(); return s.area(a) + s.area(3); }
	@Export(name = "chosen") static int chosen(int a, int b) { IntBinaryOperator f = a > b ? (x, y) -> x - y : a == b ? (x, y) -> x * y : Math::max; return f.applyAsInt(b, a); }
	@Export(name = "boxed") static int boxed(int a, int b) { Function<Integer, Integer> f = x -> x + b; BiFunction<Integer, Long, Double> g = (x, y) -> x * 0.5 + y; return f.apply(a) + (int) (double) g.apply(a, (long) b); }
	@Export(name = "composed") static int composed(int a) { IntUnaryOperator f = x -> x + 1, g = x -> x * 2; return f.andThen(g).applyAsInt(a) * 31 + f.compose(g).applyAsInt(a); }
	@Export(name = "composed_thrice") static int thrice(int a, int k) { IntUnaryOperator f = x -> x + k; IntUnaryOperator g = x -> f.applyAsInt(x) * 3; IntUnaryOperator h = x -> g.applyAsInt(x) ^ f.applyAsInt(k); return h.applyAsInt(a); }
	@Export(name = "composed_functions") static int functions(int a, int k) { Function<Integer, P> f = x -> new P(x, k); Function<P, Integer> g = p -> p.sum(k); return f.andThen(g).apply(a); }
	@Export(name = "predicates") static boolean predicates(int a, int b) { IntPredicate p = x -> x > b, q = x -> (x & 1) == 0; return p.and(q.negate()).or(x -> x == 7).test(a); }
	@Export(name = "static_reference") static long reference(long a) { LongUnaryOperator f = Lambdas::secret; return f.applyAsLong(a); }
	@Export(name = "bound_reference") static int bound(int a, long b) { IntUnaryOperator f = new P(a, b)::sum; return f.applyAsInt(5); }
	@Export(name = "unbound_reference") static long unbound(int a, int b) { BinaryOperator<P> f = P::plus; var r = f.apply(P.of(a), P.of(b)); ToLongFunction<P> y = P::y; return y.applyAsLong(r) + r.x(); }
	@Export(name = "constructor_reference") static long constructor(int a, long b) { Tri<Integer, Long, Integer, P> f = (x, y, z) -> new P(x + z, y); BiFunction<Integer, Long, P> g = P::new; return f.apply(a, b, 3).y() + g.apply(a, b).sum(2); }
	@Export(name = "lambda_from_lambda") static int nested(int a, int b) { IntFunction<IntUnaryOperator> add = x -> y -> x - y * b; return add.apply(a).applyAsInt(b); }
	@Export(name = "lambda_in_enum") static int operators(int a, int b) { var r = 0; for (var o : Op.values()) r = r * 31 + o.f.applyAsInt(a, b); return r; }
	@Export(name = "lambda_kept") static int kept(int a) { return TRIPLE.applyAsInt(a) + CHAIN.applyAsInt(a); }
	@Export(name = "suppliers") static long supplier(int a) { Supplier<P> s = () -> P.of(a); return s.get().plus(s.get()).y(); }
	@Export(name = "effects") static int effects(int a) { var r = 0; for (int i = 0; i < 5; i++) { int k = i; IntUnaryOperator f = x -> x * k + a; r += f.applyAsInt(i); } return r; }
	@Export(name = "widened") static double widened(int a, byte b) { IntToDoubleFunction f = x -> x; ToDoubleFunction<Byte> g = x -> x; IntToLongFunction h = Lambdas::secret; return f.applyAsDouble(a) + g.applyAsDouble(b) + h.applyAsLong(a); }
	@Export(name = "not_null") static int notNull(int a) { var p = java.util.Objects.requireNonNull(new P(a, 1), "text"); return java.util.Objects.requireNonNull(p, () -> "more").sum(2); }
	static <T, R> R with(T t, Function<? super T, ? extends R> f) { return f.apply(t); }
	@Export(name = "generic_method") static long generic(int a, long b) { return with(new P(a, b), p -> with(p.x(), x -> x * 2L) + with(p, P::y)); }
}
