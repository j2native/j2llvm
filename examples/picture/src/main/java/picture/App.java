package picture;

import java.lang.foreign.*;
import java.util.Random;
import j2n.Address;

/** The program around it, on the JVM. FiltersNative is written by the plugin before this class is compiled, with the methods of Filters. */
public class App {
	static final int WIDTH = 1920, HEIGHT = 1080;

	public static void main(String[] args) {
		try (var arena = Arena.ofConfined()) {
			var picture = arena.allocate(WIDTH * HEIGHT * 4L, 64); var copy = arena.allocate(picture.byteSize(), 64); var random = new Random(1);
			for (long i = 0; i < picture.byteSize(); i++) picture.set(ValueLayout.JAVA_BYTE, i, (byte) random.nextInt(256));
			for (int which = 0; which < 3; which++) {
				copy.copyFrom(picture); var mine = FiltersNative.apply(copy, WIDTH * HEIGHT, which, 40);          // the library
				copy.copyFrom(picture); var same = Filters.apply(Address.fromLong(copy.address()), WIDTH * HEIGHT, which, 40);          // the same class, on the JVM: this is how it is debugged
				System.out.println("filter " + which + ": " + mine + (mine == same ? ", the same on the JVM" : ", but on the JVM " + same));
			}
			long best = Long.MAX_VALUE; for (int i = 0; i < 50; i++) { var t = System.nanoTime(); FiltersNative.apply(copy, WIDTH * HEIGHT, 1, 101); best = Math.min(best, System.nanoTime() - t); }
			System.out.println("one picture of " + WIDTH + " x " + HEIGHT + " in " + best / 1000 + " us");
		}
	}
}
