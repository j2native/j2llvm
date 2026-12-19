import org.teavm.interop.*;

/** Objects that change: allowed while each lives under one name. */
class Changing {
	record P(int x, long y) { }
	static class Sum { int n; long total; double last = 1.5; P top = new P(0, 0); void add(long v) { n++; total += v; last = last * 0.5 + v; if (v > top.y()) top = new P(n, v); } long mean() { return n == 0 ? 0 : total / n; } Sum() { } Sum(int n) { this.n = n; } }
	static final class Hash { private long h = 0xcbf29ce484222325L; void put(long v) { for (int i = 0; i < 8; i++) { h ^= v >>> i * 8 & 0xFF; h *= 0x100000001b3L; } } }
	static class Both { final Sum sum = new Sum(3); final Hash hash = new Hash(); int calls; void put(long v) { calls++; sum.add(v); hash.put(v); } }
	static class Cursor { int at; long sum; Address from; int next() { return from.add(at++ & 1023).getByte(); } int last() { return from.add(--at & 1023).getByte(); } long added(int v) { return sum += v; } long taken(int v) { return sum -= added(v) * at++; } }
static int twice(Cursor c) { return c.next() * 31 + c.at++ * 7 + ++c.at; }
static void fill(Sum s, int n, long k) { for (int i = 0; i < n; i++) s.add(k * i - i); }
	static Sum made(int n) { var s = new Sum(n); s.add(n); return s; }

	@Export(name = "summed") static long sum(int a, long k) { var s = new Sum(); fill(s, a & 31, k); s.add(a > 3 ? k : 1); return s.total + s.mean() + s.n + s.top.x() + (long) s.last; }
	@Export(name = "given_back") static long back(int a) { var s = made(a); s.add(5); return s.total * 31 + s.n; }
	@Export(name = "one_each_turn") static long loop(int a) { long r = 0; for (int i = 0; i < 4; i++) { var s = new Sum(i); s.add(a); r = r * 31 + s.total + s.n + s.top.x(); } return r; }
	@Export(name = "held_by_another") static long held(int a, long b) { var x = new Both(); x.put(a); x.put(b); x.sum.add(3); return x.hash.h ^ x.sum.total + x.calls; }
	@Export(name = "value_before_change") static long before(int a, long b) { var s = new Sum(); s.add(b); var t = s.top; s.add(Long.MAX_VALUE); return two(s.top, t) + two(s.top, change(s, a)); }
	@Export(name = "used_while_it_changes") static long cursor(Address p, int a) { var c = new Cursor(); c.from = p; c.at = a & 255; long r = twice(c); for (int i = 0; i < 5; i++) r = r * 31 + c.next() + c.last() * 3 + c.added(i * a) + c.taken(a); var d = new Cursor(); d.at = c.at = a; return r * 31 + c.at + d.at++ + c.sum++ + c.sum; }
static P change(Sum s, int a) { s.top = new P(a, -1); return s.top; }
	static long two(P a, P b) { return a.x() * 31L + a.y() + b.x() * 7L + b.y() * 3; }
}
