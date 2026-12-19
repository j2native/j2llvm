// The hand-written C twin of Shapes.java: a tagged union, made by value in the loop.
#include <stdint.h>
typedef struct { int32_t tag; union { struct { int32_t r; } circle; struct { int32_t w, h; } rect; struct { int32_t b, h; } tri; }; } Shape;
static Shape make(int32_t i) {
    Shape s;
    switch (i % 3) { case 0: s.tag = 0; s.circle.r = i & 15; break; case 1: s.tag = 1; s.rect.w = i & 7; s.rect.h = i & 31; break; default: s.tag = 2; s.tri.b = i & 63; s.tri.h = i & 3; }
    return s;
}
static int64_t area(const Shape* s) {
    switch (s->tag) { case 0: return 3LL * s->circle.r * s->circle.r; case 1: return (int64_t) s->rect.w * s->rect.h; default: return (int64_t) s->tri.b * s->tri.h / 2; }
}
static int32_t sides(const Shape* s) { return s->tag == 0 ? 0 : s->tag == 1 ? 4 : 3; }
__declspec(dllexport) int64_t shapes_sum(int32_t n) {
    int64_t total = 0;
    for (int32_t i = 0; i < n; i++) { Shape s = make(i); total += area(&s) + sides(&s); }
    return total;
}

