import org.teavm.interop.*;

class Catches {
	static class Own extends RuntimeException { Own(String s, int n) { super(s + n); } }
	@Export(name = "a") static int caught(int a, int b) { try { return a / b; } catch (ArithmeticException e) { return 0; } } // X1-catch
	@Export(name = "b") static int swallowed(int a) { try { if (a == 0) throw new Own("zero", a); return a; } finally { if (a == 0) return 7; } } // X1-catch
	@Export(name = "c") static int rethrown(int a, int b) { try { return a / b; } catch (ArithmeticException e) { throw new Own("bad", a); } } // ok: the program has stopped by then
	@Export(name = "d") static int cleaned(int a, int b) { var r = 0; try { r = a / b; } finally { r++; } return r; } // ok
}
