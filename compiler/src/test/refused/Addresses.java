import j2n.*;

/** An Address is a number: never null, and nothing to compare by identity. */
class Addresses {
	record P(Address at) { }
	@Import(name = "free") static native void free(Address a);
	static long value(Address a) { return a.toLong(); }
	@Export(name = "a") static boolean same(Address a, Address b) { return a == b; } // N3-address
	@Export(name = "b") static boolean none(Address a) { return a == null; } // N3-address
	@Export(name = "c") static long maybe(Address a, int n) { Address b = null; if (n > 3) b = a; return b.toLong(); } // N3-address
	@Export(name = "d") static long passed(int n) { return value(null); } // N3-address
	@Export(name = "e") static long kept(int n) { return new P(null).at().toLong(); } // N3-address
	@Export(name = "f") static int toC(int n) { free(null); return n; }
	@Export(name = "g") static boolean compared(Address a, Address b) { return a.toLong() == b.toLong(); }
}
