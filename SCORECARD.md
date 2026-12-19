# Scorecard

What is claimed, and the numbers behind it. One Windows 11 laptop (Ryzen 5800H, in use while measuring), LLVM 23.1.8 here, clang 23.1.1 for C. 2026-12-19.

## Stage 1: kernels and values

### A video player's colour conversion, the class file TeaVM also compiles

- Output: 48 runs (two loop forms, two flag sets, 1 and 8 threads, random and realistic frames, 3 rounds), every byte equal to the reference; the whole audit, 336 runs of C, Rust, TeaVM, the JVM and this compiler, has no difference.
- Library: 4,608 bytes. C 11,776, TeaVM without a collector 79,872, Rust 287,232.
- Speed on one thread, best times, libraries taking turns: as written 14.1 to 14.3 ms a frame against C's 14.6; with `-O 3 --cpu native` 8.4 against 9.1 to 9.2. Over pixel pairs, 3,000 turns in random order: within 1 to 2% of C.
- Build: 2.5 s with the JVM's start, a C compiler 0.6 s, TeaVM and clang 13 s.
- Verdict against C: size **winning**, speed **comparable**, build time **losing**.

### Speech-model kernels

- Seven kernels, checksums equal to C's and TeaVM's. Library 8,704 bytes (C program 17,408).
- Level with C or TeaVM's C, except where C fuses a multiplication and an addition: the eight-lane dot product takes 27 microseconds against C's 15. C without fusing takes 25. Written with `Math.fma` it takes 16.
- Verdict: **comparable**; Java's rounding has its price, and `Math.fma` is the way out.

### Objects without a heap

- Records of a sealed type made in a loop and taken apart by a pattern switch, 100,000,000 of them: 203 ms, C 200, the JVM 923. The loop touches no memory. Library 2,048 bytes, C 8,704.
- An enum with a lambda in each constant, called through a record made on every turn, 100,000,000 turns: 400 ms, C's `switch` 399, the JVM 2,314.
- Lambdas that capture and wrap other lambdas, made on every turn: 325 ms, C 299, the JVM 292. Seven arithmetic instructions, no call.
- Verdict against C: **comparable**. Against the JVM: **winning** or **comparable**.

### The same meaning as on the JVM

- Random programs, compiled once and run on both, every value they assign folded into the result: 240,000 calls in 200 programs over arithmetic, 139,440 calls in 166 programs over objects, no difference. (34 more object programs were refused: an object would have held itself.) Every operator and comparison over all pairs of some twenty extreme numbers.
- One program for each feature (11, one of them every operator by itself; 400 random calls for each function, for two processors) and one for each refusal (15, every expected line and rule), and 16 programs that must stop, with Java's exception, message and line.
- The tests themselves are tested: `src/test/mutants.sh` plants 21 faults in the compiler, one at a time, and every one makes a test fail.
- Linux x64, built on Windows: the colour kernel and the objects give the same results there. ARM64: builds, never run.
