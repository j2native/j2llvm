import org.teavm.interop.*;

/** Every operator by itself. The test runs these over all pairs of the extreme numbers, so nothing here is left to chance. */
class Operators {
	static int some(int v) { return v == 0 ? 7 : v; }
	static long some(long v) { return v == 0 ? -3 : v; }
	@Export(name = "iadd") static int iadd(int a, int b) { return a + b; }
	@Export(name = "isub") static int isub(int a, int b) { return a - b; }
	@Export(name = "imul") static int imul(int a, int b) { return a * b; }
	@Export(name = "idiv") static int idiv(int a, int b) { return a / some(b); }
	@Export(name = "irem") static int irem(int a, int b) { return a % some(b); }
	@Export(name = "iand") static int iand(int a, int b) { return a & b; }
	@Export(name = "ior") static int ior(int a, int b) { return a | b; }
	@Export(name = "ixor") static int ixor(int a, int b) { return a ^ b; }
	@Export(name = "ishl") static int ishl(int a, int b) { return a << b; }
	@Export(name = "ishr") static int ishr(int a, int b) { return a >> b; }
	@Export(name = "iushr") static int iushr(int a, int b) { return a >>> b; }
	@Export(name = "ineg") static int ineg(int a) { return -a; }
	@Export(name = "ito_byte") static byte itobyte(int a) { return (byte) a; }
	@Export(name = "ito_short") static short itoshort(int a) { return (short) a; }
	@Export(name = "ito_char") static char itochar(int a) { return (char) a; }
	@Export(name = "ito_long") static long itolong(int a) { return (long) a; }
	@Export(name = "ito_float") static float itofloat(int a) { return (float) a; }
	@Export(name = "ito_double") static double itodouble(int a) { return (double) a; }
	/** Each comparison as a value, denied, as the end of a loop, and as a choice. */
	@Export(name = "icompare") static int icompare(int a, int b) {
		int r = 0;
		if (a < b) r |= 1; if (!(a < b)) r |= 64; r += a < b ? 4096 : 0; for (int k = 0; k < 3 && a < b; k++) r += 1048576;
		if (a <= b) r |= 2; if (!(a <= b)) r |= 128; r += a <= b ? 8192 : 0; for (int k = 0; k < 3 && a <= b; k++) r += 2097152;
		if (a > b) r |= 4; if (!(a > b)) r |= 256; r += a > b ? 16384 : 0; for (int k = 0; k < 3 && a > b; k++) r += 4194304;
		if (a >= b) r |= 8; if (!(a >= b)) r |= 512; r += a >= b ? 32768 : 0; for (int k = 0; k < 3 && a >= b; k++) r += 8388608;
		if (a == b) r |= 16; if (!(a == b)) r |= 1024; r += a == b ? 65536 : 0; for (int k = 0; k < 3 && a == b; k++) r += 16777216;
		if (a != b) r |= 32; if (!(a != b)) r |= 2048; r += a != b ? 131072 : 0; for (int k = 0; k < 3 && a != b; k++) r += 33554432;
		return r;
	}
	@Export(name = "iwith_zero") static int izero(int a) { int r = 0; if (a < 0) r |= 1; if (!(a < 0)) r |= 64; if (a <= 0) r |= 2; if (!(a <= 0)) r |= 128; if (a > 0) r |= 4; if (!(a > 0)) r |= 256; if (a >= 0) r |= 8; if (!(a >= 0)) r |= 512; if (a == 0) r |= 16; if (!(a == 0)) r |= 1024; if (a != 0) r |= 32; if (!(a != 0)) r |= 2048; return r; }
	@Export(name = "imin_max") static int iminmax(int a, int b) { return Math.min(a, b) * 31 + Math.max(a, b); }
	@Export(name = "imin") static int imin(int a, int b) { return Math.min(a, b); }
	@Export(name = "imax") static int imax(int a, int b) { return Math.max(a, b); }
	@Export(name = "iabs") static int iabs(int a) { return Math.abs(a); }
	@Export(name = "ladd") static long ladd(long a, long b) { return a + b; }
	@Export(name = "lsub") static long lsub(long a, long b) { return a - b; }
	@Export(name = "lmul") static long lmul(long a, long b) { return a * b; }
	@Export(name = "ldiv") static long ldiv(long a, long b) { return a / some(b); }
	@Export(name = "lrem") static long lrem(long a, long b) { return a % some(b); }
	@Export(name = "land") static long land(long a, long b) { return a & b; }
	@Export(name = "lor") static long lor(long a, long b) { return a | b; }
	@Export(name = "lxor") static long lxor(long a, long b) { return a ^ b; }
	@Export(name = "lshl") static long lshl(long a, long b) { return a << b; }
	@Export(name = "lshr") static long lshr(long a, long b) { return a >> b; }
	@Export(name = "lushr") static long lushr(long a, long b) { return a >>> b; }
	@Export(name = "lneg") static long lneg(long a) { return -a; }
	@Export(name = "lto_byte") static byte ltobyte(long a) { return (byte) a; }
	@Export(name = "lto_short") static short ltoshort(long a) { return (short) a; }
	@Export(name = "lto_char") static char ltochar(long a) { return (char) a; }
	@Export(name = "lto_int") static int ltoint(long a) { return (int) a; }
	@Export(name = "lto_float") static float ltofloat(long a) { return (float) a; }
	@Export(name = "lto_double") static double ltodouble(long a) { return (double) a; }
	/** Each comparison as a value, denied, as the end of a loop, and as a choice. */
	@Export(name = "lcompare") static int lcompare(long a, long b) {
		int r = 0;
		if (a < b) r |= 1; if (!(a < b)) r |= 64; r += a < b ? 4096 : 0; for (int k = 0; k < 3 && a < b; k++) r += 1048576;
		if (a <= b) r |= 2; if (!(a <= b)) r |= 128; r += a <= b ? 8192 : 0; for (int k = 0; k < 3 && a <= b; k++) r += 2097152;
		if (a > b) r |= 4; if (!(a > b)) r |= 256; r += a > b ? 16384 : 0; for (int k = 0; k < 3 && a > b; k++) r += 4194304;
		if (a >= b) r |= 8; if (!(a >= b)) r |= 512; r += a >= b ? 32768 : 0; for (int k = 0; k < 3 && a >= b; k++) r += 8388608;
		if (a == b) r |= 16; if (!(a == b)) r |= 1024; r += a == b ? 65536 : 0; for (int k = 0; k < 3 && a == b; k++) r += 16777216;
		if (a != b) r |= 32; if (!(a != b)) r |= 2048; r += a != b ? 131072 : 0; for (int k = 0; k < 3 && a != b; k++) r += 33554432;
		return r;
	}
	@Export(name = "lwith_zero") static int lzero(long a) { int r = 0; if (a < 0) r |= 1; if (!(a < 0)) r |= 64; if (a <= 0) r |= 2; if (!(a <= 0)) r |= 128; if (a > 0) r |= 4; if (!(a > 0)) r |= 256; if (a >= 0) r |= 8; if (!(a >= 0)) r |= 512; if (a == 0) r |= 16; if (!(a == 0)) r |= 1024; if (a != 0) r |= 32; if (!(a != 0)) r |= 2048; return r; }
	@Export(name = "lmin_max") static long lminmax(long a, long b) { return Math.min(a, b) * 31 + Math.max(a, b); }
	@Export(name = "lmin") static long lmin(long a, long b) { return Math.min(a, b); }
	@Export(name = "lmax") static long lmax(long a, long b) { return Math.max(a, b); }
	@Export(name = "labs") static long labs(long a) { return Math.abs(a); }
	@Export(name = "fadd") static float fadd(float a, float b) { return a + b; }
	@Export(name = "fsub") static float fsub(float a, float b) { return a - b; }
	@Export(name = "fmul") static float fmul(float a, float b) { return a * b; }
	@Export(name = "fdiv") static float fdiv(float a, float b) { return a / b; }
	@Export(name = "frem") static float frem(float a, float b) { return a % b; }
	@Export(name = "fneg") static float fneg(float a) { return -a; }
	@Export(name = "fto_byte") static byte ftobyte(float a) { return (byte) a; }
	@Export(name = "fto_short") static short ftoshort(float a) { return (short) a; }
	@Export(name = "fto_char") static char ftochar(float a) { return (char) a; }
	@Export(name = "fto_int") static int ftoint(float a) { return (int) a; }
	@Export(name = "fto_long") static long ftolong(float a) { return (long) a; }
	@Export(name = "fto_double") static double ftodouble(float a) { return (double) a; }
	/** Each comparison as a value, denied, as the end of a loop, and as a choice. */
	@Export(name = "fcompare") static int fcompare(float a, float b) {
		int r = 0;
		if (a < b) r |= 1; if (!(a < b)) r |= 64; r += a < b ? 4096 : 0; for (int k = 0; k < 3 && a < b; k++) r += 1048576;
		if (a <= b) r |= 2; if (!(a <= b)) r |= 128; r += a <= b ? 8192 : 0; for (int k = 0; k < 3 && a <= b; k++) r += 2097152;
		if (a > b) r |= 4; if (!(a > b)) r |= 256; r += a > b ? 16384 : 0; for (int k = 0; k < 3 && a > b; k++) r += 4194304;
		if (a >= b) r |= 8; if (!(a >= b)) r |= 512; r += a >= b ? 32768 : 0; for (int k = 0; k < 3 && a >= b; k++) r += 8388608;
		if (a == b) r |= 16; if (!(a == b)) r |= 1024; r += a == b ? 65536 : 0; for (int k = 0; k < 3 && a == b; k++) r += 16777216;
		if (a != b) r |= 32; if (!(a != b)) r |= 2048; r += a != b ? 131072 : 0; for (int k = 0; k < 3 && a != b; k++) r += 33554432;
		return r;
	}
	@Export(name = "fwith_zero") static int fzero(float a) { int r = 0; if (a < 0) r |= 1; if (!(a < 0)) r |= 64; if (a <= 0) r |= 2; if (!(a <= 0)) r |= 128; if (a > 0) r |= 4; if (!(a > 0)) r |= 256; if (a >= 0) r |= 8; if (!(a >= 0)) r |= 512; if (a == 0) r |= 16; if (!(a == 0)) r |= 1024; if (a != 0) r |= 32; if (!(a != 0)) r |= 2048; return r; }
	@Export(name = "fmin_max") static float fminmax(float a, float b) { return Math.min(a, b) - Math.max(a, b); }
	@Export(name = "fmin") static float fmin(float a, float b) { return Math.min(a, b); }
	@Export(name = "fmax") static float fmax(float a, float b) { return Math.max(a, b); }
	@Export(name = "fabs") static float fabs(float a) { return Math.abs(a); }
	@Export(name = "dadd") static double dadd(double a, double b) { return a + b; }
	@Export(name = "dsub") static double dsub(double a, double b) { return a - b; }
	@Export(name = "dmul") static double dmul(double a, double b) { return a * b; }
	@Export(name = "ddiv") static double ddiv(double a, double b) { return a / b; }
	@Export(name = "drem") static double drem(double a, double b) { return a % b; }
	@Export(name = "dneg") static double dneg(double a) { return -a; }
	@Export(name = "dto_byte") static byte dtobyte(double a) { return (byte) a; }
	@Export(name = "dto_short") static short dtoshort(double a) { return (short) a; }
	@Export(name = "dto_char") static char dtochar(double a) { return (char) a; }
	@Export(name = "dto_int") static int dtoint(double a) { return (int) a; }
	@Export(name = "dto_long") static long dtolong(double a) { return (long) a; }
	@Export(name = "dto_float") static float dtofloat(double a) { return (float) a; }
	/** Each comparison as a value, denied, as the end of a loop, and as a choice. */
	@Export(name = "dcompare") static int dcompare(double a, double b) {
		int r = 0;
		if (a < b) r |= 1; if (!(a < b)) r |= 64; r += a < b ? 4096 : 0; for (int k = 0; k < 3 && a < b; k++) r += 1048576;
		if (a <= b) r |= 2; if (!(a <= b)) r |= 128; r += a <= b ? 8192 : 0; for (int k = 0; k < 3 && a <= b; k++) r += 2097152;
		if (a > b) r |= 4; if (!(a > b)) r |= 256; r += a > b ? 16384 : 0; for (int k = 0; k < 3 && a > b; k++) r += 4194304;
		if (a >= b) r |= 8; if (!(a >= b)) r |= 512; r += a >= b ? 32768 : 0; for (int k = 0; k < 3 && a >= b; k++) r += 8388608;
		if (a == b) r |= 16; if (!(a == b)) r |= 1024; r += a == b ? 65536 : 0; for (int k = 0; k < 3 && a == b; k++) r += 16777216;
		if (a != b) r |= 32; if (!(a != b)) r |= 2048; r += a != b ? 131072 : 0; for (int k = 0; k < 3 && a != b; k++) r += 33554432;
		return r;
	}
	@Export(name = "dwith_zero") static int dzero(double a) { int r = 0; if (a < 0) r |= 1; if (!(a < 0)) r |= 64; if (a <= 0) r |= 2; if (!(a <= 0)) r |= 128; if (a > 0) r |= 4; if (!(a > 0)) r |= 256; if (a >= 0) r |= 8; if (!(a >= 0)) r |= 512; if (a == 0) r |= 16; if (!(a == 0)) r |= 1024; if (a != 0) r |= 32; if (!(a != 0)) r |= 2048; return r; }
	@Export(name = "dmin_max") static double dminmax(double a, double b) { return Math.min(a, b) - Math.max(a, b); }
	@Export(name = "dmin") static double dmin(double a, double b) { return Math.min(a, b); }
	@Export(name = "dmax") static double dmax(double a, double b) { return Math.max(a, b); }
	@Export(name = "dabs") static double dabs(double a) { return Math.abs(a); }
	@Export(name = "byte_there_and_back") static byte bytes(byte a, int b) { byte c = a; c += b; c >>>= 1; c--; return c; }
	@Export(name = "short_there_and_back") static short shorts(short a, int b) { short c = a; c += b; c >>>= 1; c--; return c; }
	@Export(name = "char_there_and_back") static char chars(char a, int b) { char c = a; c += b; c >>>= 1; c--; return c; }
	@Export(name = "boolean_there_and_back") static boolean booleans(boolean a, int b) { return a ^ b > 0; }
	@Export(name = "int_by_long") static int ibl(int a, long b) { return (a << b) ^ (a >> b) ^ (a >>> b); }
	@Export(name = "long_by_int") static long lbi(long a, int b) { return (a << b) ^ (a >> b) ^ (a >>> b); }
	record F(float a, double b) { }
	@Export(name = "equal_parts") static boolean equal(float a, float b) { return new F(a, a).equals(new F(b, b)); }
	@Export(name = "hash_parts") static int hash(float a, double b) { return new F(a, b).hashCode(); }
}
