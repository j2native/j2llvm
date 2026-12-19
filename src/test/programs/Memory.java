import j2n.*;

/** Native memory, and the loops LLVM turns into memset, memcpy and strlen. */
class Memory {
	record Wide(long a, long b, long c, long d, long e, long f, long g, long h, long i, long j, long k, long l, long m, long n, long o, long p, long q, long r) { }
	@Export(name = "every_width") static double widths(Address p, int i, long l, float f, double d) { p.putByte((byte) i); p.add(1).putShort((short) i); p.add(3).putChar((char) i); p.add(5).putInt(i); p.add(9L).putLong(l); p.add(17).putFloat(f); p.add(21).putDouble(d); return p.add(1).getByte() + p.getShort() + p.add(1).getChar() + p.add(6).getInt() + p.add(10).getLong() + p.add(17).getFloat() + p.add(21).getDouble(); }
	@Export(name = "cleared") static long clear(Address p, int n) { n &= 4095; for (int i = 0; i < n; i++) p.add(i).putByte((byte) 0); for (int i = 0; i < n; i++) p.add(4096 + i).putByte((byte) n); return p.add(n).getByte(); }
	@Export(name = "copied") static long copy(Address p, int n) { n &= 1023; for (long i = 0; i < n; i++) p.add(2048 + i * 4).putInt(p.add(i * 4).getInt()); return p.add(2048 + n).getInt(); }
	@Export(name = "moved") static long move(Address p, int n, int by) { n &= 1023; by &= 63; Address.moveMemoryBlock(p.add(by), p, n); Address.moveMemoryBlock(p.add(2000), p.add(2000 + by), n); Address.fill(p.add(4000), (byte) by, n); Address.fillZero(p.add(6000), n); return p.add(2000 + n).getByte(); }
	@Export(name = "text_length") static long length(Address p, int n) { n &= 255; p.add(n).putByte((byte) 0); long r = 0; while (p.add(r).getByte() != 0) r++; return r; }
	@Export(name = "compared") static int compare(Address p, int n) { n &= 63; p.add(100).putLong(p.getLong()); int i = 0; while (i < n && p.add(i).getByte() == p.add(100 + i).getByte()) i++; return i; }
	@Export(name = "pointers") static long pointers(Address p, int n) { n &= 255; p.putAddress(p.add(n)); var q = p.getAddress(); p.putLong(n); return q.diff(p) + (p.isLessThan(q) ? 1000 : 0) + Address.align(q, 16).diff(Address.align(p, 16)) + (Address.fromLong(q.toLong()).toLong() == q.toLong() ? 5 : 0) + q.toInt() - p.toInt() + Address.sizeOf(); }
	@Export(name = "nothing") static boolean nothing(Address p, int n) { var q = Address.fromLong(0); if (n > 5) q = p; return q.toLong() == 0; }
	static Wide wide(Address p, int i) { return new Wide(p.add(i).getLong(), i, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, p.getLong()); }
	@Export(name = "wide_objects") static long wides(Address p, int n) { var a = wide(p, n & 7); for (int i = 0; i < (n & 31); i++) if ((a.a() & 1) == 0) a = wide(p, i); return a.a() + a.b() + a.r(); }
	static long frames(Address p, int n) { if (n == 0) return p.getLong(); var a = wide(p, n); var b = wide(p, n + 1); var c = wide(p, (int) (b.a() & 7)); long r = frames(p, n - 1); return r * 31 + a.a() + b.b() + c.r() + pick(a, b, c, (int) r & 3).a(); }
	static Wide pick(Wide a, Wide b, Wide c, int i) { return i == 0 ? a : i == 1 ? b : c; }
	@Export(name = "deep_frames") static long deep(Address p, int n) { return frames(p, n & 15); }
}
