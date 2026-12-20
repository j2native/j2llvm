import j2n.*;

/** C functions by their name, on both sides: compiled, and on the JVM through j2n.Loader. */
public class Calls {
	@Import(name = "GetCurrentProcessId") static native int pid();
	@Import(name = "lstrlenW", module = "kernel32") static native int length(Address text);
	@Import(name = "MulDiv") static native int scaled(int a, int b, int c);
	@Import(name = "GetModuleHandleW") static native Address module(Address name);
	@Import(name = "GetProcAddress") static native Address find(Address module, Address name);
	@Import(name = "_snprintf", module = "msvcrt") static native int print(Address to, long n, Address how, double a, int b, float c, byte d, long e, char f, boolean g, short h, Address i);
	@Import(name = "_snprintf_l", module = "msvcrt", variadic = 4) static native int print(Address to, long n, Address how, Address locale, int a, double b);
	static void text(Address p, String s) { for (int i = 0; i < s.length(); i++) p.add(i).putByte((byte) s.charAt(i)); p.add(s.length()).putByte((byte) 0); }
	static abstract class Scale extends Function { abstract int by(int a, int b, int c); }

	static abstract class Language extends Function { abstract int see(Address name, long param); }
	static abstract class Small extends Function { abstract boolean take(byte a, short b, char c, boolean d, long e, Address f); }
	@Import(name = "EnumUILanguagesW") static native int languages(Language see, int how, long param);
	static int each(Address name, long param) { var p = Address.fromLong(param); p.putInt(p.getInt() + 1); p.add(4).putInt(p.add(4).getInt() * 31 + length(name)); return p.add(8).getInt() == 0 ? 1 : 0; }
	static boolean small(byte a, short b, char c, boolean d, long e, Address f) { f.putLong(a * 3L + b * 5L + c * 7L + (d ? 11 : 13) + e); return a > 0; }
	@Export(name = "called_back") static int back(Address p, int once) { p.putLong(0); p.add(8).putInt(once & 1); languages(Function.get(Language.class, Calls.class, "each"), 0, p.toLong()); return (once & 1) == 1 ? p.getInt() : p.getInt() > 0 ? 1 : 0; }
	@Export(name = "called_through_an_address") static boolean through(Address p, byte a, short b, char c, boolean d, long e) { var f = (Address) (Object) Function.get(Small.class, Calls.class, "small"); return ((Small) (Object) f).take(a, b, c, d, e, p); }

	@Export(name = "process") static int process() { return pid(); }
	@Export(name = "measured") static int measured(Address p, int n) { n &= 255; for (int i = 0; i < n; i++) p.add(i * 2).putChar('x'); p.add(n * 2).putChar('\0'); return length(p); }
	@Export(name = "scaled_by_c") static int scale(int a, int b) { return scaled(a, b, 7); }
	@Export(name = "any_number_of_arguments") static int any(Address p, double a, int b, float c, byte d, long e, short h) { text(p.add(1000), "%.3f %d %.2f %d %lld %d %d %d %s"); text(p.add(1100), "a text"); text(p.add(1200), "%d %e"); return print(p, 900, p.add(1000), a, b, c, d, e, (char) b, b > 0, h, p.add(1100)) * 100 + print(p.add(1300), 500, p.add(1200), Address.fromLong(0), b, a); }
	@Export(name = "own_module") static boolean own() { return module(null).toLong() != 0; }
	@Export(name = "found_while_running") static int found(Address p, int a, int b) {
		var name = NAME; for (int i = 0; i < name.length; i++) p.add(i).putByte((byte) name[i]); p.add(name.length).putByte((byte) 0);
		for (int i = 0; i < KERNEL.length; i++) p.add(100 + i * 2).putChar(KERNEL[i]); p.add(100 + KERNEL.length * 2).putChar('\0');
		return ((Scale) (Object) find(module(p.add(100)), p)).by(a, b, 5);
	}
	static final char[] NAME = { 'M', 'u', 'l', 'D', 'i', 'v' }, KERNEL = { 'k', 'e', 'r', 'n', 'e', 'l', '3', '2' };
	public static void main(String[] args) { System.out.println(scale(14, 3) + (pid() == ProcessHandle.current().pid() ? " same process" : "")); }
}
