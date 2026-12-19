import java.io.Serializable;
import java.util.function.IntUnaryOperator;
import org.teavm.interop.*;

class Unsupported {
	@Export(name = "a") static int serializable(int n) { var f = (IntUnaryOperator & Serializable) x -> x; return f.applyAsInt(n); } // U1-unsupported
	@Export(name = "c") static double fused(double a) { return Math.fma(a, a, 1); } // U2-processor
	static class Sum { int n; } static class Two { Sum a, b; }
@Export(name = "d") static int chained(int n) { var x = new Two(); x.a = x.b = new Sum(); x.a.n = n; return x.b.n; } // U1-unsupported
@Export(name = "b") static boolean literal(int n) { Object o = String.class; return o == null; } // U1-unsupported
}
