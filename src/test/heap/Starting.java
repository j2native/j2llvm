import j2n.*;
import java.util.*;

/** Static fields that change, and start-up code: worked out while compiling where that is the same, at the first use where it is not. */
class Starting {
	static int count; static long total = 100; static String last = "none"; static double part = 0.5; static Object any; static boolean on = true; static final List<String> SEEN = new ArrayList<>(); static int[] table = { 5, 6, 7 };
	static class Order { static final StringBuilder LOG = new StringBuilder(); static int next(String who) { LOG.append(who); return LOG.length(); } }
	static class First { static final int N = Order.next("F"); static int more = N * 2; static int twice() { return more * 2; } } static class Second extends First { static final int M = Order.next("S"); int v = M; } static class Never { static final int X = Order.next("never"); }
	enum Level { LOW(1) { int up(int n) { return n + k; } }, HIGH(10) { int up(int n) { return n * k; } }; final int k; int used; static final Map<String, Level> BY = new HashMap<>(); static { for (var l : values()) BY.put(l.name().toLowerCase(), l); } Level(int k) { this.k = k; } abstract int up(int n); }
	static class Shared { static final Box ONE = new Box(1), TWO = ONE, OTHER = new Box(1); static final Box[] ALL = { ONE, OTHER, ONE }; static class Box { int v; Box next; Box(int v) { this.v = v; next = this; } } }
	record Point(int x, int y) { static final Point ZERO = new Point(0, 0); static int asked; Point { asked++; } }
	interface Constants { int SIZE = Integer.parseInt("42"); String NAME = "n".repeat(3); }

	static class Base { static final int B = Log.next("B"); } static class Derived extends Base { static final int D = Log.next("D"); static int own() { return D; } } static class Log { static String all = ""; static int next(String s) { all += s; return all.length(); } }
	@Export(name = "parents_first") static int parents(int n) { return Derived.own() * 1000 + Log.all.hashCode() + Base.B; }
	@Export(name = "changing") static long changing(int n) { count += n; total = total * 31 + count; last = last.length() > 20 ? "short" : last + n % 10; part *= 1.5; on = !on; any = on ? last : (Object) count; table[count & 1]++; return total + last.hashCode() + Double.doubleToLongBits(part) + (on ? 1 : 2) + any.hashCode() + table[0] * 3L + table[1]; }
	@Export(name = "in_order") static int order(int n) { var r = 0; if (n > 10) r += First.twice(); if (n < -10) r += new Second().v; r += First.N; return r * 1000 + Order.LOG.toString().hashCode(); }
	@Export(name = "list_kept") static int list(int n) { if (SEEN.size() > 20) SEEN.clear(); SEEN.add("v" + n); return SEEN.hashCode() + SEEN.size(); }
	@Export(name = "enum_that_counts") static int level(int n) { var l = Level.BY.get(n > 0 ? "low" : "high"); l.used++; return l.up(n) * 31 + l.used * 7 + Level.valueOf("LOW").used + l.ordinal() + (l == Level.LOW ? 1 : 0) + Level.values().length + switch (l) { case LOW -> 100; case HIGH -> 200; }; }
	@Export(name = "no_such_constant") static int wrong(int n) { try { return Level.valueOf(n > 0 ? "LOW" : "MIDDLE").k; } catch (IllegalArgumentException e) { return e.getMessage().hashCode(); } }
	@Export(name = "one_object") static int shared(int n) { Shared.ONE.v += n; return Shared.TWO.v * 31 + Shared.OTHER.v + (Shared.ALL[0] == Shared.TWO ? 1 : 0) + (Shared.ALL[2].next == Shared.ONE ? 2 : 0) + (Shared.ONE == Shared.OTHER ? 4 : 0); }
	@Export(name = "records") static int records(int n) { return Point.ZERO.equals(new Point(n & 1, 0)) ? Point.asked : -Point.asked; }
	@Export(name = "of_an_interface") static int constants(int n) { return Constants.SIZE + Constants.NAME.length() + n; }
}
