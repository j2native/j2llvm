import java.lang.foreign.*;
import java.lang.invoke.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.IntToLongFunction;
import static java.lang.foreign.ValueLayout.*;

/** Times the libraries that run.sh built. Short runs, many of them, all versions of a program in random order, so that a busy computer is unfair to none. Every result is compared. */
public class Bench {
	static final int TURNS = 20_000_000, W = 1920, H = 1080, CROP_X = 656, CROP_W = 608; static final Random random = new Random(7);
	static Arena arena; static Path folder;

	public static void main(String[] args) throws Throwable {
		folder = Path.of(args[0]); int rounds = args.length > 1 ? Integer.parseInt(args[1]) : 100;
		try (var a = Arena.ofConfined()) {
			arena = a;
			loop("shapes_sum", "shapes", shapes.Shapes::sum, rounds); loop("steps", "functions", functions.Functions::steps, rounds); loop("wrapped", "functions", functions.Functions::wrapped, rounds);
			colour("", rounds * 3); colour("_pairs", rounds * 20);
		}
	}
	interface Run { long once() throws Throwable; }

	static MethodHandle find(String library, String function, FunctionDescriptor d) { return Linker.nativeLinker().downcallHandle(SymbolLookup.libraryLookup(folder.resolve(library + ".dll"), arena).findOrThrow(function), d); }

	static void loop(String function, String program, IntToLongFunction jvm, int rounds) throws Throwable {
		var d = FunctionDescriptor.of(JAVA_LONG, JAVA_INT); var all = new LinkedHashMap<String, Run>();
		for (var kind : List.of("j2llvm", "c", "rust")) { var f = find(program + "_" + kind, function, d); all.put(kind, () -> (long) f.invokeExact(TURNS)); }
		all.put("jvm", () -> jvm.applyAsLong(TURNS)); time(function + ", one turn", all, rounds, TURNS, "ns");
	}

	static void colour(String form, int rounds) throws Throwable {
		var d = FunctionDescriptor.ofVoid(ADDRESS, ADDRESS, ADDRESS, JAVA_INT, JAVA_INT, JAVA_INT, JAVA_INT, JAVA_INT, JAVA_INT, ADDRESS);
		var y = noise(W * H); var u = noise(W * H / 4); var v = noise(W * H / 4); var out = arena.allocate(CROP_W * H * 4L, 64);
		for (var flags : List.of("", "_native")) {
			var all = new LinkedHashMap<String, Run>();
			for (var kind : Map.of("j2llvm", "yuv_kernel_teavmc", "c", "yuv_kernel_c", "rust", "yuv_kernel_rust").entrySet().stream().sorted(Comparator.comparing(e -> List.of("j2llvm", "c", "rust").indexOf(e.getKey()))).toList()) {
				var f = find("colour_" + kind.getKey() + flags, kind.getValue() + form, d);
				all.put(kind.getKey(), () -> { f.invokeExact(y, u, v, W, W / 2, CROP_X, CROP_W, 0, H, out); return 0; });
				f.invokeExact(y, u, v, W, W / 2, CROP_X, CROP_W, 0, H, out); check(kind.getKey() + form, out);
			}
			time("colour" + form + flags + ", one frame", all, rounds, 1_000_000, "ms"); seen.clear();
		}
	}
	static final Map<String, MemorySegment> seen = new HashMap<>();
	static void check(String who, MemorySegment out) { var first = seen.computeIfAbsent("first", _ -> arena.allocate(out.byteSize()).copyFrom(out)); if (first.mismatch(out) >= 0) throw new IllegalStateException(who + ": other pixels"); }
	static MemorySegment noise(int n) { var b = new byte[n]; random.nextBytes(b); return arena.allocate(n, 64).copyFrom(MemorySegment.ofArray(b)); }

	static void time(String what, Map<String, Run> all, int rounds, double per, String unit) throws Throwable {
		var order = new ArrayList<>(all.keySet()); var times = new LinkedHashMap<String, long[]>(); all.keySet().forEach(k -> times.put(k, new long[rounds])); var results = new HashSet<Long>();
		for (int r = 0; r < rounds; r++) { Collections.shuffle(order, random); for (var k : order) { var t = System.nanoTime(); results.add(all.get(k).once()); times.get(k)[r] = System.nanoTime() - t; } }
		if (results.size() != 1) throw new IllegalStateException(what + ": different results " + results);
		System.out.println(what); times.forEach((k, t) -> { Arrays.sort(t); System.out.printf("  %-8s best %7.3f   best tenth %7.3f   middle %7.3f %s%n", k, t[0] / per, t[rounds / 10] / per, t[rounds / 2] / per, unit); });
	}
}
