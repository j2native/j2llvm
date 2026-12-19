import java.util.function.*;
import org.teavm.interop.Export;

class Identity {
	record P(int x) { } static class Plain { } enum E { A } record WithEnum(E e, int v) { } record WithFunction(IntUnaryOperator f) { } // V2-identity
	@Export(name = "a") static boolean same(int n) { var p = new P(n); var q = new P(n); return p == q; } // V2-identity
	@Export(name = "b") static int hashed(int n) { return new Plain().hashCode(); } // V2-identity
	@Export(name = "c") static boolean equal(int n) { return new Plain().equals(new Plain()); } // V2-identity
	@Export(name = "d") static int locked(int n) { var p = new Plain(); synchronized (p) { n++; } return n; } // V2-identity
	@Export(name = "e") static synchronized int whole(int n) { return n; } // V2-identity
	@Export(name = "f") static int inside(int n) { return new WithEnum(E.A, n).hashCode(); }
	@Export(name = "g") static boolean boxes(int n) { Integer a = n, b = n; return a == b; } // V2-identity
	@Export(name = "h") static boolean functions(int n) { IntUnaryOperator f = x -> x; return new WithFunction(f).equals(new WithFunction(f)); }
	@Export(name = "i") static boolean type(int n) { return new P(n).getClass() == P.class; } // V2-identity
}
