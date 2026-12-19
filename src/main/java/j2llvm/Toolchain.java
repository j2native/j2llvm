package j2llvm;

import module java.base;
import module java.net.http;

/**
 * The one LLVM and the one linker this compiler works with. They are fetched from their own release the first time, never through Maven:
 * only the four files needed, out of a zip of 190 MB, each checked against the SHA-256 written here. Later runs compare a CRC32.
 */
public final class Toolchain {
	static final String RELEASE = "20261215", VERSION = "23.1.8", ZIP = "llvm-mingw-" + RELEASE + "-ucrt-x86_64", URL = "https://github.com/mstorsjo/llvm-mingw/releases/download/" + RELEASE + "/" + ZIP + ".zip";
	static final Map<String, String> SHA256 = new TreeMap<>(Map.of(
		"libLLVM-23.dll", "0d45b741eb009db0d478f3f841de6c43db01f3a3b0cecd1f08091ceccc6961ad",
		"libunwind.dll", "5ae61366d91c00382d6062f50c341f727fb7ca910fd1c72c3cc1d8423db15fb5",
		"libc++.dll", "fc83b65b85a968cb94d0286ded745684281cac76b3974bfe305fa06fcd1508c1",
		"ld.lld.exe", "73c5c9d58756c7c7a1673c5f4280f1226fafc4bbecf8e3503095e4f195e8b38e"));

	public final Path folder; final PrintStream log;

	private Toolchain(Path folder, PrintStream log) { this.folder = folder; this.log = log; }
	public Path llvm() { return folder.resolve("libLLVM-23.dll"); }
	public Path linker() { return folder.resolve("ld.lld.exe"); }

	public static Toolchain get(PrintStream log) throws IOException { return get(Path.of(System.getProperty("user.home"), "j2native", "j2llvm", "llvm-" + VERSION), log); }
	/** The files in this folder, fetched if one is missing or damaged. */
	public static Toolchain get(Path folder, PrintStream log) throws IOException {
		if (!System.getProperty("os.name").startsWith("Windows") || !System.getProperty("os.arch").equals("amd64"))
			throw new IOException("the compiler itself runs on Windows x64 only for now; it can compile for the other systems from there");
		var t = new Toolchain(folder, log); var list = folder.resolve("crc32.txt"); var known = Files.exists(list) ? Files.readAllLines(list) : List.<String>of();
		for (var f : SHA256.keySet()) if (!known.contains(f + " " + (Files.exists(folder.resolve(f)) ? crc(folder.resolve(f)) : ""))) { t.fetch(); break; }
		return t;
	}
	static long crc(Path f) throws IOException {
		var c = new CRC32();
		try (var in = FileChannel.open(f); var a = Arena.ofConfined()) { c.update(in.map(FileChannel.MapMode.READ_ONLY, 0, in.size(), a).asByteBuffer()); }
		return c.getValue();
	}

	private void fetch() throws IOException {
		Files.createDirectories(folder); var lines = new ArrayList<String>();
		try (var http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(30)).build()) {
			var zip = new RemoteZip(http, URI.create(URL));
			for (var f : SHA256.entrySet()) {
				var to = folder.resolve(f.getKey());
				if (!Files.exists(to) || !sha(Files.readAllBytes(to)).equals(f.getValue())) {
					log.println("j2llvm: fetching " + f.getKey() + " of LLVM " + VERSION + " (once)"); var bytes = zip.read(ZIP + "/bin/" + f.getKey());
					if (!sha(bytes).equals(f.getValue()))
						throw new IOException(f.getKey() + " from " + URL + " is not the file this compiler was tested with (SHA-256 " + sha(bytes) + ")");
					var part = Files.createTempFile(folder, f.getKey(), ".part"); Files.write(part, bytes); Files.move(part, to, StandardCopyOption.REPLACE_EXISTING);
				}
				lines.add(f.getKey() + " " + crc(to));
			}
		}
		Files.write(folder.resolve("crc32.txt"), lines);
	}
	static String sha(byte[] b) {
		try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b)); } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
	}
}
