import org.teavm.interop.*;

class Enums {
	enum Plain { A, B, C, D }
	enum Planet { MERCURY(3.303e+23, 2.4397e6), EARTH(5.976e+24, 6.37814e6), JUPITER(1.9e+27, 7.1492e7); final double mass, radius; Planet(double m, double r) { mass = m; radius = r; } double gravity() { return 6.67300E-11 * mass / (radius * radius); } }
	interface Weigh { long weigh(int n); default long twice(int n) { return weigh(n) * 2; } }
	enum Unit implements Weigh { GRAM { public long weigh(int n) { return n; } }, KILO { public long weigh(int n) { return n * 1000L; } @Override public long twice(int n) { return -1; } }, TON { final int big = 1_000_000; public long weigh(int n) { return (long) n * big; } }; static Unit of(int i) { return values()[Math.floorMod(i, values().length)]; } }
	record Amount(int n, Unit unit, Plain mark) { long grams() { return unit.weigh(n); } }
	enum Level { LOW(new Amount(3, Unit.KILO, Plain.C), new int[] { 1, 2, 3 }), HIGH(new Amount(4, Unit.TON, Plain.A), new int[] { 5 }); final Amount amount; final int[] steps; Level(Amount a, int[] s) { amount = a; steps = s; } }
	sealed interface Thing permits Amount2, Plain2 { }
	record Amount2(int v) implements Thing { }
	enum Plain2 implements Thing { X, Y }

	static Plain plain(int i) { return Plain.values()[Math.floorMod(i, 4)]; }
	@Export(name = "ordinal") static int ordinal(int i) { return plain(i).ordinal() * 10 + Plain.values().length; }
	@Export(name = "old_switch") static int old(int i) { switch (plain(i)) { case A: return 5; case C: i += 3; case D: return i; default: return -1; } }
	@Export(name = "new_switch") static int arrow(int i) { return switch (plain(i)) { case A, B -> 1; case C -> { var k = i * 2; yield k; } case D -> 9; }; }
	@Export(name = "guarded_switch") static int guarded(int i, int k) { return switch (plain(i)) { case Plain p when p.ordinal() > 2 && k > 0 -> k; case B -> 2; case Plain p -> p.ordinal() + 100; }; }
	@Export(name = "same") static boolean same(int i, int k) { return plain(i) == plain(k) || plain(i).equals(Plain.B); }
	@Export(name = "compare") static int compare(int i, int k) { return plain(i).compareTo(plain(k)); }
	@Export(name = "fields") static double fields(int i) { return Planet.values()[Math.floorMod(i, 3)].gravity(); }
	@Export(name = "bodies") static long bodies(int i, int n) { var u = Unit.of(i); Weigh w = u; return u.weigh(n) + w.twice(n) * 3; }
	@Export(name = "in_a_record") static long record(int i, int n) { var a = new Amount(n, Unit.of(i), plain(n)); var b = new Amount(n, Unit.of(i + 3), plain(n + 4)); return a.grams() + (a.equals(b) ? 1 : 0) + a.mark().ordinal(); }
	@Export(name = "records_and_tables_in_an_enum") static long level(int i) { var l = i > 0 ? Level.HIGH : Level.LOW; var r = l.amount.grams(); for (var s : l.steps) r = r * 7 + s; return r + l.amount.mark().ordinal(); }
	@Export(name = "every_constant") static long every(int n) { long r = 0; for (var u : Unit.values()) r = r * 31 + u.weigh(n); for (var p : Plain.values()) if (p != Plain.C) r += p.ordinal(); return r; }
	@Export(name = "constant_beside_record") static int mixed(int i) { Thing t = i > 5 ? new Amount2(i) : i > 0 ? Plain2.X : Plain2.Y; return switch (t) { case Amount2 a when a.v() > 100 -> 1; case Amount2 a -> a.v(); case Plain2.X -> -1; case Plain2.Y -> -2; }; }
	@Export(name = "constant_or_record_same") static boolean mixedSame(int i, int k) { Thing a = i > 5 ? new Amount2(i) : Plain2.X; return a == Plain2.X && k != 3; }
}
