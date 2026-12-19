import java.util.function.*;
import org.teavm.interop.Export;

class Itself {
	sealed interface Tree permits Leaf, Fork { } record Leaf(int v) implements Tree { } record Fork(Tree a, Tree b) implements Tree { }
	@Export(name = "a") static int tree(int n) { Tree t = new Leaf(n); t = new Fork(t, t); return t instanceof Fork(Fork f, var b) ? 1 : 2; } // ok: a fork of two leaves has a size
	record Pair<A, B>(A a, B b) { } // H4-itself
	@Export(name = "b") static int pairs(int n) { var p = new Pair<>(n, 2); var q = new Pair<>(p, 3); return q.b(); } // H4-itself
	@Export(name = "c") static int wrapped(int n) { IntUnaryOperator f = x -> x + 1; for (int i = 0; i < n; i++) { var g = f; f = x -> g.applyAsInt(x) * 2; } return f.applyAsInt(1); } // H4-itself
}
