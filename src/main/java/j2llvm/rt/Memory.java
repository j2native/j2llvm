package j2llvm.rt;

import org.teavm.interop.*;

/** The C functions that LLVM calls on its own, when it recognises a loop or copies something large. There is no C library here to bring them. */
final class Memory {
	@Export(name = "memset") static Address set(Address to, int v, long n) {
		long all = (v & 0xFF) * 0x0101010101010101L, i = 0;
		for (; i + 16 <= n; i += 16) { to.add(i).putLong(all); to.add(i + 8).putLong(all); }
		for (; i < n; i++) to.add(i).putByte((byte) v);
		return to;
	}
	@Export(name = "memcpy") static Address copy(Address to, Address from, long n) {
		long i = 0;
		for (; i + 16 <= n; i += 16) { long a = from.add(i).getLong(), b = from.add(i + 8).getLong(); to.add(i).putLong(a); to.add(i + 8).putLong(b); }
		for (; i < n; i++) to.add(i).putByte(from.add(i).getByte());
		return to;
	}
	@Export(name = "memmove") static Address move(Address to, Address from, long n) {
		if (Long.compareUnsigned(to.diff(from), n) >= 0) return copy(to, from, n);
		long i = n;
		for (; i >= 16; i -= 16) { long a = from.add(i - 8).getLong(), b = from.add(i - 16).getLong(); to.add(i - 8).putLong(a); to.add(i - 16).putLong(b); }
		while (i > 0) { i--; to.add(i).putByte(from.add(i).getByte()); }
		return to;
	}
	@Export(name = "memcmp") static int compare(Address a, Address b, long n) {
		for (long i = 0; i < n; i++) { int d = (a.add(i).getByte() & 0xFF) - (b.add(i).getByte() & 0xFF); if (d != 0) return d; }
		return 0;
	}
	@Export(name = "bcmp") static int differs(Address a, Address b, long n) { return compare(a, b, n); }
	@Export(name = "strlen") static long length(Address a) { long n = 0; while (a.add(n).getByte() != 0) n++; return n; }
	@Export(name = "wcslen") static long wideLength(Address a) { long n = 0; while (a.add(n * 2).getShort() != 0) n++; return n; }
}
