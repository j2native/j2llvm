package functions;
import java.util.function.IntBinaryOperator;
import java.util.function.IntUnaryOperator;
import org.teavm.interop.Export;
/** Enums with a lambda in each constant, and lambdas that capture and wrap each other, all made in a loop. */
public class Functions {
	enum Op { ADD((a, b) -> a + b), SUB((a, b) -> a - b), XOR((a, b) -> a ^ b), MAX(Math::max); final IntBinaryOperator f; Op(IntBinaryOperator f) { this.f = f; } }
	static final Op[] OPS = Op.values();
	record Step(Op op, int by) { int run(int v) { return op.f.applyAsInt(v, by); } }
	static IntUnaryOperator twice(IntUnaryOperator f, int k) { return x -> f.applyAsInt(f.applyAsInt(x) + k); }
	@Export(name = "steps") public static long steps(int n) { long t = 0; for (int i = 0; i < n; i++) { var s = new Step(OPS[i & 3], i >> 2 & 63); t += s.run(i); } return t; }
	@Export(name = "wrapped") public static long wrapped(int n) { long t = 0; for (int i = 0; i < n; i++) { int k = i & 7; IntUnaryOperator f = x -> x * 3 + k; t += twice(f, i & 3).applyAsInt(i); } return t; }
}
