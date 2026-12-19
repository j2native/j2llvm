package hello;
import org.teavm.interop.*;
/** Counts primes and prints a line through WriteFile of kernel32: no C runtime, no System.out. */
public class Hello {
	static int primes(int n) { int c = 0; for (int i = 2; i < n; i++) { boolean p = true; for (int j = 2; (long) j * j <= i; j++) if (i % j == 0) { p = false; break; } if (p) c++; } return c; }
	@Import(name = "GetStdHandle") static native Address GetStdHandle(int n);
	@Import(name = "WriteFile") static native int WriteFile(Address h, Address buf, int len, Address written, Address overlapped);
	@Import(name = "HeapAlloc") static native Address HeapAlloc(Address heap, int flags, long size);
	@Import(name = "GetProcessHeap") static native Address GetProcessHeap();
	static int put(Address to, int at, int v) { if (v >= 10) at = put(to, at, v / 10); to.add(at).putByte((byte) ('0' + v % 10)); return at + 1; }
	@Export(name = "start") public static int start() {
		var b = HeapAlloc(GetProcessHeap(), 0, 64); b.putLong(0x206f6c6c6568L); int n = put(b, 6, primes(100000)); b.add(n++).putByte((byte) '\n');
		return WriteFile(GetStdHandle(-11), b, n, b.add(32), Address.fromLong(0)) - 1;
	}
}
