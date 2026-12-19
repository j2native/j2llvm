import j2n.*;
import java.util.function.*;
import java.util.function.Function;

/** Objects with an identity: lists, trees, two names for one object, null, and objects that change while others look. */
class Objects {
	static class Node { int v; Node next; Node(int v, Node next) { this.v = v; this.next = next; } }
	static class Tree { final int key; Tree left, right; Tree(int key) { this.key = key; } void add(int k) { if (k == key) return; var t = k < key ? left : right; if (t != null) t.add(k); else if (k < key) left = new Tree(k); else right = new Tree(k); } long walk(long h) { if (left != null) h = left.walk(h); h = h * 31 + key; return right == null ? h : right.walk(h); } int depth() { return 1 + Math.max(left == null ? 0 : left.depth(), right == null ? 0 : right.depth()); } }
	static abstract class Shape { String name = "shape"; abstract double area(); Shape self() { return this; } public String toString() { return name + " " + (long) area(); } }
	static class Circle extends Shape { final double r; Circle(double r) { this.r = r; name = "circle"; } double area() { return r * r * 3; } }
	static class Square extends Shape { double a; Square(double a) { this.a = a; } double area() { return a * a; } @Override Square self() { a++; return this; } }
	static class Early { int seen; Early() { look(); } void look() { seen = 1; } } static class Late extends Early { int own = 7; Late() { seen += own; } @Override void look() { seen = 100 + own; } }
	record Pair<A, B>(A a, B b) { } record Loop(String name, Loop[] inner) { }
	sealed interface Expr permits Num, Add, Mul, Neg { } record Num(long v) implements Expr { } record Add(Expr a, Expr b) implements Expr { } record Mul(Expr a, Expr b) implements Expr { } record Neg(Expr a) implements Expr { }
	static class Mixed { byte b; long l; short s; Object o; boolean z; float f; char c; double d; int i; String t; }
	static int made; final int number = made++; interface Visitor { void see(int v); }

	static long value(Expr e) { return switch (e) { case Num(var v) -> v; case Add(var a, var b) -> value(a) + value(b); case Mul(Num(var v), var b) when v == 0 -> 0; case Mul(var a, var b) -> value(a) * value(b); case Neg(Neg(var a)) -> value(a); case Neg(var a) -> -value(a); }; }
	static Expr expr(int seed, int depth) { if (depth == 0) return new Num(seed % 10); return switch (seed & 3) { case 0 -> new Add(expr(seed / 4, depth - 1), expr(seed / 7, depth - 1)); case 1 -> new Mul(expr(seed / 4, depth - 1), expr(seed / 3, depth - 1)); case 2 -> new Neg(expr(seed / 5, depth - 1)); default -> new Num(seed); }; }
	static String kind(Object o) { return switch (o) { case null -> "null"; case Integer i when i > 100 -> "large"; case Integer i -> "int" + i; case String s when s.isEmpty() -> "empty"; case String s -> s; case int[] a -> "ints" + a.length; case Object[] a -> "objects" + a.length; case Shape s -> s.toString(); case Pair(Integer a, String b) -> a + b; case Pair<?, ?> p -> "pair"; default -> "other"; }; }

	@Export(name = "list") static long list(int n) { Node all = null; n &= 255; for (int i = 0; i < n; i++) all = new Node(i * n, all); Node back = null; while (all != null) { var next = all.next; all.next = back; back = all; all = next; } long h = 0; for (var x = back; x != null; x = x.next) h = h * 31 + x.v; return h; }
	@Export(name = "tree") static long tree(int n) { var t = new Tree(n); for (int i = 0; i < 50; i++) t.add(n = n * 1103515245 + 12345); return t.walk(0) * 100 + t.depth(); }
	@Export(name = "two_names") static int names(int n) { var a = new Node(n, null); var b = a; b.v++; var c = new Node(n, a); c.next.v *= 3; var d = n > 0 ? a : c; d.v += 5; return a.v * 31 + c.v + (a == b ? 1 : 0) + (a == c ? 2 : 0) + (d == a ? 4 : 0) + (c.next.next == null ? 8 : 0); }
	@Export(name = "virtual") static long shapes(int n) { long h = 0; var all = new Shape[] { new Circle(n % 100), new Square(n % 50), new Shape() { double area() { return 7; } }, null }; for (var s : all) h = h * 31 + (s == null ? 5 : s.self().self().toString().hashCode()); return h; }
	@Export(name = "half_made") static int early(int n) { return new Late().seen * 31 + new Early().seen; }
	@Export(name = "expressions") static long expressions(int n) { return value(expr(n & 0x7FFFFFFF, 5)); }
	@Export(name = "printed") static int printed(int n) { return expr(n & 0x7FFFFFFF, 3).toString().hashCode() * 31 + expr(n & 0x7FFFFFFF, 4).hashCode(); }
	@Export(name = "kinds") static int kinds(int n) { var all = new Object[] { null, n, "", "text", new int[3], new String[2], new Circle(3), new Pair<>(1, "x"), new Pair<>("x", 1), new Pair<>(null, null), 5L, 'c', new Object[0] }; var h = 0; for (var o : all) h = h * 31 + kind(o).hashCode(); return h; }
	@Export(name = "equal_pairs") static int equal(int a, int b) { var p = new Pair<>(a, new Pair<>("k" + a, null)); var q = new Pair<>(b, new Pair<>("k" + b, null)); return (p.equals(q) ? 1 : 0) + (p.equals(null) ? 2 : 0) + (p.b().equals(q.b()) ? 4 : 0) + (p.hashCode() == q.hashCode() ? 8 : 0) + p.toString().hashCode() * 16; }
	@Export(name = "every_field") static long fields(byte b, short s, char c, boolean z, int i, long l, float f, double d) { var m = new Mixed(); var first = m.b + m.l + m.s + m.i + m.c + (long) m.d + (long) m.f + (m.o == null ? 1 : 0) + (m.z ? 2 : 0) + (m.t == null ? 4 : 0); m.b = b; m.s = s; m.c = c; m.z = z; m.i = i; m.l = l; m.f = f; m.d = d; m.o = m; m.t = "t" + i; return first * 7 + m.b + m.s * 3L + m.c * 5L + (m.z ? 11 : 0) + m.i * 13L + m.l + Float.floatToIntBits(m.f) + Double.doubleToLongBits(m.d) + (m.o == m ? 1 : 0) + m.t.length(); }
	@Export(name = "counted") static int counted(int n) { var a = new Objects(); var b = new Objects(); return b.number - a.number + made * 100; }
	@Export(name = "boxes") static int boxes(int n) { Integer a = n, b = n; Long c = (long) n, d = (long) n; Object o = n; Character x = (char) n, y = (char) n; Boolean t = n > 0, u = n > 0; return (a == b ? 1 : 0) + (a.equals(b) ? 2 : 0) + (c == d ? 4 : 0) + (c.equals(d) ? 8 : 0) + (o.equals(a) ? 16 : 0) + (o.equals(c) ? 32 : 0) + (x == y ? 64 : 0) + (t == u ? 128 : 0) + a.hashCode() * 256 + (Byte.valueOf((byte) n) == Byte.valueOf((byte) n) ? 512 : 0); }
	@Export(name = "captured") static long captured(int n) { var sum = new long[1]; var last = new Node(0, null); Visitor v = x -> { sum[0] = sum[0] * 31 + x; last.v = x; }; for (int i = 0; i < (n & 15); i++) v.see(i ^ n); Supplier<Node> s = () -> last; Function<Integer, Function<Integer, Integer>> add = a -> b -> a + b * last.v; return sum[0] + s.get().v + add.apply(n).apply(3); }
	@Export(name = "identity") static boolean identity(int n) { var a = new Object(); var b = new Object(); return a.equals(a) && !a.equals(b) && a.hashCode() == a.hashCode() && a.toString().startsWith("java.lang.Object@") && a.getClass() == b.getClass() && new Node(1, null).getClass().getName().equals("Objects$Node") && new Node(1, null).getClass().getSimpleName().equals("Node") && Node.class == new Node(2, null).getClass(); }
	@Export(name = "inside_itself") static int inside(int n) { var l = new Loop("a", new Loop[1]); l.inner()[0] = l; return l.inner()[0].inner()[0].name().length() + (l.inner()[0] == l ? 10 : 0); }
	@Export(name = "locked") static int locked(int n) { var o = new Object(); synchronized (o) { synchronized (o) { n++; } } return n; }
}
