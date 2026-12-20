# Changes

## 0.1 (2026-12-20)

The first version: class files or Java sources to native libraries and programs for Windows, Linux and macOS, on x64 and ARM64, through LLVM 23.1.8 loaded in the JVM.

- **Without a heap,** for libraries and kernels: records, sealed types, pattern switch, interfaces, enums, generics, lambdas, boxed numbers, fixed tables, strings that stand in the program. What cannot keep its meaning is refused, with the line, the reason and a way out.
- **With a heap that only grows** (`--heap`, `--main`), for programs that run and end: `null`, arrays, strings, `ArrayList`, `HashMap` and their kin, exceptions that are caught, start-up code, from a small class library of its own.
- **Programs on Linux** need no C library unless they call C functions. Then C's own start-up code runs first, and glibc 2.17 of 2012 or later is needed. They can be built on Windows, and the other way round.
- **Programs and libraries for macOS** 11 and later can be built on any system as well, without a Mac and without Apple's SDK.
- **`--bindings`** writes the classes through which the JVM calls a library, with the same methods and types. A library that was not made together with them is refused when it is loaded.
- **`@Export(name = "x", critical = true)`** for short functions that are called very often or with Java arrays: the bindings make a cheaper call of it, and the array is not copied. The garbage collector waits for such a call, and it cannot call back into Java.
- **Java sources** as input, and **`--watch`**, which stays and builds again when a file is saved.
- **A Maven plugin:** `j2llvm:build` makes the library or the program and the bindings before the project is compiled; `j2llvm:dev` stays and watches.
- **`@Import(name, module)`** calls functions of any system library without headers or import libraries, also those that take any number of arguments, as `printf` and `open` do.
- **An object file** instead of a library, for a C compiler to link.
- **On the JVM** the same classes run without an agent, with the small jar `j2n`.
- **On Maven Central** as `io.github.j2native:j2n`, `j2llvm` and `j2llvm-maven-plugin`. `j2llvm` also has the compiler with all it needs in one jar, classifier `all`.
