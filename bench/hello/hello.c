// The C twin of Hello.java, as one would write it.
#include <stdint.h>
#include <stdio.h>
static int primes(int n) { int c = 0; for (int i = 2; i < n; i++) { int p = 1; for (int j = 2; (int64_t) j * j <= i; j++) if (i % j == 0) { p = 0; break; } if (p) c++; } return c; }
int main(void) { printf("hello %d\n", primes(100000)); return 0; }
