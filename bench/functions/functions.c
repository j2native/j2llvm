// The C twin of Functions.java: the operations as a switch, the functions as functions.
#include <stdint.h>
static int32_t max(int32_t a, int32_t b) { return a > b ? a : b; }
static int32_t op(int k, int32_t a, int32_t b) { switch (k) { case 0: return a + b; case 1: return a - b; case 2: return a ^ b; default: return max(a, b); } }
__declspec(dllexport) int64_t steps(int32_t n) { int64_t t = 0; for (int32_t i = 0; i < n; i++) t += op(i & 3, i, i >> 2 & 63); return t; }
static int32_t f(int32_t x, int32_t k) { return (int32_t) ((uint32_t) x * 3 + k); }
__declspec(dllexport) int64_t wrapped(int32_t n) { int64_t t = 0; for (int32_t i = 0; i < n; i++) t += f(f(i, i & 7) + (i & 3), i & 7); return t; }
