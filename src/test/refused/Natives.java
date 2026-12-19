import org.teavm.interop.*;

class Natives {
	static native int unknown(int n); record P(int x) { } record Holder(Object o) { }
	@Export(name = "a") static int called(int n) { return unknown(n); } // N1-native
	@Export(name = "c") static int boxed(Address a) { return new Holder(a).hashCode(); } // N3-address
	@Export(name = "d") static boolean generic(Address a) { java.util.function.Supplier<Address> s = () -> a; return s.get() == a; } // N3-address
}
