import org.teavm.interop.*;

class Sealed {
	sealed interface Shape permits Circle, Rect, Group { double area(); default Shape bigger(int k) { return new Rect(k, (int) area()); } }
	record Circle(int r) implements Shape { public double area() { return r * r * 3.14159; } @Override public Shape bigger(int k) { return new Circle(r + k); } }
	record Rect(int w, int h) implements Shape { public double area() { return (double) w * h; } }
	record Group(Circle a, Rect b, boolean both) implements Shape { public double area() { return both ? a.area() + b.area() : b.area(); } }
	static abstract sealed class Node permits Leaf, Pick { final int id; Node(int id) { this.id = id * 2; } abstract int eval(int x); int plus(int x) { return eval(x) + id; } }
	static final class Leaf extends Node { final int v; Leaf(int id, int v) { super(id); this.v = v; } int eval(int x) { return v; } @Override int plus(int x) { return super.plus(x) * 2; } }
	static final class Pick extends Node { final Leaf yes, no; Pick(Leaf yes, Leaf no) { super(yes.id + no.id); this.yes = yes; this.no = no; } int eval(int x) { return x > 0 ? yes.plus(x) : no.eval(x); } }
	static final class Framed { final Rect r; final int size; final Circle inner; Framed(int a, int b) { r = new Rect(a, b); size = r.w() + r.h(); inner = new Circle(r.w() + size); } }
	@Export(name = "constructor_reads_its_own_field") static int framed(int a, int b) { var f = new Framed(a, b); return f.size * 31 + f.inner.r(); }
	interface Left { default int who() { return 1; } } interface Right extends Left { default int who() { return 2; } } record Both(int x) implements Left, Right { } record Own(int x) implements Right { public int who() { return 3 + Right.super.who(); } }

	static Shape make(int a, int b) { return switch (Math.floorMod(a, 3)) { case 0 -> new Circle(b); case 1 -> new Rect(a, b); default -> new Group(new Circle(a), new Rect(b, a), a > b); }; }
	@Export(name = "interface_call") static double area(int a, int b) { return make(a, b).area() + make(b, a).bigger(a).area(); }
	@Export(name = "patterns") static long patterns(int a, int b) { return switch (make(a, b)) { case Circle(var r) when r > 100 -> r; case Circle c -> -c.r(); case Group(Circle(int r), Rect(var w, int h), boolean both) when both -> (long) r * w + h; case Group g -> g.b().w(); case Rect(int w, int h) -> w - (long) h; }; }
	@Export(name = "instance_of") static int test(int a, int b) { Object o = make(a, b); if (o instanceof Rect(int w, var h) && w > h) return w; if (!(o instanceof Group g)) return 1; return g.a().r(); }
	@Export(name = "classes") static int classes(int a, int b) { var l = new Leaf(a, b); Node n = a > b ? l : new Pick(l, new Leaf(b, a)); return n.plus(a) + (n instanceof Pick p ? p.no.v : n.id); }
	@Export(name = "default_methods") static int defaults(int a) { Left l = a > 0 ? new Both(a) : new Own(a); return l.who(); }
	@Export(name = "cast") static int cast(int a, int b) { Shape s = new Rect(a, b); Object o = s; return ((Rect) o).w() + ((Shape) o instanceof Circle ? 1 : 0); }
	@Export(name = "any_object") static int any(int a) { Object o = switch (a & 3) { case 0 -> new Rect(a, a); case 1 -> a; case 2 -> (long) a; default -> 'x'; }; return switch (o) { case Integer i when i > 10 -> i; case Integer i -> -i; case Long l -> (int) (l * 3); case Character c -> c; case Rect r -> r.w(); default -> 0; }; }
}
