package j2llvm;

import module java.base;
import picocli.CommandLine;
import picocli.CommandLine.*;

@Command(name = "j2llvm", mixinStandardHelpOptions = true, version = "j2llvm 0.1, LLVM " + Toolchain.VERSION, sortOptions = false, description = "Compiles Java class files to a small native library or program, through LLVM. Every method marked @Export becomes a C function.")
public final class Main implements Callable<Integer> {
	@Parameters(arity = "1..*", paramLabel = "<classes>", description = "Folders or jars with the program's class files") List<Path> classes;
	@Option(names = { "-o", "--out" }, required = true, description = "The library or program to write") Path out;
	@Option(names = "--target", defaultValue = "WINDOWS_X64", description = "One of ${COMPLETION-CANDIDATES}; default ${DEFAULT-VALUE}") Target target;
	@Option(names = "--cpu", description = "The processor to compile for, in LLVM's words: x86-64-v3, znver3, or native for this machine. Default: any processor of the target") String cpu;
	@Option(names = "-O", paramLabel = "<level>", defaultValue = "2", description = "How hard LLVM optimises for speed, 0 to 3, or for size, s or z (the smallest); default ${DEFAULT-VALUE}") String level;
	@Option(names = "--entry", paramLabel = "<export>", description = "Make a program that starts at this exported method, not a library") String entry;
	@Option(names = "--heap", description = "Objects live on a heap that only grows, for a program that runs and ends: null, strings, arrays, lists, catch. Default: no heap, and what would need one is refused") boolean heap;
	@Option(names = "--main", paramLabel = "<class>", description = "Make a program that starts at main(String[]) of this class, not a library") String main;
	@Option(names = "--link", paramLabel = "<file>", description = "A library that @Import methods come from. kernel32.dll is always there") List<Path> link = List.of();
	@Option(names = "--no-messages", description = "Stop without saying why when an exception is thrown; a few hundred bytes smaller") boolean silent;
	@Option(names = "--keep", description = "Keep LLVM's text, the assembly and the object file beside the result") boolean keep;

	@Override public Integer call() throws Exception {
		if (!List.of("0", "1", "2", "3", "s", "z").contains(level)) { System.err.println("j2llvm: -O takes 0, 1, 2, 3, s or z, not " + level); return 2; }
		var b = new Build(); b.target = target; b.cpu = cpu; b.entry = entry; b.libraries = link; b.messages = !silent; b.level = level; b.keep = keep;
		b.heap = heap || main != null; b.main = main;
		try { b.run(classes, out); return 0; } catch (Refused e) {
			System.err.println(e.getMessage()); System.err.println("j2llvm: " + e.all.size() + (e.all.size() == 1 ? " problem" : " problems") + ", nothing written"); return 1;
		}
	}
	public static void main(String[] args) { System.exit(new CommandLine(new Main()).setCaseInsensitiveEnumValuesAllowed(true).execute(args)); }
}
