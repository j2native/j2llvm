import java.util.function.*;
import org.teavm.interop.Export;

class Shared {
	interface Adder { void add(int v); } static class Sum implements Adder { int n; public void add(int v) { n += v; } Sum me() { return this; } } // V3-shared
	static class Box { Sum s = new Sum(); } // V3-shared
	record Holder(Sum s) { } // V3-shared
	static Sum pass(Sum s) { return s; } // V3-shared
	static void any(Adder a) { a.add(1); }
	static final Sum GLOBAL = new Sum();
	@Export(name = "a") static int twoNames(int n) { var a = new Sum(); var b = a; b.add(n); return a.n; } // V3-shared
	@Export(name = "b") static int held(int n) { var a = new Sum(); var h = new Holder(a); a.add(n); return h.s().n; }
	@Export(name = "c") static int captured(int n) { var a = new Sum(); IntConsumer f = a::add; f.accept(n); return a.n; } // V3-shared
	@Export(name = "d") static int returned(int n) { var a = new Sum(); pass(a).add(n); return a.n; }
	@Export(name = "e") static int known(int n) { var a = new Sum(); any(a); return a.n; } // V3-shared
	@Export(name = "f") static int global(int n) { GLOBAL.add(n); return GLOBAL.n; } // V3-shared
	@Export(name = "g") static int itself(int n) { var a = new Sum(); a.me().add(n); return a.n; }
	@Export(name = "h") static int chosen(int n) { var a = new Sum(); var b = new Sum(); var c = n > 0 ? a : b; c.add(n); return a.n; } // V3-shared
	@Export(name = "i") static int replaced(int n) { var x = new Box(); x.s.add(n); x.s = new Sum(); return x.s.n; } // V3-shared
}
