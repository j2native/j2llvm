package shapes;

import org.teavm.interop.Export;

/** Sealed types, records and a pattern switch, with objects made in a loop: for a compiler with no allocator at all. */
public class Shapes {
	sealed interface Shape permits Circle, Rect, Tri { int sides(); }
	record Circle(int r) implements Shape { public int sides() { return 0; } }
	record Rect(int w, int h) implements Shape { public int sides() { return 4; } }
	record Tri(int b, int h) implements Shape { public int sides() { return 3; } }

	static Shape make(int i) {
		return switch (i % 3) { case 0 -> new Circle(i & 15); case 1 -> new Rect(i & 7, i & 31); default -> new Tri(i & 63, i & 3); };
	}
	static long area(Shape s) {
		return switch (s) { case Circle c -> 3L * c.r() * c.r(); case Rect(int w, int h) -> (long) w * h; case Tri t -> (long) t.b() * t.h() / 2; };
	}
	@Export(name = "shapes_sum")
	public static long sum(int n) {
		long total = 0;
		for (int i = 0; i < n; i++) { Shape s = make(i); total += area(s) + s.sides(); }
		return total;
	}
	public static void main(String[] a) { System.out.println(sum(Integer.parseInt(a[0]))); }
}

