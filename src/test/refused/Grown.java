import org.teavm.interop.*;

class Grown {
	sealed interface Tree permits Leaf, Fork { } record Leaf(int v) implements Tree { } record Fork(Tree a, Tree b) implements Tree { } // H4-itself
	@Export(name = "a") static int tree(int n) { Tree t = new Leaf(n); for (int i = 0; i < n; i++) t = new Fork(t, new Leaf(i)); return t instanceof Fork ? 1 : 2; } // H4-itself
}
