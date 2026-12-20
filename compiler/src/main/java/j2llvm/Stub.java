package j2llvm;

import module java.base;

/**
 * A shared library of Linux with nothing in it but names, for the linker: with it a program is built without the libraries it calls, on Windows too.
 * Where the functions really are is looked up when the program starts. The names of the GNU C library are known, so a misspelt one is found while linking.
 */
final class Stub {
	private static final Map<String, List<String>> GLIBC = new TreeMap<>();
	static {
		try (var in = Stub.class.getResourceAsStream("glibc.txt")) { for (var l : new String(in.readAllBytes(), StandardCharsets.US_ASCII).lines().toList()) { var all = List.of(l.split(" ")); GLIBC.put(all.getFirst(), all.subList(1, all.size())); } } catch (IOException e) { throw new UncheckedIOException(e); }
	}

	/** Every library that these functions may come from, by its file name: C's own, and those that an @Import names. */
	static Map<String, byte[]> of(Target t, Map<String, String> functions) {
		var names = new TreeMap<String, Collection<String>>(GLIBC);
		functions.forEach((f, module) -> { if (!module.isEmpty()) names.merge(j2n.Names.library(module, "linux"), List.of(f), (a, b) -> new TreeSet<>(Stream.concat(a.stream(), b.stream()).toList())); });
		var r = new TreeMap<String, byte[]>(); names.forEach((file, all) -> r.put(file, library(t, file, List.copyOf(all)))); return r;
	}

	/** An ELF file with four sections: none, the symbols, their names, and what the library is called. */
	private static byte[] library(Target t, String file, List<String> functions) {
		var text = new ByteArrayOutputStream(); text.write(0); var at = new int[functions.size()]; for (int i = 0; i < at.length; i++) { at[i] = text.size(); text.writeBytes((functions.get(i) + "\0").getBytes(StandardCharsets.UTF_8)); } var name = text.size(); text.writeBytes((file + "\0").getBytes(StandardCharsets.UTF_8));
		int symbols = 64, size = 24 * (at.length + 1), texts = symbols + size, dynamic = texts + text.size() + 7 & ~7, sections = dynamic + 32;
		var b = ByteBuffer.allocate(sections + 4 * 64).order(ByteOrder.LITTLE_ENDIAN); b.put(new byte[] { 0x7F, 'E', 'L', 'F', 2, 1, 1 }).position(16).putShort((short) 3).putShort((short) (t.arm() ? 183 : 62)).putInt(1).putLong(0).putLong(0).putLong(sections).putInt(0).putShort((short) 64).putShort((short) 56).putShort((short) 0).putShort((short) 64).putShort((short) 4);
		for (int i = 0; i < at.length; i++) b.position(symbols + 24 * (i + 1)).putInt(at[i]).put((byte) 0x12).put((byte) 0).putShort((short) 1);          // a function that others may use, in section 1
		b.position(texts).put(text.toByteArray()); b.position(dynamic).putLong(14).putLong(name);
		section(b.position(sections + 64), 11, symbols, size, 2, 1, 24); section(b, 3, texts, text.size(), 0, 0, 0); section(b, 6, dynamic, 32, 2, 0, 16); return b.array();
	}
	private static void section(ByteBuffer b, int type, long at, long size, int link, int first, long each) { b.putInt(0).putInt(type).putLong(2).putLong(at).putLong(at).putLong(size).putInt(link).putInt(first).putLong(8).putLong(each); }
}
