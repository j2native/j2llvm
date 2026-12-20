package j2llvm;

import module java.base;

/** A system to compile for. */
public enum Target {
	WINDOWS_X64("x86_64-w64-windows-gnu", "i386pep", "x86-64"), LINUX_X64("x86_64-unknown-linux-gnu", "elf_x86_64", "x86-64"),
	WINDOWS_ARM64("aarch64-w64-windows-gnu", "arm64pe", "generic"), LINUX_ARM64("aarch64-unknown-linux-gnu", "aarch64linux", "generic"),
	MACOS_X64("x86_64-apple-macosx" + Target.MACOS, "x86_64", "x86-64-v2"), MACOS_ARM64("arm64-apple-macosx" + Target.MACOS, "arm64", "apple-m1");

	/** The oldest macOS that a program runs on: the first that there is for both processors. */
	static final String MACOS = "11.0";
	final String triple, emulation, cpu;          // emulation: the linker's word for the system
	Target(String triple, String emulation, String cpu) { this.triple = triple; this.emulation = emulation; this.cpu = cpu; }
	boolean windows() { return name().startsWith("WINDOWS"); }
	boolean linux() { return name().startsWith("LINUX"); }
	boolean mac() { return name().startsWith("MACOS"); }
	boolean arm() { return name().endsWith("ARM64"); }
	/** windows, linux or macos, and with the processor: windows-x64, as the folder is called that the JVM looks in. */
	public String system() { return title().substring(0, title().indexOf('-')); }
	public String title() { return name().toLowerCase(Locale.ROOT).replace('_', '-'); }
	/** The system of this name, however it is written: windows-x64, WINDOWS_X64. */
	public static Target of(String title) { for (var t : values()) if (t.title().equalsIgnoreCase(title.strip().replace('_', '-'))) return t; throw new IllegalArgumentException("no system is called " + title + "; there are " + all()); }
	static String all() { return Arrays.stream(values()).map(Target::title).collect(Collectors.joining(", ")); }
	/** What starts a program that uses C's library on Linux. */
	String loader() { return arm() ? "/lib/ld-linux-aarch64.so.1" : "/lib64/ld-linux-x86-64.so.2"; }
	/** The system this runs on. */
	public static Target host() { return of(j2n.Names.system() + (System.getProperty("os.arch").equals("aarch64") ? "-arm64" : "-x64")); }
}
