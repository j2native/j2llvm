package j2llvm;

import module java.base;

/** A system to compile for. */
public enum Target {
	WINDOWS_X64("x86_64-w64-windows-gnu", "i386pep", "x86-64"), LINUX_X64("x86_64-unknown-linux-gnu", "elf_x86_64", "x86-64"),
	WINDOWS_ARM64("aarch64-w64-windows-gnu", "arm64pe", "generic"), LINUX_ARM64("aarch64-unknown-linux-gnu", "aarch64linux", "generic");

	final String triple, emulation, cpu;
	Target(String triple, String emulation, String cpu) { this.triple = triple; this.emulation = emulation; this.cpu = cpu; }
	boolean windows() { return emulation.contains("pe"); }
	boolean arm() { return triple.startsWith("aarch64"); }
	/** windows or linux, and with the processor: windows-x64, as the folder is called that the JVM looks in. */
	public String system() { return windows() ? "windows" : "linux"; }
	public String title() { return name().toLowerCase(Locale.ROOT).replace('_', '-'); }
	/** The system of this name, however it is written: windows-x64, WINDOWS_X64. */
	public static Target of(String title) { for (var t : values()) if (t.title().equalsIgnoreCase(title.strip().replace('_', '-'))) return t; throw new IllegalArgumentException("no system is called " + title + "; there are " + all()); }
	static String all() { return Arrays.stream(values()).map(Target::title).collect(Collectors.joining(", ")); }
	/** What starts a program that uses C's library on Linux. */
	String loader() { return arm() ? "/lib/ld-linux-aarch64.so.1" : "/lib64/ld-linux-x86-64.so.2"; }
	/** The system this runs on. */
	public static Target host() {
		var arm = System.getProperty("os.arch").equals("aarch64");
		return System.getProperty("os.name").startsWith("Windows") ? arm ? WINDOWS_ARM64 : WINDOWS_X64 : arm ? LINUX_ARM64 : LINUX_X64;
	}
}
