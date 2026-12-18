package j2llvm;

/** A system to compile for. */
public enum Target {
	WINDOWS_X64("x86_64-w64-windows-gnu", "i386pep", "x86-64"), LINUX_X64("x86_64-unknown-linux-gnu", "elf_x86_64", "x86-64"),
	WINDOWS_ARM64("aarch64-w64-windows-gnu", "arm64pe", "generic"), LINUX_ARM64("aarch64-unknown-linux-gnu", "aarch64linux", "generic");

	final String triple, emulation, cpu;
	Target(String triple, String emulation, String cpu) { this.triple = triple; this.emulation = emulation; this.cpu = cpu; }
	boolean windows() { return emulation.contains("pe"); }
	boolean arm() { return triple.startsWith("aarch64"); }
}
