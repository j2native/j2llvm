import org.teavm.interop.*;

class This {
	static int seen(Early e) { return e.b; }
	static final class Early { final int a, b; Early(int v) { a = v; b = seen(this) + 1; } } // V4-this
	static final class Calls { final int a, b; Calls(int v) { a = v; b = twice(); } int twice() { return a * 2 + b; } } // V4-this
	@Export(name = "a") static int early(int n) { return new Early(n).b; }
	@Export(name = "b") static int calls(int n) { return new Calls(n).b; }
}
