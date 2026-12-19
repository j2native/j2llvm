import java.util.function.IntUnaryOperator;
import org.teavm.interop.*;

class Nulls {
	record P(int x) { } record Holder(P p) { }
	static int x(P p) { return p.x(); }
	static P none() { return null; } // V1-null
	@Export(name = "a") static int local(int n) { P p = null; if (n > 0) p = new P(n); return p == null ? 0 : 1; } // V1-null
	@Export(name = "b") static int passed(int n) { return x(null); } // V1-null
	@Export(name = "c") static int given(int n) { return none() == null ? 1 : 2; }
	@Export(name = "d") static int held(int n) { return new Holder(null).hashCode(); } // V1-null
	@Export(name = "e") static int function(int n) { IntUnaryOperator f = n > 0 ? x -> x : null; return f.applyAsInt(n); } // V1-null
	@Export(name = "f") static boolean tested(int n) { var p = new P(n); return p == null; } // ok: simply false
	@Export(name = "g") static boolean equal(int n) { return new P(n).equals(null); } // V1-null
}
