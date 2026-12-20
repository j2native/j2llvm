package j2llvm;

import module java.base;

/** From object files to a library or a program, with lld. Everything on the way there lies in a folder of its own beside the result, and is gone afterwards. */
final class Linking implements AutoCloseable {
	private final Build b; private final Toolchain tools; private final Path out, folder; private final List<String> objects = new ArrayList<>();
	boolean c;          // on Linux: something is asked of C's library

	Linking(Build b, Toolchain tools, Path out) throws IOException { this.b = b; this.tools = tools; this.out = out.toAbsolutePath(); folder = Files.createTempDirectory(this.out.getParent(), ".j2llvm"); }

	private String file(String name, byte[] content) throws IOException { var f = folder.resolve(name); Files.write(f, content); return f.toString(); }
	void add(String end, byte[] object) throws IOException { objects.add(file("program" + end, object)); if (b.keep) keep(end, object); }
	void keep(String end, byte[] content) throws IOException { Files.write(out.resolveSibling(out.getFileName() + end), content); }

	void run(Doors.Entry first, Map<String, String> modules) throws IOException {
		var begin = first == null ? null : first.gives() ? first.name() : Start.BEGIN; var made = link(begin, modules);
		if (b.target.windows() && first != null) {          // only what was linked tells whether C's library is in use: then once more, and C hears of it
			var told = Start.told(Support.libraries(Files.readAllBytes(made))); if (!told.isEmpty()) { objects.add(file("c.o", b.object(tools, Start.withC(b.target, begin, told.keySet()), false))); for (var f : told.entrySet()) objects.add(file(f.getKey() + ".a", ImportLibrary.of(b.target, f.getValue(), List.of(f.getKey())))); made = link(Start.WITH_C, modules); }
		}
		put(made);
	}
	private Path link(String begin, Map<String, String> modules) throws IOException {
		var made = folder.resolve(out.getFileName()); var t = b.target; var library = begin == null; if (t.mac()) return run(mac(made, begin, modules), made);
		var all = new ArrayList<>(List.of(tools.linker().toString(), "-flavor", "gnu", "-m", t.emulation, "-s", "--gc-sections", "-o", made.toString())); if (library) all.add("--shared");
		if (t.windows()) all.addAll(library ? List.of("-e", "DllMain", "--no-insert-timestamp") : List.of("-e", begin, "--subsystem", "console", "--no-insert-timestamp"));
		else all.addAll(library ? List.of("-z", "defs") : c ? List.of("-pie", "--dynamic-linker", t.loader()) : List.of("-static"));
		all.addAll(objects); for (var l : b.libraries) all.add(t.windows() ? given(l) : l.toString());
		if (t.windows()) windows(all, modules); else if (c) { all.addAll(List.of("--start-lib", file("brought.o", b.object(tools, Brought.text(t), false)), "--end-lib", "--as-needed")); for (var s : Stub.of(t, modules).entrySet()) all.add(file(s.getKey(), s.getValue())); }
		return run(all, made);
	}
	private Path run(List<String> all, Path made) throws IOException {
		var p = new ProcessBuilder(all).redirectErrorStream(true).start(); var said = new String(p.getInputStream().readAllBytes()).replace(folder + File.separator, "");
		try { if (p.waitFor() != 0) throw new IOException("linking failed: " + said); } catch (InterruptedException e) { throw new InterruptedIOException(); } return made;
	}
	/** A library given by hand: a file, or only the name of one that is part of Windows. That one is asked what it has, and the answer holds for the other processor as well. */
	private String given(Path library) throws IOException {
		if (library.getNameCount() > 1 || library.isAbsolute() || Files.exists(library)) return library.toString(); var name = j2n.Names.library(library.toString(), "windows").toLowerCase(Locale.ROOT); var real = tools.system(b.target, name); if (real != null) return real.toString();
		var here = tools.part(name); if (here == null) throw new IOException(library + " is no file, and no library of this name is part of this system. On a system that is not Windows the @Import has to name it: module = \"" + name.replaceAll("\\.dll$", "") + "\""); return file("given-" + name + ".a", ImportLibrary.of(b.target, name, Support.exports(Files.readAllBytes(here))));
	}
	/** For macOS, where a file says of every library in which place it is. For one that is named without a folder it is the folder of the program, and then those where macOS looks itself. */
	private List<String> mac(Path made, String begin, Map<String, String> modules) throws IOException {
		var all = new ArrayList<>(List.of(tools.linker().toString(), "-flavor", "darwin", "-arch", b.target.emulation, "-platform_version", "macos", Target.MACOS, Target.MACOS, "-dead_strip", "-x", "-o", made.toString().replace(File.separatorChar, '/')));          // with a \ in it lld writes the whole path into the signature, for everybody to read
		all.addAll(begin == null ? List.of("-dylib", "-install_name", "@rpath/" + made.getFileName()) : List.of("-e", "_" + begin, "-no_exported_symbols")); all.addAll(objects); for (var l : b.libraries) all.add(l.toString());
		var libraries = MacLibrary.of(b.target, modules); if (libraries.keySet().stream().anyMatch(l -> l.startsWith("@rpath/"))) for (var f : List.of("@loader_path", "/usr/local/lib", "/usr/lib")) all.addAll(List.of("-rpath", f));
		var i = 0; for (var l : libraries.values()) all.add(file(i++ + ".tbd", l)); return all;
	}
	/** The libraries that the @Import methods name, and kernel32 always. On Windows itself the real ones tell the linker which functions they have. */
	private void windows(List<String> all, Map<String, String> modules) throws IOException {
		var by = new TreeMap<String, List<String>>(); modules.forEach((f, m) -> { if (!m.isEmpty()) by.computeIfAbsent(j2n.Names.library(m, "windows").toLowerCase(Locale.ROOT), _ -> new ArrayList<>()).add(f); }); by.remove("kernel32.dll");
		for (var m : by.entrySet()) { var real = tools.system(b.target, m.getKey()); all.add(real != null ? real.toString() : file(m.getKey() + ".a", ImportLibrary.of(b.target, m.getKey(), m.getValue()))); }
		all.add(tools.kernel32(b.target).toString());
	}

	/** To its place, whole. Windows does not replace a library that some program is using, but lets it be renamed: so a new one can be built while the old one is at work. */
	private void put(Path made) throws IOException {
		var name = out.getFileName() + ".old"; try (var all = Files.newDirectoryStream(out.getParent(), f -> f.getFileName().toString().startsWith(name))) { for (var f : all) try { Files.delete(f); } catch (IOException e) { /* still in use */ } }
		try { patiently(() -> Files.move(made, out, StandardCopyOption.REPLACE_EXISTING)); } catch (IOException e) {
			if (!Files.isRegularFile(out)) throw e; var old = out.resolveSibling(name + System.nanoTime()); Files.move(out, old); try { Files.move(made, out); } catch (IOException x) { Files.move(old, out); throw x; }
		}
	}
	private interface Step { void run() throws IOException; }
	/** A virus scanner looks at every new file, and for that moment nobody else may move or delete it. */
	private static void patiently(Step s) throws IOException { for (int i = 0; ; i++) try { s.run(); return; } catch (IOException e) { if (i == 4) throw e; try { Thread.sleep(10 << i); } catch (InterruptedException x) { throw new InterruptedIOException(); } } }
	/** What is made is made: a folder that cannot be deleted is no reason to fail. */
	@Override public void close() { try { patiently(() -> { try (var all = Files.walk(folder)) { for (var f : all.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(f); } }); } catch (IOException e) { b.log.println("j2llvm: " + folder + " could not be deleted: " + e.getMessage()); } }
}
