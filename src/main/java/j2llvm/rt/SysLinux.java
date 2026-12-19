package j2llvm.rt;

import static j2llvm.rt.Posix.*;
import j2n.Address;

final class SysLinux {
	static Address memory(long bytes) { var p = mmap(null, bytes, PROT_READ | PROT_WRITE, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0); return p.toLong() == -1 ? Address.fromLong(0) : p; }
	static void say(Address bytes, int n) { Posix.write(STDERR_FILENO, bytes, n); }
	static void write(boolean error, Address bytes, int n) {
		while (n > 0) { var k = (int) Posix.write(error ? STDERR_FILENO : STDOUT_FILENO, bytes, n); if (k <= 0) return; bytes = bytes.add(k); n -= k; }
	}
	static String line() { return "\n"; }
	static void exit(int code) { _exit(code); }
}
