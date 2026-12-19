import java.io.Serializable;
import java.util.function.IntUnaryOperator;
import org.teavm.interop.*;

class Unsupported {
	@Export(name = "a") static int serializable(int n) { var f = (IntUnaryOperator & Serializable) x -> x; return f.applyAsInt(n); } // U1-unsupported
	@Export(name = "b") static boolean literal(int n) { Object o = String.class; return o == null; } // U1-unsupported
}
