package j2n;

import module java.base;

/** Other names for the classes that a class file mentions: they are all texts in its constant pool, so nothing else has to change. */
public final class Names {
	/** Classes written with the names of TeaVM's interop library, read as if they had been written with j2n's. The same array when there are none. */
	public static byte[] ours(byte[] file) { return renamed(file, s -> s.replace("org/teavm/interop/", "j2n/")); }

	/** The file that holds a library: a name with a dot in it is one already. C's own parts have other names on Linux than any rule would give them. */
	public static String library(String module, String system) {
		if (module.contains(".")) return module; if (system.equals("windows")) return module + ".dll"; if (system.equals("macos")) return "lib" + module + ".dylib";
		return "lib" + module + switch (module) { case "c", "m" -> ".so.6"; case "dl" -> ".so.2"; case "pthread" -> ".so.0"; case "rt", "util" -> ".so.1"; default -> ".so"; };
	}

	/** The system this runs on: windows, linux or macos. */
	public static String system() { var os = System.getProperty("os.name"); return os.startsWith("Windows") ? "windows" : os.startsWith("Mac") ? "macos" : "linux"; }

	public static byte[] renamed(byte[] file, UnaryOperator<String> name) {
		var in = ByteBuffer.wrap(file); var out = new ByteArrayOutputStream(file.length); var to = new DataOutputStream(out); var changed = false;
		try {
			var count = in.position(8).getShort() & 0xFFFF; to.write(file, 0, 10);
			for (int i = 1; i < count; i++) {
				var from = in.position(); var tag = in.get(); var size = switch (tag) { case 1 -> in.getShort() & 0xFFFF; case 5, 6 -> 8; case 15 -> 3; case 7, 8, 16, 19, 20 -> 2; default -> 4; };
				in.position(in.position() + size); if (tag == 5 || tag == 6) i++;          // a long or a double counts twice
				if (tag == 1) {
					var was = new DataInputStream(new ByteArrayInputStream(file, from + 1, size + 2)).readUTF(); var is = name.apply(was);
					if (!is.equals(was)) { to.writeByte(1); to.writeUTF(is); changed = true; continue; }
				}
				to.write(file, from, in.position() - from);
			}
			if (!changed) return file; to.write(file, in.position(), in.remaining()); return out.toByteArray();
		} catch (IOException e) { throw new UncheckedIOException(e); }
	}
}
