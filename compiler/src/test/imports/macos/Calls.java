import j2n.*;

/** C functions by their name, on both sides: compiled, and on the JVM through j2n.Loader. C's own library under the names of its parts, another one, and a framework. */
public class Calls {
	@Import(name = "getpid") static native int pid();
	@Import(name = "strlen", module = "c") static native long length(Address text);
	@Import(name = "hypot") static native double far(double a, double b);
	@Import(name = "ldexpf", module = "m") static native float scaled(float a, int n);
	@Import(name = "dlsym", module = "dl") static native Address find(Address library, Address name);
	@Import(name = "qsort") static native void sort(Address all, long n, long size, Order by);
	@Import(name = "crc32", module = "z") static native long crc(long before, Address bytes, int n);
	@Import(name = "CFStringCreateWithCharacters", module = "CoreFoundation.framework") static native Address string(Address how, Address text, long n);
	@Import(name = "CFStringGetCharacterAtIndex", module = "CoreFoundation.framework") static native char at(Address string, long i);
	@Import(name = "CFRelease", module = "CoreFoundation.framework") static native void release(Address o);
	@Import(name = "snprintf") static native int print(Address to, long n, Address how, double a, int b, float c, byte d, long e, char f, boolean g, short h, Address i);
	@Import(name = "snprintf_l", variadic = 4) static native int print(Address to, long n, Address locale, Address how, int a, double b);
	static abstract class Order extends Function { abstract int of(Address a, Address b); }
	static abstract class Size extends Function { abstract long of(Address text); }
	static abstract class Small extends Function { abstract boolean take(byte a, short b, char c, boolean d, long e, Address f); }

	static int down(Address a, Address b) { return Integer.compare(b.getInt(), a.getInt()); }
	static boolean small(byte a, short b, char c, boolean d, long e, Address f) { f.putLong(a * 3L + b * 5L + c * 7L + (d ? 11 : 13) + e); return a > 0; }
	@Export(name = "called_back") static int back(Address p, int n) { n &= 1023; sort(p, n, 4, Function.get(Order.class, Calls.class, "down")); for (int i = 1; i < n; i++) if (p.add(i * 4).getInt() > p.add(i * 4 - 4).getInt()) return -1; return n; }
	@Export(name = "called_through_an_address") static boolean through(Address p, byte a, short b, char c, boolean d, long e) { var f = (Address) (Object) Function.get(Small.class, Calls.class, "small"); return ((Small) (Object) f).take(a, b, c, d, e, p); }

	@Export(name = "process") static int process() { return pid(); }
	static void text(Address p, String s) { for (int i = 0; i < s.length(); i++) p.add(i).putByte((byte) s.charAt(i)); p.add(s.length()).putByte((byte) 0); }
	@Export(name = "measured") static long measured(Address p, int n) { n &= 255; for (int i = 0; i < n; i++) p.add(i).putByte((byte) 'x'); p.add(n).putByte((byte) 0); return length(p); }
	@Export(name = "scaled_by_c") static float scale(float a, int b) { return scaled(a, b % 20); }
	@Export(name = "far_away") static double away(int a, int b) { return far(a, b); }
	@Export(name = "another_library") static long sum(Address p, int n) { return crc(0, p, n & 1023); }
	@Export(name = "a_framework") static int framework(Address p, int i) { var s = string(Address.fromLong(0), p, 1024); var c = at(s, i & 1023); release(s); return c; }
	@Export(name = "any_number_of_arguments") static int any(Address p, double a, int b, float c, byte d, long e, short h) { text(p.add(1000), "%.3f %d %.2f %d %lld %d %d %d %s"); text(p.add(1100), "a text"); text(p.add(1200), "%d %e"); return print(p, 900, p.add(1000), a, b, c, d, e, (char) b, b > 0, h, p.add(1100)) * 100 + print(p.add(1300), 500, Address.fromLong(0), p.add(1200), b, a); }
	@Export(name = "found_while_running") static long found(Address p, int n) { text(p, "strlen"); var f = find(Address.fromLong(-2), p); text(p, n > 0 ? "some" : "a longer one"); return ((Size) (Object) f).of(p); }
	public static void main(String[] args) { System.out.println((int) scale(3, 1) + (pid() == ProcessHandle.current().pid() ? " same process" : "")); }
}
