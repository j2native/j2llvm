package j2llvm;

import module java.base;

/** What the linker has to know of a Windows library that is not here: an archive in which every function has one entry, with its name and the name of the library. */
final class ImportLibrary {
	static byte[] of(Target t, String library, List<String> functions) {
		var names = new ByteArrayOutputStream(); for (var f : functions) { names.writeBytes(bytes("__imp_" + f)); names.writeBytes(bytes(f)); }
		var table = ByteBuffer.allocate(4 + functions.size() * 8 + names.size() + 1 & ~1).putInt(functions.size() * 2); var members = new ArrayList<byte[]>(); var at = 8 + 60 + table.capacity();
		for (var f : functions) { var m = entry(t, f, library); table.putInt(at).putInt(at); at += 60 + m.length + 1 & ~1; members.add(m); } table.put(names.toByteArray());
		var out = new ByteArrayOutputStream(); out.writeBytes("!<arch>\n".getBytes(StandardCharsets.US_ASCII)); member(out, "/", table.array()); for (var m : members) member(out, library.length() > 15 ? "library/" : library + "/", m); return out.toByteArray();
	}
	private static byte[] bytes(String s) { return (s + "\0").getBytes(StandardCharsets.UTF_8); }
	private static void member(ByteArrayOutputStream out, String name, byte[] content) { out.writeBytes("%-16s%-12d%-6d%-6d%-8s%-10d`\n".formatted(name, 0, 0, 0, "644", content.length).getBytes(StandardCharsets.US_ASCII)); out.writeBytes(content); if (content.length % 2 == 1) out.write('\n'); }
	/** A function that is found by its name. */
	private static byte[] entry(Target t, String function, String library) {
		byte[] a = bytes(function), b = bytes(library); var r = ByteBuffer.allocate(20 + a.length + b.length).order(ByteOrder.LITTLE_ENDIAN);
		return r.putShort((short) 0).putShort((short) -1).putShort((short) 0).putShort((short) (t.arm() ? 0xAA64 : 0x8664)).putInt(0).putInt(a.length + b.length).putShort((short) 0).putShort((short) 4).put(a).put(b).array();
	}
}
