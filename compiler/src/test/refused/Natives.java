import j2n.*;

class Natives {
	static native int unknown(int n); record P(int x) { } record Holder(Object o) { }
	@Export(name = "a") static int called(int n) { return unknown(n); } // N1-native
	@Import(name = "a") static native int same(int n); @Import(name = "f", module = "x") static native int one(); @Import(name = "f", module = "y") static native int two();
	@Export(name = "e") static int calls(int n) { return same(n); } // N2-export
	@Export(name = "f2") static int first() { return one(); }
	@Export(name = "f3") static int second() { return two(); } // U1-unsupported
	@Import(name = "g", module = "x", variadic = 3) static native int dots(int a, int b);
	@Export(name = "f4") static int more() { return dots(1, 2); } // U1-unsupported
	@Export(name = "c") static int boxed(Address a) { return new Holder(a).hashCode(); } // N3-address
	@Export(name = "d") static boolean generic(Address a) { java.util.function.Supplier<Address> s = () -> a; return s.get() == a; } // N3-address
}
