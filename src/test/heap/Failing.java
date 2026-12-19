import j2n.*;

/** Exceptions that are caught, pass through finally, and change their kind on the way. */
class Failing {
	static class Own extends RuntimeException { final int code; Own(String text, int code) { super(text); this.code = code; } } static class Checked extends Exception { Checked(Throwable why) { super(why); } } static class Closing implements AutoCloseable { final int n; Closing(int n) { this.n = n; log(n); } public void close() { log(-n); if (n == 5) throw new Own("closing", 5); } }
	static long log; static void log(int v) { log = log * 31 + v; }
	static int deep(int n, int at) { if (n == at) throw new Own("at " + n, n); return n == 0 ? 0 : 1 + deep(n - 1, at); }
	static int divide(int a, int b) { return a / b; }
	static void pass(int n) throws Checked { try { deep(5, n); log(1); } catch (Own e) { log(2); throw new Checked(e); } finally { log(3); } }
	static int early(int n) { try { if (n == 1) return 10; if (n == 2) throw new Own("two", 2); log(4); } catch (Own e) { return e.code * 100; } finally { log(5); if (n == 3) return 30; } return 40; }
	static int loop(int n) { var r = 0; for (int i = 0; i < 10; i++) { try { if (i == (n & 7)) continue; if (i == 8) break; r = r * 3 + deep(i, 4); } catch (Own e) { r += 1000; } finally { r++; } } return r; }

	@Export(name = "caught") static int caught(int n) { n &= 15; try { return deep(10, n); } catch (Own e) { return e.code * 1000 + e.getMessage().length(); } }
	@Export(name = "passed") static long passed(int n) { log = 0; try { pass(n & 7); } catch (Checked e) { log(e.getCause() instanceof Own o ? o.code : -1); log(e.getMessage().hashCode()); } return log; }
	@Export(name = "returned") static long returned(int n) { log = 0; return early(n & 3) * 1000003L + log; }
	@Export(name = "in_a_loop") static int looped(int n) { return loop(n); }
	@Export(name = "java_itself") static int itself(int a, int b) { Object o = a > b ? "text" : (Object) a; String s = a == b ? null : "some"; var r = 0; try { r = divide(a, b & 3); } catch (ArithmeticException e) { r = e.getMessage().hashCode(); } try { r += (Integer) o; } catch (ClassCastException e) { r += 7; } try { r += s.length(); } catch (NullPointerException e) { r += 11; } return r; }
	@Export(name = "by_kind") static int kind(int n) { try { switch (n & 3) { case 0 -> throw new IllegalArgumentException("a"); case 1 -> throw new Own("b", 9); case 2 -> divide(1, 0); default -> { } } return 0; } catch (IllegalArgumentException | ArithmeticException e) { return e.toString().hashCode(); } catch (RuntimeException e) { return e instanceof Own o ? o.code : -1; } }
	@Export(name = "closed") static long closed(int n) { log = 0; try (var a = new Closing(n & 7); var b = new Closing(2)) { log(100); if (n > 0) throw new IllegalStateException("inside"); } catch (RuntimeException e) { log(e.getMessage().hashCode()); log(e.getSuppressed().length); for (var s : e.getSuppressed()) log(s.getMessage().length()); } return log; }
	@Export(name = "kept_locals") static int locals(int n) { int a = 1, b = 2; String s = "x"; try { a = n; s = "y" + n; deep(n & 3, 2); b = 3; s = "z"; } catch (Own e) { return a * 31 + b * 7 + s.hashCode(); } return a + b + s.length(); }
	@Export(name = "nested") static int nested(int n) { var r = 0; try { try { deep(n & 7, 3); r = 1; } finally { r += 10; divide(5, n & 1); r += 100; } } catch (ArithmeticException e) { r += 1000; } catch (Own e) { r += 10000; } return r; }
	static RuntimeException make(int n) { return n == 0 ? null : new Own("made", n); }
	@Export(name = "thrown_null") static int none(int n) { try { throw make(n & 1); } catch (Own e) { return 1; } catch (NullPointerException e) { return 2; } }
	@Export(name = "through_a_lambda") static int lambda(int n) { java.util.function.IntUnaryOperator f = v -> { if (v > 5) throw new Own("big", v); return v * 2; }; try { return f.applyAsInt(n & 15); } catch (Own e) { return -e.code; } }
	@Export(name = "chained") static int chained(int n) { var e = new IllegalStateException("outer", new Own("inner", 1)); return e.toString().hashCode() * 31 + e.getCause().toString().length() + new RuntimeException(new Own("in", 2)).getMessage().hashCode() + (new Error().getMessage() == null ? 1 : 0); }
}
