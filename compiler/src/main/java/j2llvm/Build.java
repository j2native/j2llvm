package j2llvm;

import module java.base;
import j2n.Library;

/** One run of the compiler: Java sources or class files in, a library or a program out. */
public final class Build {
	public Target target = Target.host();
	public String cpu, entry, main, level = "2";
	public boolean messages = true, keep, heap;
	public List<Path> libraries = new ArrayList<>(); public Path bindings;          // bindings: the folder for the classes through which the JVM calls a library
	/** Libraries of Java, folders or jars: the program gets the classes of them that it mentions. */
	public List<Path> classpath = List.of();
	public PrintStream log = System.err;
	public String took;
	/** The sources of the last run, when it was given sources. */
	public Set<Path> used = Set.of();

	/**
	 * LLVM's own pipeline, after a first clean-up of the jumps: javac writes x < 0 ? 0 : x > 255 ? 255 : x as three jumps to one place, and unless
	 * those become choices before anything else runs, LLVM does not see the minimum and the maximum in them.
	 */
	static String passes(String level) { return (level.equals("0") ? "" : "function(sroa,early-cse,simplifycfg),") + "default<O" + (small(level).isEmpty() ? level : "2") + ">"; }
	private static String small(String level) { return switch (level) { case "s" -> "optsize"; case "z" -> "optsize minsize"; default -> ""; }; }

	/** Compiles everything below the given folders, jars and files into 'out'. With an entry or a main class the result is a program, without one a library. */
	public void run(List<Path> program, Path out) throws IOException {
		var t0 = System.nanoTime(); var read = Sources.read(program, classpath, main); used = read.used(); var t1 = System.nanoTime(); var first = entry; var c = compiler(read.classes()); c.doors.foreign.addAll(read.taken());
		var part = part(out); if (part && (entry != null || main != null)) throw new IllegalArgumentException(out.getFileName() + " is an object file, a part of something else, and has no start of its own");
		if (main != null) first = c.doors.main(main); var ir = c.compile(); var start = first == null ? null : c.doors.entry(first); if (!part) ir += begin(start);
		if (bindings != null) { if (start != null) throw new IllegalArgumentException("bindings are for a library, and this is a program"); ir += "@" + Library.mark(Bindings.mark(c.doors.exports)) + " = " + (target.windows() ? "dllexport " : "") + "constant i8 1\n"; }
		var tools = Toolchain.get(log); var t2 = System.nanoTime(); if (out.toAbsolutePath().getParent() != null) Files.createDirectories(out.toAbsolutePath().getParent());
		if (part) { Files.write(out, object(tools, target.linux() ? Start.inside(ir, target) : ir, false)); if (bindings != null) Bindings.write(c.w, c.doors.exports, Bindings.name(out), bindings); took = ms(t0, System.nanoTime()) + " ms"; return; }
		try (var link = new Linking(this, tools, out)) {
			var code = object(tools, ir, false); link.add(".o", code); var missing = missing(code); link.c = target.linux() && (Support.outside(missing) || !libraries.isEmpty());
			var more = Support.text(missing, target, !target.linux() ? "" : Start.text(missing, target, start, link.c)); if (more != null) link.add(".rt.o", object(tools, more, false));
			if (keep) { link.keep(".ll", ir.getBytes(StandardCharsets.UTF_8)); link.keep(".s", object(tools, ir, true)); }
			var t3 = System.nanoTime(); link.run(start, c.modules); if (bindings != null) Bindings.write(c.w, c.doors.exports, Bindings.name(out), bindings);
			took = "%d ms: %s%d to LLVM's text, %d in LLVM, %d linking".formatted(ms(t0, System.nanoTime()), used.isEmpty() ? "" : "javac " + ms(t0, t1) + ", ", ms(t1, t2), ms(t2, t3), ms(t3, System.nanoTime()));
		}
	}
	/** Whether this is to be an object file, for a C compiler to link with its own. What C's library and its compiler bring is left to them: memcpy, and the start of a library. */
	private static boolean part(Path file) { var n = file.getFileName().toString(); return n.endsWith(".o") || n.endsWith(".obj"); }
	/** What the linker would look for in vain unless the runtime brings it, for the program and for the object files that are linked with it. */
	private Set<String> missing(byte[] code) throws IOException {
		if (target.mac()) return Set.of(); var r = new TreeSet<>(Support.missing(code)); for (var l : libraries) if (part(l) && Files.exists(l)) {
			var o = Files.readAllBytes(l); r.addAll(Support.missing(o)); if (Support.early(o, entry == null && main == null)) throw new IllegalArgumentException(l.getFileName() + " has code that C runs before main, as a constructor of C++ is, and here nobody would run it");
		}
		return r;
	}
	private static long ms(long from, long to) { return (to - from) / 1_000_000; }
	byte[] object(Toolchain tools, String ir, boolean assembly) { return Llvm.compile(tools.llvm(), ir, target, cpu == null ? target.cpu : cpu, passes(level), assembly); }
	private Compiler compiler(List<byte[]> classes) {
		var c = new Compiler(classes, target, messages, heap || main != null); c.fused |= cpu != null && !cpu.equals("x86-64") && !cpu.equals("x86-64-v2"); c.small = small(level); c.library = entry == null && main == null; return c;
	}
	/** On Windows a library has to have a method that is called when it is loaded. There and on macOS what a program's first method gives is its exit code. */
	private String begin(Doors.Entry first) {
		if (target.linux()) return ""; if (first == null) return target.mac() ? "" : "define i32 @DllMain(ptr %module, i32 %why, ptr %reserved) {\n  ret i32 1\n}\n";
		var line = first.takes() ? "i32 %n, ptr %all" : ""; return first.gives() ? "" : "define i32 @" + Start.BEGIN + "(" + line + ") #0 {\n  call void @\"" + first.name() + "\"(" + line + ")\n  ret i32 0\n}\n";
	}
}
