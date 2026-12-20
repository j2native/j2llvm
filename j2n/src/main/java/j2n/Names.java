package j2n;

import module java.base;

/** Other names for the classes that a class file mentions: they are all texts in its constant pool, so nothing else has to change. */
public final class Names {
	/** Classes written with the names of TeaVM's interop library, read as if they had been written with j2n's. The same array when there are none. */
	public static byte[] ours(byte[] file) { return renamed(file, s -> s.replace("org/teavm/interop/", "j2n/")); }

	/** The file that holds a library: a name with a dot in it is one already. C's own parts have other names on Linux than any rule would give them, and on macOS they are all one library. There a framework is named with its ending: Metal.framework. */
	public static String library(String module, String system) {
		if (system.equals("macos") && module.endsWith(".framework")) return (module.contains("/") ? "" : "/System/Library/Frameworks/") + module + "/" + module.substring(module.lastIndexOf('/') + 1, module.length() - 10);
		if (module.contains(".")) return module; if (system.equals("windows")) return module + ".dll"; if (system.equals("macos")) return "lib" + switch (module) { case "c", "m", "dl", "pthread" -> "System.B"; default -> module; } + ".dylib";
		return "lib" + module + switch (module) { case "c", "m" -> ".so.6"; case "dl" -> ".so.2"; case "pthread" -> ".so.0"; case "rt", "util" -> ".so.1"; default -> ".so"; };
	}

	/**
	 * The names under which a library may have what C's headers mean by a name, the right one first. macOS keeps the old form of some functions under the
	 * plain name: stat on x64 answers with a structure that no header describes any more, and C programs get stat$INODE64 without seeing it.
	 */
	public static List<String> forms(String function, String system, boolean arm) {
		if (!system.equals("macos")) return List.of(function); if (function.equals("realpath") || function.equals("syslog")) return List.of(function + "$DARWIN_EXTSN", function);
		return arm ? List.of(function) : List.of(function + "$INODE64", function + "$1050", function);
	}

	private static final Map<String, Integer> DOTS = new HashMap<>(); static {
		var all = ("printf 1 wprintf 1 scanf 1 wscanf 1 fprintf 2 fwprintf 2 fscanf 2 fwscanf 2 sprintf 2 sscanf 2 swscanf 2 snprintf 3 swprintf 3 dprintf 2 asprintf 2 _snprintf 3 _snwprintf 3 open 2 open64 2 openat 3 openat64 3 _open 2 _wopen 2 _sopen 3 _wsopen 3 "
			+ "fcntl 2 fcntl64 2 ioctl 2 execl 2 execle 2 execlp 2 sem_open 2 shm_open 2 mq_open 2 semctl 3 syscall 1 prctl 1 ptrace 1 ulimit 1 syslog 2 err 2 errx 2 warn 1 warnx 1 "
			+ "_scprintf 1 _scwprintf 1 _cprintf 1 _cwprintf 1 _cscanf 1 _snscanf 3 _snwscanf 3 printf_s 1 wprintf_s 1 scanf_s 1 fprintf_s 2 fwprintf_s 2 fscanf_s 2 sscanf_s 2 sprintf_s 3 swprintf_s 3 _snprintf_s 4 _execl 2 _execle 2 _execlp 2 _spawnl 3 _spawnle 3 _spawnlp 3").split(" ");
		for (int i = 0; i < all.length; i += 2) DOTS.put(all[i], Integer.parseInt(all[i + 1]));
	}
	private static final Pattern OWN = Pattern.compile("|c|System|libc\\..*|libSystem\\..*|(msvcrt|ucrtbase)(\\.dll)?|api-ms-win-crt-.*");
	/** How many arguments stand before the dots of a function in C's own library that takes any number of them, as printf(format, ...) does. It is -1 for a function without dots, and for one of another library. */
	public static int dots(String function, String module) {
		if (function.equals("swprintf") && module.startsWith("msvcrt")) return 2;          // there it is the old one, which is not told how much room there is
		return OWN.matcher(module).matches() ? DOTS.getOrDefault(function, -1) : -1;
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
