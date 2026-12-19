import j2n.*;
import java.util.Arrays;

/** Arrays of every type, with Java's checks. */
class Arrays_ {
	static final int[] KEPT = { 1, 2, 3 }, STILL = { 9, 8, 7 }; static final String[][] WORDS = { { "a", "b" }, { }, null, { "c", null } };
	static int sum(int... v) { var r = 0; for (var x : v) r = r * 31 + x; return r; }
	static int wrong(Runnable r) { try { r.run(); return 0; } catch (ArrayIndexOutOfBoundsException e) { return 1; } catch (NegativeArraySizeException e) { return 2; } catch (ArrayStoreException e) { return 3; } catch (NullPointerException e) { return 4; } }

	@Export(name = "every_type") static long every(int n, long l, double d) {
		int k = n & 31; var a = new byte[k + 1]; var b = new short[k + 1]; var c = new char[k + 1]; var e = new int[k + 1]; var f = new long[k + 1]; var g = new float[k + 1]; var h = new double[k + 1]; var z = new boolean[k + 1]; var s = new String[k + 1]; long r = 0;
		for (int i = 0; i <= k; i++) { a[i] = (byte) (n + i); b[i] = (short) (n * i); c[i] = (char) (n - i); e[i] = n ^ i; f[i] = l + i; g[i] = (float) (d * i); h[i] = d / (i + 1); z[i] = (n >> i & 1) == 1; s[i] = i % 3 == 0 ? null : "s" + i; }
		for (int i = k; i >= 0; i--) r = r * 31 + a[i] + b[i] * 3 + c[i] * 5 + e[i] * 7L + f[i] + Float.floatToIntBits(g[i]) + Double.doubleToLongBits(h[i]) + (z[i] ? 11 : 13) + (s[i] == null ? 17 : s[i].length()); return r + a.length;
	}
	@Export(name = "grid") static int grid(int n) { var g = new int[3][n & 7]; var h = new String[2][3][]; for (int i = 0; i < 3; i++) for (int j = 0; j < g[i].length; j++) g[i][j] = i * 10 + j; h[1][2] = new String[] { "x" }; var r = 0; for (var row : g) for (var v : row) r = r * 31 + v; return r * 31 + h.length + h[0].length + (h[0][0] == null ? 100 : 0) + h[1][2][0].length(); }
	@Export(name = "varargs") static int varargs(int n) { return sum() + sum(n) * 3 + sum(n, 2, 3) * 5; }
	@Export(name = "kept") static int kept(int n) { KEPT[n & 1] += n; return KEPT[0] * 31 + KEPT[1] + KEPT[2] + STILL[(n & 0x7FFFFFFF) % 3] + WORDS[0][1].length() + WORDS[1].length + (WORDS[2] == null ? 5 : 6) + (WORDS[3][1] == null ? 7 : 8); }
	static final short[] SHORTS = { 5, 6, 7 }; static final float[] NEVER = { 1.5f, 2.5f };
	@Export(name = "kept_and_never_copied") static float shorts(int n) { SHORTS[n & 1] += n; SHORTS[2]++; return SHORTS[0] * 3 + SHORTS[1] * 7 + SHORTS[2] + NEVER[n & 1]; }
	@Export(name = "copied") static int copied(int n) { var a = new int[] { n, 2, 3, 4, 5 }; var b = a.clone(); b[0]++; System.arraycopy(a, 0, b, 1, 3); System.arraycopy(b, 0, b, 1, 4); System.arraycopy(b, 2, b, 0, 3); var c = new String[] { "a", "b" }.clone(); return Arrays.hashCode(a) * 31 + Arrays.hashCode(b) + c[1].length() + (a == b ? 1 : 0); }
	@Export(name = "checks") static int checks(int n) {
		var a = new int[3]; var s = new Object[] { "x" }; Object[] t = new String[2]; int[] none = null; var r = 0;
		r = r * 5 + wrong(() -> a[n] = 1); r = r * 5 + wrong(() -> sum(a[3 - (n & 3)])); r = r * 5 + wrong(() -> sum(new int[n | Integer.MIN_VALUE])); r = r * 5 + wrong(() -> t[0] = 5); r = r * 5 + wrong(() -> t[1] = "fine"); r = r * 5 + wrong(() -> t[0] = null);
		r = r * 5 + wrong(() -> sum(none)); r = r * 5 + wrong(() -> System.arraycopy(a, 0, a, 1, n)); r = r * 5 + wrong(() -> System.arraycopy(a, n, a, 0, 1)); r = r * 5 + wrong(() -> System.arraycopy(a, 0, a, 1, 3)); r = r * 5 + wrong(() -> System.arraycopy(a, 0, new int[2], 0, 3)); r = r * 5 + wrong(() -> System.arraycopy(a, 1, new int[5], 0, 3)); r = r * 5 + wrong(() -> System.arraycopy(none, 0, a, 0, 0)); return r * 31 + a[0] + a[1] + s.length;
	}
	@Export(name = "messages") static int messages(int n) { String m; try { var g = new long[2][3]; m = "" + g[1][n]; } catch (ArrayIndexOutOfBoundsException e) { m = e.getMessage(); } try { m += new int[-(n & 7)].length; } catch (NegativeArraySizeException e) { m += e.getMessage(); } return m.hashCode(); }
	@Export(name = "library") static int library(int a, int b) {
		var x = new int[] { a, b, a ^ b, 7, -a, 0, b, 3 }; var y = Arrays.copyOf(x, 10); Arrays.sort(x); var z = new String[] { "q" + a, "a" + b, "b", "a", "zz" }; Arrays.sort(z); var w = Arrays.copyOfRange(z, 1, 7); Arrays.fill(y, 2, 4, 9); var d = new double[] { a, -0.0, 0.0, Double.NaN, b / 3.0 }; Arrays.sort(d);
		return (Arrays.toString(x) + Arrays.toString(y) + Arrays.toString(z) + Arrays.toString(w) + Arrays.equals(x, y) + Arrays.equals(x, x.clone()) + Arrays.binarySearch(x, 7) + Arrays.hashCode(z) + Arrays.asList(z).indexOf("b") + Arrays.hashCode(d)).hashCode();
	}
	@Export(name = "stable") static int stable(int n) { var a = new Integer[40]; for (int i = 0; i < 40; i++) a[i] = n = n * 1103515245 + 12345; Arrays.sort(a, (p, q) -> Integer.compare(p >> 20 & 3, q >> 20 & 3)); var h = 0; for (var v : a) h = h * 31 + v; return h; }
}
