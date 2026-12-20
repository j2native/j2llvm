package j2n;

import module java.base;

/**
 * A library made by j2llvm, for the JVM that calls it. The classes that {@code j2llvm --bindings} writes use this; there is no need to call it by hand.
 * The file is looked for in the folders of {@code -Dj2n.path}, then on the class path as {@code native/<system>-<processor>/<file>}. One that is
 * inside a jar is first copied to {@code ~/j2native/libraries}.
 */
public final class Library {
	private static final String PROCESSOR = System.getProperty("os.arch").equals("aarch64") ? "arm64" : "x64";
	private final SymbolLookup functions; private final Path file;

	private Library(Path file) { this.file = file; functions = SymbolLookup.libraryLookup(file, Arena.global()); }

	/** The folder of a system's libraries on the class path, such as native/windows-x64. */
	public static String folder(String system, String processor) { return "native/" + system + "-" + processor; }

	/** The library of this name that was made together with its bindings. The mark tells: it stands for all exported functions and their types. */
	public static Library of(String name, String mark, Class<?> bindings) {
		var file = Names.library(name, Names.system()); var resource = folder(Names.system(), PROCESSOR) + "/" + file; var path = System.getProperty("j2n.path", "");
		var at = Arrays.stream(path.split(Pattern.quote(File.pathSeparator))).filter(p -> !p.isEmpty()).map(p -> Path.of(p, file).toAbsolutePath()).filter(Files::exists).findFirst().orElseGet(() -> unpacked(bindings.getClassLoader() == null ? null : bindings.getClassLoader().getResource(resource), file));
		if (at == null) throw new UnsatisfiedLinkError(file + " is not there: not in -Dj2n.path" + (path.isEmpty() ? ", which is not set" : "=" + path) + ", and the class path has no " + resource);
		var r = new Library(at); if (r.functions.find(mark(mark)).isEmpty()) throw new UnsatisfiedLinkError(at + " and " + bindings.getName() + " were not made together: an exported method has changed. Compile both again"); return r;
	}
	/** The name that only a library with these exported functions has. */
	public static String mark(String mark) { return "j2n_made_with_" + mark; }

	public MethodHandle function(String name, FunctionDescriptor d) { return Linker.nativeLinker().downcallHandle(functions.findOrThrow(name), d); }
	/** A function exported as critical: it takes Java arrays too, and the garbage collector waits for it. */
	public MethodHandle critical(String name, FunctionDescriptor d) { return Linker.nativeLinker().downcallHandle(functions.findOrThrow(name), d, Linker.Option.critical(true)); }
	/** What came out of a call, as something that need not be declared. */
	public static RuntimeException failed(Throwable t) { if (t instanceof Error e) throw e; return t instanceof RuntimeException r ? r : new IllegalStateException(t); }
	@Override public String toString() { return file.toString(); }

	private static Path unpacked(URL from, String file) {
		if (from == null) return null;
		try {
			if (from.getProtocol().equals("file")) return Path.of(from.toURI()); byte[] all; try (var in = from.openStream()) { all = in.readAllBytes(); }
			var name = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(all)).substring(0, 16);
			try { return put(all, Files.createDirectories(Path.of(System.getProperty("user.home"), "j2native", "libraries", name)).resolve(file)); } catch (IOException e) { return put(all, Files.createTempDirectory("j2n").resolve(file)); }          // a home that cannot be written
		} catch (IOException e) { throw new UncheckedIOException(e); } catch (GeneralSecurityException | URISyntaxException e) { throw new IllegalStateException(e); }
	}
	/** Two programs may do this at once, and the file may be in use already: so it is written beside its place, and moved there whole. */
	private static Path put(byte[] all, Path to) throws IOException {
		if (Files.exists(to) && Arrays.equals(Files.readAllBytes(to), all)) return to; var part = Files.createTempFile(to.getParent(), "new", ".part");
		try { Files.write(part, all); Files.move(part, to, StandardCopyOption.REPLACE_EXISTING); } catch (IOException e) { if (!Files.exists(to) || !Arrays.equals(Files.readAllBytes(to), all)) throw e; } finally { Files.deleteIfExists(part); }
		return to;
	}
}
