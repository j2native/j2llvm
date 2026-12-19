package j2llvm;

import module java.base;

/** One run of the compiler: class files in, a library or a program out. */
public final class Build {
	public Target target = Target.WINDOWS_X64;
	public String cpu, entry, main, level = "2";
	public boolean messages = true, keep, heap;
	public List<Path> libraries = new ArrayList<>();
	public PrintStream log = System.err;
	public String took;

	/**
	 * LLVM's own pipeline, after a first clean-up of the jumps: javac writes x < 0 ? 0 : x > 255 ? 255 : x as three jumps to one place, and unless
	 * those become choices before anything else runs, LLVM does not see the minimum and the maximum in them.
	 */
	static String passes(String level) { return (level.equals("0") ? "" : "function(sroa,early-cse,simplifycfg),") + "default<O" + (small(level).isEmpty() ? level : "2") + ">"; }
	private static String small(String level) { return switch (level) { case "s" -> "optsize"; case "z" -> "optsize minsize"; default -> ""; }; }

	/** Compiles every class below the given folders (or jars) into 'out'. With an entry the result is a program, without one a library. */
	public void run(List<Path> classes, Path out) throws IOException {
		var t0 = System.nanoTime(); var ir = compiler(classes).compile() + start(); var tools = Toolchain.get(log); var t1 = System.nanoTime();
		if (keep) Files.writeString(beside(out, ".ll"), ir);
		var processor = cpu == null ? target.cpu : cpu; var passes = passes(level);
		var object = beside(out, ".o");
		var code = Llvm.compile(tools.llvm(), ir, target, processor, passes, false);
		Files.write(object, code);
		var more = Support.text(Support.missing(code), target);
		var support = beside(out, ".rt.o");
		if (more != null) Files.write(support, Llvm.compile(tools.llvm(), more, target, processor, passes, false));
		var t2 = System.nanoTime(); if (keep) Files.write(beside(out, ".s"), Llvm.compile(tools.llvm(), ir, target, processor, passes, true));
		try {
			link(tools, more == null ? List.of(object) : List.of(object, support), out);
		} finally { if (!keep) { Files.deleteIfExists(object); Files.deleteIfExists(support); } }
		took = "%d ms: %d to LLVM's text, %d in LLVM, %d linking".formatted((System.nanoTime() - t0) / 1_000_000, (t1 - t0) / 1_000_000, (t2 - t1) / 1_000_000, (System.nanoTime() - t2) / 1_000_000);
	}
	private Compiler compiler(List<Path> classes) throws IOException {
		var c = new Compiler(read(classes), target, messages, heap); c.fused |= cpu != null && !cpu.equals("x86-64") && !cpu.equals("x86-64-v2"); c.small = small(level);
		if (main != null) entry = c.doors.main(main); return c;
	}
	private static Path beside(Path out, String end) { return out.resolveSibling(out.getFileName() + end); }
	private String start() { return entry == null && target.windows() ? "define i32 @DllMain(ptr %module, i32 %why, ptr %reserved) {\n  ret i32 1\n}\n" : ""; }

	static List<byte[]> read(List<Path> places) throws IOException {
		var r = new ArrayList<byte[]>();
		for (var p : places) if (Files.isDirectory(p)) try (var all = Files.walk(p)) {
			for (var f : all.filter(f -> f.toString().endsWith(".class")).sorted().toList()) r.add(Files.readAllBytes(f));
		}
			else try (var zip = FileSystems.newFileSystem(p)) { r.addAll(read(List.of(zip.getPath("/")))); }
		return r;
	}

	private void link(Toolchain tools, List<Path> objects, Path out) throws IOException {
		var c = new ArrayList<>(List.of(tools.linker().toString(), "-m", target.emulation, "-s", "--gc-sections", "-o", out.toString()));
		if (entry == null) c.add("--shared");
		if (target.windows()) c.addAll(entry == null ? List.of("-e", "DllMain", "--no-insert-timestamp") : List.of("-e", entry, "--subsystem", "console", "--no-insert-timestamp")); else if (entry != null) c.addAll(List.of("-e", entry));
		objects.forEach(o -> c.add(o.toString())); for (var l : libraries) c.add(l.toString());
		if (target.windows() && !target.arm()) c.add(Path.of(System.getenv().getOrDefault("SystemRoot", "C:\\Windows"), "System32", "kernel32.dll").toString());
		var p = new ProcessBuilder(c).redirectErrorStream(true).start(); var said = new String(p.getInputStream().readAllBytes());
		try { if (p.waitFor() != 0) throw new IOException("linking failed: " + said); } catch (InterruptedException e) { throw new InterruptedIOException(); }
	}
}
