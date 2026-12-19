package j2llvm.rt;

import static j2llvm.rt.Posix.*;
import j2n.Address;

final class SysLinux {
	static Address memory(long bytes) { var p = mmap(null, bytes, PROT_READ | PROT_WRITE, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0); return p.toLong() == -1 ? Address.fromLong(0) : p; }
	static void say(Address bytes, int n) { Posix.write(STDERR_FILENO, bytes, n); }
	static void write(boolean error, Address bytes, int n) {
		while (n > 0) { var k = (int) Posix.write(error ? STDERR_FILENO : STDOUT_FILENO, bytes, n); if (k <= 0) return; bytes = bytes.add(k); n -= k; }
	}
	private static long clock(int which, long each, long part) { var p = Heap.take(16); clock_gettime(which, p); return p.getLong() * each + p.add(8).getLong() / part; }
	static long nanos() { return clock(CLOCK_MONOTONIC, 1_000_000_000, 1); }
	static long millis() { return clock(CLOCK_REALTIME, 1000, 1_000_000); }
	static String variable(String name) { throw new UnsupportedOperationException("System.getenv on Linux"); }
	static String line() { return "\n"; }
	static void exit(int code) { _exit(code); }
}
