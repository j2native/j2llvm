package j2llvm;

import module java.base;
import j2n.Names;

/**
 * What the linker has to know of a library of macOS, which is on no other system and on a Mac not as a file: a text in Apple's own form, with its name and
 * its functions. The names of C's library are known, so a misspelt one is found while linking.
 */
final class MacLibrary {
	static final String C = "libSystem.B.dylib";
	private static final Map<Target, SequencedSet<String>> KNOWN = new EnumMap<>(Target.class);

	private static synchronized SequencedSet<String> known(Target t) {
		return KNOWN.computeIfAbsent(t, _ -> {
			try (var in = MacLibrary.class.getResourceAsStream("libsystem.txt")) { return new String(in.readAllBytes(), StandardCharsets.US_ASCII).lines().filter(l -> l.startsWith("macos ") || l.startsWith(t.title() + " ")).flatMap(l -> Arrays.stream(l.split(" ")).skip(1)).collect(Collectors.toCollection(TreeSet::new)); } catch (IOException e) { throw new UncheckedIOException(e); }
		});
	}
	/** The symbol that C's headers mean by the name of a function. */
	static String symbol(Target t, String function, String module) {
		if (!module.isEmpty() && !Names.library(module, "macos").equals(C)) return function; return Names.forms(function, t.system(), t.arm()).stream().filter(known(t)::contains).findFirst().orElse(function);
	}
	/** Where a program looks for a library: one that is named without a folder first beside the program, then where macOS has them. */
	static String place(String file) { return file.equals(C) ? "/usr/lib/" + C : file.contains("/") ? file : "@rpath/" + file; }

	/** Every library that these functions come from, by its place: C's own always, as macOS starts nothing without it. */
	static SequencedMap<String, byte[]> of(Target t, Map<String, String> functions) {
		var r = new TreeMap<String, Collection<String>>(); functions.forEach((f, module) -> { var file = module.isEmpty() ? C : Names.library(module, "macos"); if (!file.equals(C)) r.computeIfAbsent(place(file), _ -> new TreeSet<>()).add(f); }); r.put(place(C), known(t));
		var all = new LinkedHashMap<String, byte[]>(); r.forEach((place, names) -> all.put(place, text(t, place, names))); return all;
	}
	private static byte[] text(Target t, String place, Collection<String> functions) {
		var on = "[ " + t.emulation + "-macos ]"; var names = functions.stream().map(f -> "'_" + f.replace("'", "''") + "'").collect(Collectors.joining(", ")) + (place.endsWith("/" + C) ? ", dyld_stub_binder" : "");
		return ("--- !tapi-tbd\ntbd-version: 4\ntargets: " + on + "\ninstall-name: '" + place.replace("'", "''") + "'\nexports:\n  - targets: " + on + "\n    symbols: [ " + names + " ]\n...\n").getBytes(StandardCharsets.UTF_8);
	}
}
