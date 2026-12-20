package j2llvm.rt;

import static j2llvm.rt.Mac.*;
import j2n.Address;

/** macOS promises nothing about the calls of its kernel, only about its library. So every program asks that, also one that calls no C function itself. */
final class SysMac {
	static Address memory(long bytes) { var p = mmap(null, bytes, PROT_READ | PROT_WRITE, MAP_PRIVATE | MAP_ANON, -1, 0); return p.toLong() == -1 ? Address.fromLong(0) : p; }
	static void say(Address bytes, int n) { Mac.write(STDERR_FILENO, bytes, n); }
	static void write(boolean error, Address bytes, int n) { while (n > 0) { var k = (int) Mac.write(error ? STDERR_FILENO : STDOUT_FILENO, bytes, n); if (k < 0 && __error().getInt() == EINTR) continue; if (k <= 0) return; bytes = bytes.add(k); n -= k; } }          // EINTR: a signal came in between
	static long nanos() { return clock_gettime_nsec_np(CLOCK_UPTIME_RAW); }
	static long millis() { return clock_gettime_nsec_np(CLOCK_REALTIME) / 1_000_000; }
	static String line() { return "\n"; }
	static void exit(int code) { Mac.exit(code); }
	static String[] arguments() { var p = _NSGetArgv().getAddress(); var all = new String[Math.max(0, _NSGetArgc().getInt() - 1)]; for (int i = 0; i < all.length; i++) all[i] = Utf8.text(p.add(8 + i * 8L).getAddress()); return all; }
	static String variable(String name) { if (name.indexOf('=') >= 0) return null; var v = getenv(Utf8.bytes(name)); return v.toLong() == 0 ? null : Utf8.text(v); }
}
