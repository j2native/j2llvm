package j2llvm;

import module java.base;
import module java.net.http;

/**
 * The one LLVM and the one linker this compiler works with, the same version on every system it runs on. They are fetched from their own release the
 * first time, never through Maven, and checked against the SHA-256 written here. Later runs compare a CRC32. On Windows only the six files needed are
 * read out of a zip of 190 MB. On Linux and macOS the release is a tar.xz, so it is fetched whole, and tar takes the files out of it.
 */
public final class Toolchain {
	static final String RELEASE = "20261215", VERSION = "23.1.8", URL = "https://github.com/mstorsjo/llvm-mingw/releases/download/" + RELEASE + "/";

	/** The systems the compiler runs on: the archive with its LLVM, what that is checked against, and where LLVM and the linker are in it. */
	enum Host {
		WINDOWS_X64("ucrt-x86_64", null, "libLLVM-23.dll", "ld.lld.exe"),
		WINDOWS_ARM64("ucrt-aarch64", null, "libLLVM-23.dll", "ld.lld.exe"),
		LINUX_X64("ucrt-ubuntu-22.04-x86_64", "7f4e94c4c3a22644d55d161c15c3c0cb4aae2373a83af87e460bb8c0af7058be", "lib/libLLVM.so.23.1", "bin/lld"),
		LINUX_ARM64("ucrt-ubuntu-22.04-aarch64", "8285046ceb5fb848bcdb8db2bdaef075725453b128ab339f8d4498140dd62eb5", "lib/libLLVM.so.23.1", "bin/lld"),
		MACOS("ucrt-macos-universal", "b4351e7d29b9b0a706802a29e9006b0c617e06608d8d781d521d463c783bf46c", "lib/libLLVM.23.1.dylib", "bin/lld");

		final String archive, sha256, llvm, linker;
		Host(String archive, String sha256, String llvm, String linker) { this.archive = "llvm-mingw-" + RELEASE + "-" + archive; this.sha256 = sha256; this.llvm = llvm; this.linker = linker; }

		static Host here() throws IOException {
			var os = System.getProperty("os.name"); var arm = System.getProperty("os.arch").equals("aarch64"); var x64 = System.getProperty("os.arch").equals("amd64") || System.getProperty("os.arch").equals("x86_64");
			if (os.startsWith("Windows") && x64) return WINDOWS_X64;
			if (os.startsWith("Windows") && arm) return WINDOWS_ARM64;
			if (os.startsWith("Linux") && x64) return LINUX_X64;
			if (os.startsWith("Linux") && arm) return LINUX_ARM64;
			if (os.startsWith("Mac")) return MACOS;
			throw new IOException("no LLVM is known for " + os + " on " + System.getProperty("os.arch"));
		}
		/** What the files are checked against, each by itself; null where the whole archive is checked. The programs are in its folder bin. */
		Map<String, String> files() {
			return switch (this) {
				case WINDOWS_X64 -> new TreeMap<>(Map.of(
					"libLLVM-23.dll", "0d45b741eb009db0d478f3f841de6c43db01f3a3b0cecd1f08091ceccc6961ad",
					"libunwind.dll", "5ae61366d91c00382d6062f50c341f727fb7ca910fd1c72c3cc1d8423db15fb5",
					"libc++.dll", "fc83b65b85a968cb94d0286ded745684281cac76b3974bfe305fa06fcd1508c1",
					"ld.lld.exe", "73c5c9d58756c7c7a1673c5f4280f1226fafc4bbecf8e3503095e4f195e8b38e",
					kernel32(Target.WINDOWS_X64), X64_NAMES, kernel32(Target.WINDOWS_ARM64), ARM64_NAMES));
				case WINDOWS_ARM64 -> new TreeMap<>(Map.of(
					"libLLVM-23.dll", "45ece33afb33aec6668921ef6670f734895130b2eec54680bc8f1261afc4c14e",
					"libunwind.dll", "7dfdf7ea4d3a353303d821fb62bd69137e49b1f339eafeb6691b358bdd332419",
					"libc++.dll", "8e3823e7aa149ce8df811d68e63573bc81a45c32424ea91788b9c0c0563fd6cb",
					"ld.lld.exe", "8b4d34b4f32954a59e2bba16f42420ea4c2938678fc1c87e11b5d7837fbfb867",
					kernel32(Target.WINDOWS_X64), X64_NAMES, kernel32(Target.WINDOWS_ARM64), ARM64_NAMES));
				default -> null;
			};
		}
		private static final String X64_NAMES = "8456dab9d9262b5d50359da732fd7b82c80bf213bada3bc0c6e9d30b04a93d43", ARM64_NAMES = "ded85d2c04013df45d6bf266ec6f2b462993c2de8d0f920b1e0bb6fd5484aa39";
		/** The names kernel32.dll exports, for building a Windows library where there is no Windows. */
		static String kernel32(Target t) { return (t.arm() ? "aarch64" : "x86_64") + "-w64-mingw32/lib/libkernel32.a"; }
		Collection<String> needed() { return files() != null ? files().keySet() : List.of(llvm, linker, kernel32(Target.WINDOWS_X64), kernel32(Target.WINDOWS_ARM64)); }
	}

	public final Path folder; final PrintStream log; final Host host;

	private Toolchain(Path folder, PrintStream log, Host host) { this.folder = folder; this.log = log; this.host = host; }
	public Path llvm() { return folder.resolve(host.llvm); }
	public Path linker() { return folder.resolve(host.linker); }
	/** What everything for Windows is linked with: the system's own kernel32.dll, or the list of its names that comes with LLVM. */
	Path kernel32(Target target) { var real = system(target, "kernel32.dll"); return real != null ? real : folder.resolve(Host.kernel32(target)); }

	/** The real library of this name, when this is a Windows of the kind that is compiled for. */
	Path system(Target target, String library) { return host == Host.WINDOWS_X64 && !target.arm() ? part(library) : null; }
	/** The library of this name that is part of this Windows, whatever processor it is for; null where there is none. */
	Path part(String library) { var f = folder32().resolve(library); return Files.isRegularFile(f) ? f : null; }
	private static Path folder32() { return Path.of(System.getenv().getOrDefault("SystemRoot", "C:\\Windows"), "System32"); }

	private static Toolchain known;          // looked at once, for as long as this JVM lives
	public static synchronized Toolchain get(PrintStream log) throws IOException { return known != null ? known : (known = get(Path.of(System.getProperty("user.home"), "j2native", "j2llvm", "llvm-" + VERSION), log)); }
	/** The files in this folder, fetched if one is missing or damaged. */
	public static Toolchain get(Path folder, PrintStream log) throws IOException {
		var t = new Toolchain(folder, log, Host.here()); var list = folder.resolve("crc32.txt"); var known = Files.exists(list) ? Files.readAllLines(list) : List.<String>of();
		for (var f : t.host.needed()) if (!known.contains(f + " " + (Files.exists(folder.resolve(f)) ? crc(folder.resolve(f)) : ""))) { t.fetch(); break; }
		return t;
	}
	static long crc(Path f) throws IOException {
		var c = new CRC32();
		try (var in = FileChannel.open(f); var a = Arena.ofConfined()) { c.update(in.map(FileChannel.MapMode.READ_ONLY, 0, in.size(), a).asByteBuffer()); }
		return c.getValue();
	}

	private void fetch() throws IOException {
		Files.createDirectories(folder);
		try (var http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(30)).build()) { if (host.files() == null) archive(http); else files(http); }
		var lines = new ArrayList<String>(); for (var f : host.needed()) lines.add(f + " " + crc(folder.resolve(f)));
		Files.write(folder.resolve("crc32.txt"), lines);
	}
	private void files(HttpClient http) throws IOException {
		var zip = new RemoteZip(http, URI.create(URL + host.archive + ".zip"));
		for (var f : host.files().entrySet()) {
			var to = folder.resolve(f.getKey()); if (Files.exists(to) && sha(Files.readAllBytes(to)).equals(f.getValue())) continue;
			log.println("j2llvm: fetching " + to.getFileName() + " of LLVM " + VERSION + " (once)"); var bytes = zip.read(host.archive + (f.getKey().contains("/") ? "/" : "/bin/") + f.getKey()); Files.createDirectories(to.getParent());
			if (!sha(bytes).equals(f.getValue())) throw wrong(f.getKey(), sha(bytes));
			var part = Files.createTempFile(folder, "llvm", ".part"); Files.write(part, bytes); Files.move(part, to, StandardCopyOption.REPLACE_EXISTING);
		}
	}
	private void archive(HttpClient http) throws IOException {
		log.println("j2llvm: fetching LLVM " + VERSION + " (once)"); var name = host.archive + ".tar.xz"; var part = Files.createTempFile(folder, "llvm", ".part");
		try {
			var r = http.send(HttpRequest.newBuilder(URI.create(URL + name)).header("User-Agent", "j2llvm").timeout(Duration.ofMinutes(20)).build(), HttpResponse.BodyHandlers.ofFile(part));
			if (r.statusCode() != 200) throw new IOException("the server answered " + r.statusCode() + " for " + name);
			if (!sha(Files.readAllBytes(part)).equals(host.sha256)) throw wrong(name, sha(Files.readAllBytes(part)));
			var c = new ArrayList<>(List.of("tar", "-xJf", part.toString(), "-C", folder.toString(), "--strip-components=1")); for (var f : host.needed()) c.add(host.archive + "/" + f);
			var p = new ProcessBuilder(c).redirectErrorStream(true).start(); var said = new String(p.getInputStream().readAllBytes());
			if (p.waitFor() != 0) throw new IOException("tar could not open " + name + " (it needs xz): " + said);
		} catch (InterruptedException e) { throw new InterruptedIOException(); } finally { Files.deleteIfExists(part); }
	}
	private static IOException wrong(String file, String sha) { return new IOException(file + " from " + URL + " is not the file this compiler was tested with (SHA-256 " + sha + ")"); }
	static String sha(byte[] b) {
		try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b)); } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
	}
}
