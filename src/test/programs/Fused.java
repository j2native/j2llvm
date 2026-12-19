import org.teavm.interop.*;

class Fused {
	@Export(name = "double") static double one(double a, double b, double c) { return Math.fma(a, b, c); }
	@Export(name = "float") static float two(float a, float b, float c) { return Math.fma(a, b, c); }
	@Export(name = "sum") static float sum(Address p, int n) { float s = 0; for (int i = 0; i < (n & 255); i++) s = Math.fma(p.add(i).getByte(), p.add(1000 + i).getByte() * 0.1f, s); return s; }
}
