package j2llvm.rt;

import j2n.Address;

/**
 * The heap that only grows: one object after the other, in blocks from the system, and nothing is freed before the program ends.
 * An object starts with its class number, in the lower 24 bits of 4 bytes; the upper 8 are 0 and kept for a collector.
 */
public final class Heap {
	private static final int BLOCK = 1 << 20;
	private static long next, end;

	/** The one place where memory is taken: n bytes, a multiple of 8, all of them 0. */
	static Address take(long n) { var at = next; if (n > end - at) return more(n); next = at + n; return Address.fromLong(at); }
	private static Address more(long n) {
		var own = n > BLOCK / 4; var size = own ? n + 0xFFFF & ~0xFFFFL : BLOCK; var p = Sys.memory(size);
		if (p.toLong() == 0) Stop.memory(); if (!own) { next = p.toLong() + n; end = p.toLong() + size; }
		return p;
	}
	/** An array of n elements of 1 << shift bytes. A string is one as well. */
	static Address array(int type, int n, int shift) { var a = take(8 + ((long) n << shift) + 7 & ~7L); a.putInt(type); a.add(4).putInt(n); return a; }
	static Address checked(int type, int n, int shift) { if (n < 0) throw new NegativeArraySizeException(String.valueOf(n)); return array(type, n, shift); }
	/** An array of arrays: types holds a class number and a shift for each level, sizes a length. */
	static Address grid(Address types, Address sizes, int level, int levels) {
		var n = sizes.add(level * 4).getInt(); var a = checked(types.add(level * 8).getInt(), n, types.add(level * 8 + 4).getInt());
		if (level + 1 < levels) for (int i = 0; i < n; i++) a.add(8 + i * 8L).putAddress(grid(types, sizes, level + 1, levels));
		return a;
	}
	static Address copy(Address from, int shift) { var n = from.add(4).getInt(); var a = array(from.getInt(), n, shift); move(from, 0, a, 0, n, shift); return a; }
	static void move(Address from, int at, Address to, int into, int n, int shift) { if (n > 0) Address.moveMemoryBlock(from.add(8 + ((long) at << shift)), to.add(8 + ((long) into << shift)), n << shift); }
}
