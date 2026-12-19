import org.teavm.interop.*;

/** Where a copy could be taken too late or too early. */
class Aliasing {
	sealed interface S permits A, B { } record A(int v) implements S { } record B(A a, A b) implements S { }
	static long h(S s) { return switch (s) { case A a -> a.v(); case B(A a, A b) -> a.v() * 31L + b.v(); }; }
	static long three(S a, S b, S c) { return h(a) * 1009 + h(b) * 31 + h(c); }
	static S next(S s) { return switch (s) { case A a -> new B(a, new A(a.v() + 1)); case B b -> b.b(); }; }
	static S same(S s) { return s; }
	static long down(S s, int n) { if (n == 0) return h(s); s = next(s); var t = down(s, n - 1); return t * 3 + h(s); }

	@Export(name = "assigned_inside_a_call") static long inside(int a, int b) { S s = new A(a); return three(s, s = new A(b), s) + three(s, s = next(s), s = next(s)); }
	@Export(name = "swapped") static long swap(int a, int b) { S s = new A(a), t = new B(new A(b), new A(a)); for (int i = 0; i < 5; i++) { var k = s; s = t; t = k; if (i == b) s = next(s); } return h(s) * 31 + h(t); }
	@Export(name = "part_of_itself") static long part(int a, int b) { Object o = new B(new A(a), new A(b)); o = ((B) o).b(); S s = new B(new A(a), new A(b)); if (s instanceof B x) s = x.b(); return h((S) o) + h(s); }
	@Export(name = "parameter_assigned") static long recursive(int a) { return down(new A(a), a & 7); }
	@Export(name = "two_names") static long names(int a, int b) { S s, t; s = t = new A(a); t = new A(b); var u = s; s = next(s); return three(s, t, u); }
	@Export(name = "choice_on_the_stack") static long choice(int a, int b) { var x = new A(a); return three(a > b ? x : new B(x, x), b > 3 ? same(x) : next(x), switch (a & 3) { case 0 -> x; case 1 -> { S q = new B(x, new A(b)); q = next(q); yield q; } default -> same(new A(7)); }); }
	@Export(name = "carried_by_a_loop") static long loop(int a, int n) { S s = new A(a); S old = s; long r = 0; for (int i = 0; i < (n & 15); i++) { old = s; s = next(s); r = r * 7 + three(old, s, i % 3 == 0 ? old : s); } return r + h(old); }
}
