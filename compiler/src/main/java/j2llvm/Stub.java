package j2llvm;

import module java.base;

/**
 * A shared library of Linux with nothing in it but names, for the linker: with it a program is built without the libraries it calls, on Windows too.
 * Where the functions really are is looked up when the program starts. The names of the GNU C library are known with their versions, as of glibc 2.17: so
 * a program runs on that and everything later, whatever system it was built on, and a misspelt name is found while linking.
 */
final class Stub {
	/** Since which version of its library a name is there, and how large it is when it is data and not a function. */
	private record Name(String version, long size) { }
	private static final Map<Target, SequencedMap<String, SequencedMap<String, Name>>> KNOWN = new EnumMap<>(Target.class); private static final Map<String, byte[]> MADE = new HashMap<>();          // made once for as long as this JVM lives

	private static synchronized SequencedMap<String, SequencedMap<String, Name>> known(Target t) {
		if (KNOWN.containsKey(t)) return KNOWN.get(t); var r = new TreeMap<String, SequencedMap<String, Name>>();
		try (var in = Stub.class.getResourceAsStream("glibc.txt")) {
			for (var l : new String(in.readAllBytes(), StandardCharsets.US_ASCII).lines().filter(l -> l.startsWith(t.title() + " ")).toList()) {
				var all = l.split(" "); for (int i = 3; i < all.length; i++) { var eq = all[i].indexOf('='); r.computeIfAbsent(all[1], _ -> new TreeMap<>()).put(eq < 0 ? all[i] : all[i].substring(0, eq), new Name(all[2], eq < 0 ? 0 : Long.parseLong(all[i].substring(eq + 1)))); }
			}
		} catch (IOException e) { throw new UncheckedIOException(e); }
		KNOWN.put(t, r); return r;
	}

	/** Every library that these functions may come from, by its file name: C's own, whose names are known, and others that an @Import names. */
	static synchronized SequencedMap<String, byte[]> of(Target t, Map<String, String> functions) {
		var others = new TreeMap<String, SequencedMap<String, Name>>(); functions.forEach((f, module) -> { var file = module.isEmpty() ? "" : j2n.Names.library(module, "linux"); if (!file.isEmpty() && !known(t).containsKey(file)) others.computeIfAbsent(file, _ -> new TreeMap<>()).put(f, new Name("", 0)); });
		var r = new LinkedHashMap<String, byte[]>(); known(t).forEach((file, all) -> r.put(file, MADE.computeIfAbsent(t.title() + " " + file, _ -> library(t, file, all)))); others.forEach((file, all) -> r.put(file, library(t, file, all))); return r;
	}

	/** Two names for one thing have to stay one: environ and __environ, for which a program may get a place of its own. */
	private static String thing(String name) { var n = name.replaceAll("^_+", ""); return switch (n) { case "progname" -> "program_invocation_short_name"; case "progname_full" -> "program_invocation_name"; default -> n; }; }
	/** How the ELF format finds a version by its name. */
	private static int hash(String s) { var h = 0; for (int i = 0; i < s.length(); i++) { h = (h << 4) + s.charAt(i); var high = h & 0xF0000000; h = (h ^ high >>> 24) & ~high; } return h; }
	private static int word(ByteArrayOutputStream text, String s) { var at = text.size(); text.writeBytes((s + "\0").getBytes(StandardCharsets.UTF_8)); return at; }

	/** An ELF file with its symbols, their names, what the library is called, and which version each symbol belongs to. */
	private static byte[] library(Target t, String file, SequencedMap<String, Name> names) {
		var text = new ByteArrayOutputStream(); text.write(0); var at = names.keySet().stream().mapToInt(n -> word(text, n)).toArray(); var called = word(text, file); var versions = names.values().stream().map(Name::version).filter(v -> !v.isEmpty()).distinct().toList(); var versionAt = versions.stream().mapToInt(v -> word(text, v)).toArray();
		int symbols = 64, texts = symbols + 24 * (at.length + 1), dynamic = texts + text.size() + 7 & ~7, which = dynamic + 32, defined = which + 2 * (at.length + 1) + 7 & ~7, all = versions.isEmpty() ? 4 : 6, sections = defined + 28 * (versions.size() + 1) + 7 & ~7;
		var b = ByteBuffer.allocate(sections + all * 64).order(ByteOrder.LITTLE_ENDIAN); b.put(new byte[] { 0x7F, 'E', 'L', 'F', 2, 1, 1 }).position(16).putShort((short) 3).putShort((short) (t.arm() ? 183 : 62)).putInt(1).putLong(0).putLong(0).putLong(sections).putInt(0).putShort((short) 64).putShort((short) 56).putShort((short) 0).putShort((short) 64).putShort((short) all);
		var things = new HashMap<String, Integer>(); var i = 0;
		for (var n : names.entrySet()) {          // each can be used by others, and is said to be in section 1
			var data = n.getValue().size() > 0; var place = data ? 64L * (things.computeIfAbsent(thing(n.getKey()), _ -> things.size()) + 1) : 0;
			b.position(symbols + 24 * (i + 1)).putInt(at[i]).put((byte) (data ? 0x11 : 0x12)).put((byte) 0).putShort((short) 1).putLong(place).putLong(n.getValue().size()); b.putShort(which + 2 * (i + 1), (short) (n.getValue().version().isEmpty() ? 1 : versions.indexOf(n.getValue().version()) + 2)); i++;
		}
		b.position(texts).put(text.toByteArray()); b.position(dynamic).putLong(14).putLong(called); b.position(defined);
		for (int v = 0; v <= versions.size(); v++) b.putShort((short) 1).putShort((short) (v == 0 ? 1 : 0)).putShort((short) (v + 1)).putShort((short) 1).putInt(hash(v == 0 ? file : versions.get(v - 1))).putInt(20).putInt(v == versions.size() ? 0 : 28).putInt(v == 0 ? called : versionAt[v - 1]).putInt(0);
		section(b.position(sections + 64), 11, symbols, texts - symbols, 2, 1, 24); section(b, 3, texts, text.size(), 0, 0, 0); section(b, 6, dynamic, 32, 2, 0, 16); if (all == 6) { section(b, 0x6FFFFFFF, which, 2 * (at.length + 1), 1, 0, 2); section(b, 0x6FFFFFFD, defined, 28 * (versions.size() + 1), 2, versions.size() + 1, 0); } return b.array();
	}
	private static void section(ByteBuffer b, int type, long at, long size, int link, int info, long each) { b.putInt(0).putInt(type).putLong(2).putLong(at).putLong(at).putLong(size).putInt(link).putInt(info).putLong(8).putLong(each); }
}
