import module java.base;

/**
 * java GlibcNames.java <zig>/lib/libc/glibc/abilists > ../src/main/resources/j2llvm/glibc.txt
 * Which functions and data the GNU C library has, in which of its files and since which version: read from the table that zig keeps for the same purpose.
 * For every name the file says what a program built on glibc 2.17 would get, so that it runs there and on everything later; and for what came later, its first version.
 */
class GlibcNames {
	static final List<Integer> BASE = List.of(2, 17, 0);
	static final Map<String, String> TARGETS = Map.of("x86_64-linux-gnu", "linux-x64", "aarch64-linux-gnu", "linux-arm64");
	static final Map<String, String> FILES = Map.of("c", "libc.so.6", "m", "libm.so.6", "pthread", "libpthread.so.0", "dl", "libdl.so.2", "rt", "librt.so.1", "util", "libutil.so.1", "resolv", "libresolv.so.2");
	record In(int library, int version) { }

	static ByteBuffer b;
	static String text() { var s = new StringBuilder(); for (byte c; (c = b.get()) != 0; ) s.append((char) c); return s.toString(); }
	static long number() { long v = 0; for (int shift = 0; ; shift += 7) { var c = b.get(); v |= (c & 0x7FL) << shift; if (c >= 0) return v; } }
	static List<String> texts() { return IntStream.range(0, b.get() & 0xFF).mapToObj(_ -> text()).toList(); }
	static int compare(List<Integer> x, List<Integer> y) { for (int i = 0; i < 3; i++) if (!x.get(i).equals(y.get(i))) return x.get(i) - y.get(i); return 0; }

	public static void main(String[] a) throws IOException {
		b = ByteBuffer.wrap(Files.readAllBytes(Path.of(a[0]))).order(ByteOrder.LITTLE_ENDIAN); var libraries = texts(); var versions = IntStream.range(0, b.get() & 0xFF).mapToObj(_ -> List.of((int) b.get(), (int) b.get(), (int) b.get())).toList(); var targets = texts();
		var out = new TreeMap<String, Set<String>>(); for (var data : new boolean[] { false, true }) {          // first the functions, then the data, which have a size
			var count = b.getShort() & 0xFFFF;
			for (int i = 0; i < count; ) {
				var name = text(); var found = new TreeMap<String, Set<In>>(); var size = new TreeMap<String, Long>();
				for (var last = false; !last; i++) {
					var where = number(); var bytes = data ? number() : 0; int library = b.get() & 0xFF; last = library >= 0x80; library &= 0x7F; var all = new ArrayList<In>(); for (byte v = 0; v >= 0; ) { v = b.get(); all.add(new In(library, v & 0x7F)); }
					for (int t = 0; t < targets.size(); t++) if ((where >> t & 1) != 0 && TARGETS.containsKey(targets.get(t))) { found.computeIfAbsent(targets.get(t), _ -> new LinkedHashSet<>()).addAll(all); size.merge(targets.get(t), bytes, Math::max); }
				}
				found.forEach((t, all) -> chosen(all, versions).forEach(in -> {
					var file = FILES.get(libraries.get(in.library())); var v = versions.get(in.version()); if (file != null) out.computeIfAbsent(TARGETS.get(t) + " " + file + " GLIBC_" + v.get(0) + "." + v.get(1) + (v.get(2) > 0 ? "." + v.get(2) : ""), _ -> new TreeSet<>()).add(data ? name + "=" + size.get(t) : name);
				}));
			}
		}
		if (b.remaining() != 2 || b.getShort() != 0) throw new IOException("the table has another form than this program knows");          // a third list, of names for each thread, is empty for glibc
		out.forEach((k, v) -> System.out.print(k + " " + String.join(" ", v) + "\n"));
	}
	/** In each library the newest version that glibc 2.17 had; when it had none, the first one that came. */
	static Collection<In> chosen(Set<In> all, List<List<Integer>> versions) {
		var by = Comparator.<In, List<Integer>>comparing(in -> versions.get(in.version()), GlibcNames::compare); var old = all.stream().filter(in -> compare(versions.get(in.version()), BASE) <= 0).collect(Collectors.toMap(In::library, in -> in, BinaryOperator.maxBy(by)));
		return old.isEmpty() ? all.stream().min(by).stream().toList() : old.values();
	}
}
