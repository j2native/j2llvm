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
	static String line() { return "\r\n"; }
	static void exit(int code) { ExitProcess(code); }
}
