package j2llvm;

import module java.base;
import picocli.CommandLine;
import picocli.CommandLine.*;

@Command(name = "j2llvm", mixinStandardHelpOptions = true, versionProvider = Main.Version.class, sortOptions = false, description = "Compiles Java to a small native library or program, through LLVM. Every method marked @Export becomes a C function.")
public final class Main implements Callable<Integer> {
	@Parameters(arity = "1..*", paramLabel = "<program>", description = "Java sources, or folders of them; or class files: folders or jars") List<Path> program;
	@Option(names = { "-cp", "--class-path" }, paramLabel = "<path>", description = "Libraries of Java, folders or jars, as for javac. Only the classes the program uses are compiled") String classpath;
	@Option(names = { "-o", "--out" }, required = true, description = "The library or program to write. A name that ends in .o or .obj gives an object file, for a C compiler to link") Path out;
	@Option(names = "--target", paramLabel = "<system>", description = "windows-x64, windows-arm64, linux-x64, linux-arm64, macos-x64 or macos-arm64; default: the system this runs on") String target;
	@Option(names = "--cpu", description = "The processor to compile for, in LLVM's words: x86-64-v3, znver3, or native for this machine. Default: any processor of the target") String cpu;
	@Option(names = "-O", paramLabel = "<level>", defaultValue = "2", description = "How hard LLVM optimises for speed, 0 to 3, or for size, s or z (the smallest); default ${DEFAULT-VALUE}") String level;
	@Option(names = "--bindings", paramLabel = "<folder>", description = "Write the Java classes through which the JVM calls this library. For Shapes it is ShapesNative, in the same package, with the same methods") Path bindings;
	@Option(names = "--watch", description = "Stay, and build again whenever the program changes") boolean watch;
	@Option(names = "--entry", paramLabel = "<export>", description = "Make a program that starts at this exported method, not a library") String entry;
	@Option(names = "--heap", description = "Objects live on a heap that only grows, for a program that runs and ends: null, strings, arrays, lists, catch. Default: no heap, and what would need one is refused") boolean heap;
	@Option(names = "--main", paramLabel = "<class>", description = "Make a program that starts at main(String[]) of this class, not a library") String main;
	@Option(names = "--link", paramLabel = "<file>", description = "A library that @Import methods come from, when @Import itself does not name it: a file, or the name of one that is part of this Windows, such as ucrtbase. kernel32.dll is always there, and on Linux and macOS C's own library") List<Path> link = List.of();
	@Option(names = "--no-messages", description = "Stop without saying why when an exception is thrown; a few hundred bytes smaller") boolean silent;
	@Option(names = "--keep", description = "Keep LLVM's text, the assembly and the object file beside the result") boolean keep;

	static final class Version implements IVersionProvider {
		@Override public String[] getVersion() { var v = Main.class.getPackage().getImplementationVersion(); return new String[] { "j2llvm " + (v == null ? "in development" : v) + ", LLVM " + Toolchain.VERSION }; }
	}

	@Override public Integer call() throws Exception {
		if (!List.of("0", "1", "2", "3", "s", "z").contains(level)) { System.err.println("j2llvm: -O takes 0, 1, 2, 3, s or z, not " + level); return 2; }
		var b = new Build(); try { if (target != null) b.target = Target.of(target); } catch (IllegalArgumentException e) { System.err.println("j2llvm: " + e.getMessage()); return 2; } b.cpu = cpu; b.entry = entry; b.libraries = link; b.messages = !silent; b.level = level; b.keep = keep; b.bindings = bindings; b.heap = heap; b.main = main; if (classpath != null) b.classpath = Arrays.stream(classpath.split(Pattern.quote(File.pathSeparator))).filter(p -> !p.isEmpty()).map(Path::of).toList();
		if (!watch) return build(b) ? 0 : 1; new Watch(program, () -> b.used, () -> { if (build(b)) System.err.println(out.getFileName() + " in " + b.took); }, () -> false).run(); return 0;
	}
	private boolean build(Build b) {
		try { b.run(program, out); return true; }
		catch (Refused e) { System.err.println(e.getMessage()); System.err.println("j2llvm: " + e.all.size() + (e.all.size() == 1 ? " problem" : " problems") + ", nothing written"); }
		catch (Sources.Wrong e) { System.err.println(e.getMessage()); } catch (IllegalArgumentException | IOException e) { System.err.println("j2llvm: " + (e.getMessage() == null ? e : e.getMessage())); } catch (RuntimeException e) { e.printStackTrace(); }
		return false;
	}
	public static void main(String[] args) { System.exit(new CommandLine(new Main()).execute(args)); }
}
