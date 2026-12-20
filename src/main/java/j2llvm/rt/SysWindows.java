package j2llvm.rt;

import static j2llvm.rt.Win.*;
import j2n.Address;

final class SysWindows {
	static Address memory(long bytes) { return VirtualAlloc(null, bytes, MEM_COMMIT | MEM_RESERVE, PAGE_READWRITE); }
	static void say(Address bytes, int n) { WriteFile(GetStdHandle(STD_ERROR_HANDLE), bytes, n, Here.eight(), null); }
	static void write(boolean error, Address bytes, int n) {
		var out = GetStdHandle(error ? STD_ERROR_HANDLE : STD_OUTPUT_HANDLE); var wrote = Here.eight();
		while (n > 0 && WriteFile(out, bytes, n, wrote, null) != 0) { bytes = bytes.add(wrote.getInt()); n -= wrote.getInt(); }
	}
	static long nanos() {
		var p = Here.eight(); QueryPerformanceFrequency(p); var each = p.getLong(); QueryPerformanceCounter(p); var now = p.getLong();
		return now / each * 1_000_000_000 + now % each * 1_000_000_000 / each;
	}
	static long millis() { var p = Here.eight(); GetSystemTimeAsFileTime(p); return p.getLong() / 10_000 - 11_644_473_600_000L; }          // counted in 100 ns since 1601
	static String variable(String name) {
		var wide = Heap.take(name.length() * 2L + 2 + 7 & ~7L); for (int i = 0; i < name.length(); i++) wide.add(i * 2L).putChar(name.charAt(i));
		var n = GetEnvironmentVariableW(wide, null, 0); if (n == 0) return null; var room = Heap.take(n * 2L + 7 & ~7L); n = GetEnvironmentVariableW(wide, room, n);
		var s = Here.text(n); Address.moveMemoryBlock(room, Here.address(s).add(8), n * 2); return s;
	}
	static String line() { return "\r\n"; }
	static String[] arguments() { return Args.all(); }
	static void exit(int code) { ExitProcess(code); }
}
