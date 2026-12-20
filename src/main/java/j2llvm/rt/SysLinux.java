package j2llvm.rt;

import static j2llvm.rt.Posix.*;
import j2n.Address;

/** Linux's kernel is asked directly: its calls never change, so a program that calls no C function needs no C library either. */
final class SysLinux {
	private static long call(int x64, int arm64, long a, long b, long c, long d, long e, long f) { return Here.kernel(Here.arm() ? arm64 : x64, a, b, c, d, e, f); }
	static Address memory(long bytes) { var p = call(CallsX64.__NR_mmap, CallsArm64.__NR_mmap, 0, bytes, PROT_READ | PROT_WRITE, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0); return Address.fromLong(p < 0 && p > -4096 ? 0 : p); }
	private static int put(int file, Address bytes, int n) { return (int) call(CallsX64.__NR_write, CallsArm64.__NR_write, file, bytes.toLong(), n, 0, 0, 0); }
	static void say(Address bytes, int n) { put(STDERR_FILENO, bytes, n); }
	static void write(boolean error, Address bytes, int n) { while (n > 0) { var k = put(error ? STDERR_FILENO : STDOUT_FILENO, bytes, n); if (k == -4) continue; if (k <= 0) return; bytes = bytes.add(k); n -= k; } }          // -4: a signal came in between
	private static long clock(int which, long each, long part) { var p = Here.sixteen(); call(CallsX64.__NR_clock_gettime, CallsArm64.__NR_clock_gettime, which, p.toLong(), 0, 0, 0, 0); return p.getLong() * each + p.add(8).getLong() / part; }
	static long nanos() { return clock(CLOCK_MONOTONIC, 1_000_000_000, 1); }
	static long millis() { return clock(CLOCK_REALTIME, 1000, 1_000_000); }
	static String line() { return "\n"; }
	static void exit(int code) { Here.leave(code); }

	/** What lies on the stack when a program starts: the number of arguments, their addresses, 0, the addresses of the environment's lines, 0. */
	static String[] arguments() { var p = Here.stack(); var all = new String[Math.max(0, p.getInt() - 1)]; for (int i = 0; i < all.length; i++) all[i] = Utf8.text(p.add(16 + i * 8L).getAddress()); return all; }
	/** As it was when the program started, which is also what the JVM tells. A library has no start of its own and asks C. */
	static String variable(String name) {
		if (name.indexOf('=') >= 0) return null;
		if (Here.library()) { var v = getenv(Utf8.bytes(name)); return v.toLong() == 0 ? null : Utf8.text(v); }
		for (var p = Here.stack().add(16 + Here.stack().getInt() * 8L); ; p = p.add(8)) { var line = p.getAddress(); if (line.toLong() == 0) return null; var at = Utf8.after(line, name); if (at.toLong() != 0 && at.getByte() == '=') return Utf8.text(at.add(1)); }
	}
}
