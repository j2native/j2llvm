import j2n.*;

/** C functions by their name, on both sides: compiled, and on the JVM through j2n.Loader. */
public class Calls {
	@Import(name = "GetCurrentProcessId") static native int pid();
	@Import(name = "lstrlenW", module = "kernel32") static native int length(Address text);
	@Import(name = "MulDiv") static native int scaled(int a, int b, int c);
	@Import(name = "GetModuleHandleW") static native Address module(Address name);
	@Import(name = "GetProcAddress") static native Address find(Address module, Address name);
	static abstract class Scale extends Function { abstract int by(int a, int b, int c); }

	@Export(name = "process") static int process() { return pid(); }
	@Export(name = "measured") static int measured(Address p, int n) { n &= 255; for (int i = 0; i < n; i++) p.add(i * 2).putChar('x'); p.add(n * 2).putChar('\0'); return length(p); }
	@Export(name = "scaled_by_c") static int scale(int a, int b) { return scaled(a, b, 7); }
	@Export(name = "own_module") static boolean own() { return module(null).toLong() != 0; }
	@Export(name = "found_while_running") static int found(Address p, int a, int b) {
		var name = NAME; for (int i = 0; i < name.length; i++) p.add(i).putByte((byte) name[i]); p.add(name.length).putByte((byte) 0);
		for (int i = 0; i < KERNEL.length; i++) p.add(100 + i * 2).putChar(KERNEL[i]); p.add(100 + KERNEL.length * 2).putChar('\0');
		return ((Scale) (Object) find(module(p.add(100)), p)).by(a, b, 5);
	}
	static final char[] NAME = { 'M', 'u', 'l', 'D', 'i', 'v' }, KERNEL = { 'k', 'e', 'r', 'n', 'e', 'l', '3', '2' };
	public static void main(String[] args) { System.out.println(scale(14, 3) + (pid() == ProcessHandle.current().pid() ? " same process" : "")); }
}
