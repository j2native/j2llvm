package picture;

import j2n.*;

/** The part that runs natively: one pass over a picture, with a filter that the caller chooses. It has records, a sealed type and a pattern switch, and makes no object in memory. */
class Filters {
	sealed interface Filter permits Brighten, Contrast, Invert { }
	record Brighten(int by) implements Filter { }
	record Contrast(int percent) implements Filter { }
	record Invert() implements Filter { }

	static int of(Filter f, int v) {
		return switch (f) {
			case Brighten(int by) -> within(v + by);
			case Contrast(int percent) -> within((v - 128) * percent / 100 + 128);
			case Invert() -> 255 - v;
		};
	}
	private static int within(int v) { return Math.min(Math.max(v, 0), 255); }

	/** Changes 'count' pixels of four bytes (blue, green, red, alpha) and gives the sum of all colours. */
	@Export(name = "apply") static long apply(Address pixels, int count, int which, int strength) {
		var f = switch (which) { case 0 -> new Brighten(strength); case 1 -> new Contrast(strength); default -> new Invert(); }; long sum = 0;
		for (int i = 0; i < count; i++) {
			var p = pixels.add(i * 4L);
			for (int k = 0; k < 3; k++) { var v = of(f, p.add(k).getByte() & 0xFF); p.add(k).putByte((byte) v); sum += v; }
		}
		return sum;
	}
}
