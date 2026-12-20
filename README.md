<p align="center"><img src="assets/logo.svg" alt="j2native" width="160"></p>

# j2llvm

Java class files to small native libraries and programs, through LLVM loaded in the JVM. No C compiler, no garbage collector, no runtime: what comes out is the code you wrote, and the library code it uses.

Part of [j2native](https://github.com/j2native), beside [j2asm](https://github.com/j2native/j2asm).

You write plain Java, run and debug it on the JVM, and compile the same class files when you want them native:

```java
import j2n.*;

class Shapes {
	sealed interface Shape permits Circle, Rect { }
	record Circle(int r) implements Shape { }
	record Rect(int w, int h) implements Shape { }

	static long area(Shape s) {
		return switch (s) { case Circle(int r) -> 3L * r * r; case Rect(int w, int h) -> (long) w * h; };
	}
	@Export(name = "sum") static long sum(int n) {
		long total = 0;
		for (int i = 0; i < n; i++) total += area(i % 2 == 0 ? new Circle(i & 15) : new Rect(i & 7, i & 31));
		return total;
	}
}
```

```
java -jar j2llvm-all.jar Shapes.java -o shapes.dll
```

The library is 2,560 bytes. The loop makes an object on every turn, and the objects are nowhere to be found in the machine code: LLVM keeps them in registers, and here even works on several turns at once.

**State:** an experiment that works. There are two ways to compile, chosen for a whole program: **without a heap**, for libraries and kernels, where an object is a value; and **with a heap that only grows** (`--heap`), for programs that run and end, with strings, arrays, lists, `null` and `catch`. What it cannot compile it refuses, instead of guessing. The compiler runs on Windows, Linux and macOS, on x64 and ARM64, and builds for all six from any of them; see [Not there yet](#not-there-yet).

## Five minutes

You need JDK 25 and Maven, on Windows, Linux or macOS. LLVM comes by itself the first time, 34 MB on Windows, 84 MB on Linux and 125 MB on macOS. j2llvm itself comes from Maven Central:

```
git clone https://github.com/j2native/j2llvm
cd j2llvm/examples/picture
mvn package
java -jar target/picture.jar
```

This is an ordinary Java program. Its inner loop, the class [`Filters`](examples/picture/src/main/java/picture/Filters.java), was compiled to a native library of 3.5 KB, which lies inside the jar. The method that is called from outside has a name for it:

```java
@Export(name = "apply") static long apply(Address pixels, int count, int which, int strength) { ... }
```

The plugin wrote a class `FiltersNative` beside it, with the same methods and the same types, and that is what the rest of the program calls:

```java
long sum = FiltersNative.apply(picture, width * height, 0, 40);          // picture is a MemorySegment
```

The program also calls `Filters.apply` itself, on the JVM, and compares. That is how such code is tested and debugged: it is Java, and it stays Java.

**In a project of your own** this is all the pom needs, beside the dependency on `io.github.j2native:j2n` for `@Export` and `Address`:

```xml
<plugin>
    <groupId>io.github.j2native</groupId>
    <artifactId>j2llvm-maven-plugin</artifactId>
    <version>0.1</version>
    <executions><execution><goals><goal>build</goal></goals></execution></executions>
</plugin>
```

`mvn j2llvm:dev` stays, and builds the library again a moment after a file is saved. The other two [examples](examples) are a small native tool and a program that computes on the graphics card.

## What is where

- [Goals](#goals) · [The short answer: against C and Rust](#the-short-answer-against-c-and-rust) · [Objects without a heap](#objects-without-a-heap) · [With a heap](#with-a-heap) · [The experiments](#the-experiments) · [C, Rust and this, side by side](#c-rust-and-this-side-by-side) · [What the experiments caught](#what-the-experiments-caught) · [Not there yet](#not-there-yet) · [Use it](#use-it) · [How it works](#how-it-works)

## Goals

1. **Java for the parts people leave Java for:** video and audio engines, number kernels, real-time threads, small tools. As fast as C, as small as C.
2. **Keep the language.** Records, sealed types, pattern switch, interfaces, enums, generics and lambdas, also where there is no heap and no collector.
3. **The same meaning as on the JVM.** The same class files run in both places. Where native code would behave differently, the compiler refuses. It never differs in silence.
4. **Nothing to install but a JDK.** One pinned LLVM is fetched once and checked.

Not a goal: all of Java, native. Whole applications belong on the JVM, which calls these libraries through the Foreign Function and Memory API.

## The short answer: against C and Rust

All three go through LLVM, so the interesting question is whether Java's front half costs anything. Measured with the programs in [`bench`](bench), all built and timed by one script:

| time, the best tenth of the runs | j2llvm | C | Rust | JVM |
|---|---|---|---|---|
| records of a sealed type, pattern switch; one turn | **2.41 ns** | 2.29 | 2.27 | 13.85 |
| an enum with a lambda in each constant; one turn | **3.57 ns** | 3.60 | 2.96 | 20.61 |
| lambdas that wrap lambdas; one turn | **2.64 ns** | 2.58 | 2.46 | 2.41 |
| colour kernel, as written; one frame | **15.1 ms** | 14.7 | 14.6 |  |
| colour kernel, vectorised; one frame | **1.85 ms** | 1.88 | 1.84 |  |
| colour kernel, vectorised, for this processor; one frame | **0.485 ms** | 0.485 | 0.463 |  |

| library, stripped, bytes | j2llvm | C without its runtime | C as usual | Rust `no_std` | Rust as usual |
|---|---|---|---|---|---|
| shapes | **2,048** | 2,048 | 8,704 | 2,560 | 285,184 |
| functions | **2,560** | 2,560 | 8,704 | 3,584 | 285,696 |
| colour | **4,608** | 4,608 | 11,264 | 9,728 | 287,744 |
| a program: counts primes, prints a line | **2,560** | | 10,752 | | 298,496 |

- **Speed:** level with C to 5% behind it by the best tenth of the runs; by the middle one, up to 11% behind in the first row. Rust is level as well, and in one loop, the enum, it takes 17% less time than both. Against the JVM: 5.8 times as fast where objects are made and taken apart, level where the JVM manages to dissolve the lambdas itself.
- **Size:** the same as C without its runtime, to the byte. So the small files are not cleverer code: C and Rust normally carry their start-up and their library along, and here there is nothing to carry. C can do the same by hand.
- **Build time:** slower. One and a half to two seconds with the start of the JVM, where clang takes about 0.6 and rustc about 0.8.

## Objects without a heap

An object is a value: its class number and its fields, on the stack, or inside the object that holds it. Nothing is allocated, so nothing has to be freed. The compiler sees the whole program, so a call through an interface is a switch over the classes that really reach that place, with a direct call in each arm, and LLVM dissolves the rest.

**Works:** records, sealed types, pattern switch with guards and nested patterns, interface and virtual calls, default methods, abstract classes, enums with fields and bodies, lambdas and method references, also ones that wrap each other, `java.util.function`, generic records, boxed numbers, `equals` and `hashCode` of records, tables in `static final` fields, and the JDK's own arithmetic (`Math`, `Integer`, `Long`, `Float`, ...), compiled from the JDK's class files.

**A copy must never be noticed.** Where it would be, the compiler refuses, names the line and the reason, and says what to write instead:

```
Counter.java:11: [V3-shared] 'Counter' can change after it is made, and here a second copy of it would be needed (stored in a second variable).
    Why: On the JVM both names would mean the same object, so a change made through one is seen through the other. A copy would not see it.
    Instead: Make it a record and build a new one for each change, or keep it in one local variable and pass it to methods, which is allowed.
```

**Strings** that stand in the program are fixed data: they can be kept, passed, compared, switched on, and read with `length`, `charAt`, `indexOf`, `startsWith`, `equalsIgnoreCase` and their like. Making a new one needs a heap.

**Refused,** each with its own message: arrays made at run time, new strings, collections and other library code, `null` for an object, `==` between objects, a changing object under two names, a structure that contains itself, changing static fields, and `catch`. An exception stops the program with its class, its message and its line, as in `Engine.java:52: java.lang.ArithmeticException: / by zero`.

**`static final` values** are computed once, when the program is compiled, by running the class's own start-up code on the JVM. Start-up code that could give another result on another day (the clock, files, random numbers) is refused.

**Arithmetic is exactly Java's.** Integers wrap, shifts mask their count, division by zero stops, and `float` and `double` round after every operation. C compilers may fuse `a * b + c` into one operation with one rounding; in Java that is written `Math.fma`, and then it is one instruction here too (`--cpu x86-64-v3` or later).

## With a heap

```
java -jar j2llvm-all.jar classes -o tool.exe --main my.Tool -O z
```

With `--heap`, or `--main` for a program with a `main(String[])`, an object is a pointer, as on the JVM: `null`, `==`, lists and trees, two names for one object that changes, arrays of every type with Java's checks, static fields that change, `catch` and `finally`, lambdas, records with `toString`, strings and `StringBuilder`. Nothing is freed before the program ends, so this is for tools that run and end, not for servers. There is one thread.

- **The library is small and its own: `tjdk`.** `String`, `StringBuilder`, the number classes, `Throwable`, `System.out`, `ArrayList`, `HashMap`, `LinkedHashMap`, the sets, `Arrays`, `Collections`, `List.of`, `Comparator`. The collections started from [TeaVM](https://teavm.org)'s. They behave as the JDK's do, down to the order of a `HashMap` and the words of an exception. Streams, files, threads, `String.format` and dates are not there, and are refused at the line that asks for them.
- **Only what is used is in the program.** The compiler follows which classes really reach each place, so `list.get(0).toString()` can only go to classes that were put into a list.
- **An exception is a second result** of the methods it can pass through. A method that is never called from inside a `try` has none, and costs nothing.
- **Start-up code** (`static { }`) runs while compiling when it does nothing but work out values, and what it made becomes fixed data; otherwise it runs at the first use, as on the JVM.

| the same source, as a Windows program | j2llvm | TeaVM's C, then clang `-Oz -flto` |
|---|---|---|
| a `HashMap`, an `ArrayList` and a `StringBuilder`, 1,000 entries | **11,776 bytes** | 50,176 |
| [jr](https://github.com/jarrunner/jr) 1.9.0, a launcher for Java apps: 117 files, 10,965 lines, unchanged | **282,112 bytes** | 678,400 |

Both exes of jr have the same icon, manifest and version text. They were compared in launches with random settings, command lines and sets of installed Javas, 1,280 with a first version of the exe and 1,000 with this one: the same output and exit code every time. jr's own tests for downloads and updates passed as well.

One difference got through the first round and was found a day later: a windowed app that crashed at its start showed no error window. A C program begins by telling C's library that it has a console, and a program from this compiler did not. Now it does when it uses that library on Windows, and the window is there. A second one showed on GitHub's machines: on Windows Server 2022 the exe ended in 45 of 50 starts. Java, started inside jr's process, asked C's library to set the mode of a standard file, number 0, 1 or 2, that jr had already closed when it gave up its console. C's own start-up code makes such a call give back an error instead, so the shipped exe went on. Now a program from this compiler does the same (see [Details](#details)), and it no longer ended once in 50 starts. Since then jr, with that mistake also mended in its own source, has been compared with the shipped exe on Windows Server 2022 and 2025, on Windows on ARM64 (275,968 bytes there) and on Linux on x64 and ARM64: message windows, consoles, refused options, signing and jr's own tests gave the same results. Of 1,000 random launches on each Linux machine, five differed, and in those the shipped jr crashed on an emoji, a fault of its own. Not tried: macOS and installed apps.

Two things beside the Java source are needed for that exe. jr calls functions of C's library (`fopen`, `fputs`, `time`), so it is linked with the one that is part of Windows, the UCRT, as the shipped exe is. It has to be that one: jr also looks for it by name while it runs, and with the older `msvcrt.dll` there would be two. And one Windows function takes a structure by value, which `@Import` cannot express, so jr has a C macro for it; here it is a C file of three lines, compiled with clang. A program that does not ask for such things needs neither.

## The experiments

One Windows 11 laptop (Ryzen 5800H) in December 2026, LLVM 23.1.8 here, clang 23.1.1, rustc 1.100, JDK 25. It is a working computer, busy and warm while this was measured, not a test bench. So every version of a program runs many times in random order, and the tables give the time that the best tenth of the runs stayed under, and the middle one. Compare within a row; the times themselves would be shorter on a quiet computer.

### 1. Does Java's front half cost anything in a tight loop?

**Question.** A video player's colour conversion (BT.709 YUV 4:2:0 to BGRA, fixed point, a 608-column crop of a 1920x1080 frame), once as one would write it and once over pixel pairs, which LLVM can vectorise. The Java source also builds with TeaVM and is not changed for this compiler.

**Result.** The pixels are the same, every byte: 48 runs of this compiler's library (both forms, two flag sets, 1 and 8 threads, random and realistic frames, three rounds), in an audit of 336 runs of C, Rust, TeaVM, the JVM and this, without one difference.

| ms a frame: best tenth / middle | j2llvm | C | Rust |
|---|---|---|---|
| as written, any x64 processor | 15.12 / 17.06 | 14.67 / 16.53 | 14.59 / 16.73 |
| as written, this processor | 10.69 / 11.39 | 10.31 / 10.88 | 11.14 / 11.82 |
| pairs, any x64 processor | 1.85 / 2.50 | 1.88 / 2.46 | 1.84 / 2.38 |
| pairs, this processor | 0.48 / 0.63 | 0.48 / 0.63 | 0.46 / 0.61 |

In the same audit TeaVM's C route, without a collector, gave a library of 79,872 bytes. The JVM ran the pairs form at about a quarter of the speed (91 frames a second against 368, middle of three on one thread), because its compiler does not vectorise this loop.

### 2. What do objects cost without a heap?

**Question.** A sealed interface, three records, a pattern switch and an interface call: an object is made, matched and measured on every turn, 20 million turns at a time. The C twin is a tagged union, the Rust twin an `enum` with `match`.

| ns a turn: best tenth / middle | j2llvm | C | Rust | JVM |
|---|---|---|---|---|
| one object made, matched, measured | 2.41 / 3.10 | 2.29 / 2.79 | 2.27 / 2.75 | 13.85 / 17.04 |

The machine code of the Java loop uses registers only: no memory access, no call.

### 3. What do enums and lambdas cost?

**Question.** An enum with a lambda in each constant, called through a record made on every turn (`steps`); and lambdas that capture a number and wrap another lambda, made on every turn (`wrapped`). C uses a `switch` and plain functions, Rust a `match` and closures.

| ns a turn: best tenth / middle | j2llvm | C | Rust | JVM |
|---|---|---|---|---|
| `steps` | 3.57 / 3.98 | 3.60 / 3.88 | 2.96 / 3.45 | 20.61 / 21.81 |
| `wrapped` | 2.64 / 3.03 | 2.58 / 3.01 | 2.46 / 2.97 | 2.41 / 2.80 |

In `wrapped` the lambdas are gone from the machine code: a few additions and shifts, no call. That is also where the JVM's own compiler is at its best.

### 4. Speech-model kernels

**Question.** Matrix tiles, half-float conversion and 8-bit dot products over native memory, against C (AVX2, FMA) and against TeaVM's C. Microseconds a call, best of nine; the checksums are equal everywhere.

| kernel | C | TeaVM, then clang | j2llvm |
|---|---|---|---|
| transpose | 9 | 8 | 7 |
| half to float | 3 | 36 | 3 |
| half to float, in two passes | | 4 | 4 |
| 8-bit dot product | 64 | 63 | 53 |
| 8-bit dot product, eight lanes | 15 | 11 | 27, with `Math.fma` 16 |
| matrix tile, sums in 32 locals | | 36 | 34 |
| matrix tile, sums in 8 locals | | 124 | 99 |
| matrix tile, sums in memory | 36 | 619 | 496 |

Two lines need an explanation. **The eight lanes:** C fuses the multiplication and the addition and Java may not; C told not to fuse takes 25. **The last line:** C keeps its 32 sums in a local array. Java without a heap has no local arrays, so the sums lie in native memory, and LLVM must assume that they overlap with the input. With the sums in local variables it is as fast as C.

Rust was not measured on these. Inferred: on the eight lanes it should stand where C without fusing stands, about 25, since Rust does not fuse on its own either and uses the same LLVM; on the last line where C stands, since it has local arrays.

### 5. Is it the same program as on the JVM?

**Question.** Speed is worth nothing if a result is different once in a million. So random programs are compiled once by javac and run twice, on the JVM and natively, with every value they assign folded into the result.

- Arithmetic: 200 programs, 240,000 calls, no difference. Every operator, conversion and comparison also runs over all pairs of some twenty extreme numbers (`MIN_VALUE`, `-0.0`, the smallest subnormal, infinities, NaN).
- Objects: 166 programs, 139,440 calls, no difference. 34 more were refused, because an object would have held itself.
- Programs with a heap: 70 programs, 58,800 calls, no difference. Objects that change under several names, `null`, arrays, lists, maps, strings, static fields, and exceptions of every kind, thrown and caught.
- One program for each feature (12, and 5 more that need a heap; the 12 run in both modes), one for C functions called by their address, one for each kind of refusal (19, with the exact line and rule), and 19 programs that must stop with Java's exception at Java's line.
- Whole programs, started by `java` and natively with the same command lines and variables of the environment: the same output and exit code. Bytes that are no UTF-8 become the same characters as in the JDK, tried with 200,000 random pieces.
- The bindings: calls with every type give what the JVM gives, and eleven wrong calls do not compile. Critical methods get Java arrays, 60,000 times, while the garbage collector moves them.
- **The tests are tested.** [`mutants.sh`](compiler/src/test/mutants.sh) plants 115 faults in the compiler, in `tjdk`, in the bindings and in the plugin, one at a time, some of them only on Windows, only on Linux or only on macOS. All are noticed now. At first it was 12 of 19, see below, and 25 of the 30 in what the heap brought; the others showed holes in the tests. In the newest part two showed holes, and two showed code that nothing needed, which is gone.

### 6. Other systems

The Linux x64 library, built on Windows from the same class files, gives the same pixels and the same sums under WSL, and stops with the same messages. The compiler runs on Linux too, and all of its tests pass there.

**A program for Linux that calls no C function needs nothing from the system but the kernel:** one file, no C library, no loader, so it runs on any distribution and in an empty container. A program that prints its arguments and two variables of the environment is 7 KB. One that does call C functions is started by C's own start-up code and shares its output with it. Either can be built on Windows, where there is no Linux library to link with: the names of the GNU C library are known to the compiler, and a misspelt one is found while linking.

**The oldest Linux** for a program or library that calls C functions is one with glibc 2.17, of 2012, whatever it was built on. Only a function that came later asks for the version it came with. A program with files, a library opened while it runs, a thread that calls back, and C's own `environ` and `stdout` runs on CentOS 7, on x64 and, under emulation, on ARM64.
 Among the tests is a launcher without a heap that loads the JVM into its own process and runs a Java app there. 
**macOS** 11 and later can be built for on any system too, without a Mac and without Apple's SDK: the names in C's library are known to the compiler here as well. Every file asks that library for what it needs from the system, also one that calls no C function itself, because macOS promises nothing about the calls of its kernel. ARM64 Macs run only signed files, so the linker signs them, without saying who made them. A program that people download with a browser needs a signature of yours and Apple's check on top, like any other. Files for ARM64 are larger, because their parts begin on pages of 16 KB: the calculator of the [examples](examples) is 67 KB there and 37 KB on x64.

**On machines that are not ours:** [a workflow](.github/workflows/machines.yml) runs all tests, the random programs included, on six machines of GitHub's: Windows, Linux and macOS, each on x64 and on a real ARM64 processor. They pass on all six, and the examples are built there with the Maven plugin. Each machine also builds one library and one program for all six targets, and the files have to be the same on every machine, byte for byte. They are. That comparison has found what no other test did: on Windows the linker wrote the path of the build into every program for ARM64 Macs. How fast the code is on ARM64 has not been measured.

## C, Rust and this, side by side

| | C | Rust | Java through j2llvm |
|---|---|---|---|
| speed | the measure | level with C, faster in one loop | level with C to 5% behind |
| smallest library, the three above | 2 to 5 KB, without its runtime | 2.5 to 10 KB, `no_std` | 2 to 5 KB |
| as usually built | 9 to 11 KB | about 285 KB | the same 2 to 5 KB |
| integer overflow | undefined for signed numbers | stops in debug builds, wraps in release | always wraps |
| division by zero | undefined | stops | stops, with the line |
| `a * b + c` on floats | may be fused | never fused | never fused; `Math.fma` |
| types with cases | union and tag, by hand | `enum` and `match`, checked complete | sealed types and pattern switch, checked complete |
| memory of objects | by hand | ownership and borrowing, checked | values; or a heap that is never freed |
| native memory, arrays | unchecked | slices checked, raw pointers unchecked | `Address` is unchecked, like a C pointer; tables are checked |
| data races | possible | refused by the compiler | possible through `Address` |
| heap, strings, collections | yes | yes | yes, without freeing |
| debugging | native debugger | native debugger | any Java debugger, on the JVM, with the same class files |

Plainly: **Rust gives more.** It frees memory, has a real library, safe slices and a compiler that refuses data races. What this offers is that it is Java: the language, the IDE, the tests and the debugger you already have, and the same code on both sides of a program whose other half runs on the JVM.

## What the experiments caught

1. **"Needs only a JDK" was not true at first.** LLVM's library needs `libc++.dll`, and Windows was quietly taking it from the clang folder on the `PATH`. Only the run with an empty `PATH` showed it.
2. **A steady 4% behind C.** javac writes `x < 0 ? 0 : x > 255 ? 255 : x` as three jumps to one place, and LLVM no longer saw a minimum and a maximum in them. One clean-up pass before LLVM's own pipeline, and it does. Two earlier explanations, wrapping arithmetic and the index calculation, were tested and were wrong.
3. **Lambdas around lambdas were refused,** because a field of an interface type was given room for everything the type could be. Now the compiler follows which classes really reach each field, which also made generic records work.
4. **The first random tests looked at too little.** Of 19 planted faults, seven went unnoticed, NaN in comparisons among them (two of the seven turned out to be harmless).
5. **Start-up code with an effect, in a class whose fields nobody reads,** would have been skipped in silence. Now it is refused.

## Not there yet

- **Freeing memory.** Regions that are freed as a whole are next, when a program needs them. A collector is not planned here, but the objects leave room for one.
- **Threads and atomics.**
- **The rest of the library:** streams, files, `String.format`, regular expressions, dates.
- **A stack trace:** an exception knows the one line where it was made, and that may be a line of the library. An implicit `NullPointerException` has no message, and a `ClassCastException` a shorter one than on the JVM. Running out of memory ends the program and cannot be caught.
- **A value that holds a function that again holds such a value** is refused even when the nesting would end: the compiler knows which classes reach a field, not how deep.
- **`Math.sin`, `exp`, `log` and their like** outside of tables computed at compile time.
- **A C function that takes any number of arguments and is known only by its address.** With an `@Import` such functions work, see [Details](#details).

## Use it

`Address`, `@Export`, `@Import` and `Function` are in the package `j2n`, a jar of its own with no dependencies, for javac and the JVM. Their names and the idea come from [TeaVM](https://teavm.org), and sources that use TeaVM's own `org.teavm.interop` compile as well, so one source can build with both.

### With Maven

`j2llvm:build` runs before the project is compiled. It takes the methods marked `@Export` in the project's sources and everything they use, builds the library into the project's classes, at `native/windows-x64/name.dll`, and adds the bindings to the sources. So one module can hold both sides. Classes of other jars come along when the native part uses them. Settings go into `<configuration>`:

- `name`: what the library or program is called, by default the project's `artifactId`.
- `targets`: `windows-x64`, `windows-arm64`, `linux-x64`, `linux-arm64`, `macos-x64`, `macos-arm64`, one or several, whatever system this is. By default the one it runs on.
- `main`: a class with `main(String[])`. The result is then a program, in `target`, with a heap. `entry` names an exported method instead, for a program without one.
- `level` (0 to 3, `s`, `z`), `cpu`, `heap`, `messages`, `link`, `bindings`, `sources`, `skip`: as on the command line.

A project that is a Java module says `requires j2n;` and needs version 3.14.1 or later of `maven-compiler-plugin`; older ones cannot read class files of Java 25.

### On the command line

```
java -jar j2llvm-0.1-all.jar src -o my.dll --bindings generated
```

`j2llvm-0.1-all.jar` holds the compiler and all it needs. It is on the [releases](https://github.com/j2native/j2llvm/releases) page, and on Maven Central as `io.github.j2native:j2llvm:0.1`, classifier `all`; a build of this repository leaves it in `compiler/target`.

The compiler takes Java sources, a file or a folder, or class files. From a folder it compiles the classes with exported methods and what they use, so the rest of the project may call this very library. With `--watch` it stays, and builds again when a file is saved. For a small library it took a quarter of a second from saving the file to the new library, after the first ten times, on a busy laptop; the first build takes about two seconds.

### Calling the library from the JVM

The bindings need the jar `j2n`. They find the library in the folders of `-Dj2n.path`, or on the class path at `native/windows-x64/my.dll`, also inside a jar; then it is copied to `~/j2native/libraries` first. A library that was made from other sources than its bindings is refused when it is loaded.

A call is a plain downcall of the Foreign Function and Memory API. A function that gives back its argument takes 9 to 12 ns, and 7 to 9 ns when it is exported as critical. That also lets it take a Java array as it is: adding up 2,048 ints took 220 to 270 ns this way, 500 to 510 ns when they were copied to native memory first, and 380 to 390 ns in plain Java. That library was built for this processor (`--cpu native`); built for any x64 processor it was slower than plain Java in both ways. (Middle one of nine rounds, two to seven times, on a processor that was held at 2.0 of its 3.2 GHz.) An exception in the library cannot come back to the JVM: without a handler of its own it ends the process, with its message. A library with a heap may be used by one thread at a time.

### Details

The first run fetches LLVM and its linker from the [llvm-mingw](https://github.com/mstorsjo/llvm-mingw) release into `~/j2native/j2llvm`, and checks them against a SHA-256 in the source: on Windows six files, 34 MB, on Linux and macOS the whole release, 84 and 125 MB (`tar` and `xz` open it; macOS has both).

- `@Export(name = "x")` makes a static method a C function. Its parameters and result are numbers and `Address`, which is a C pointer.
- `@Export(name = "x", critical = true)` is for a function that is done in well under a millisecond and is called very often, or with Java arrays. The bindings then call it without telling the JVM that the thread has left Java, and take `MemorySegment.ofArray(array)` with no copy. In return the garbage collector waits until the function is back, and every thread that needs it waits too. So it must not wait for anything, and it must not call back into Java: that ends the JVM. A call through an address is refused in it for this reason; what a C function does that it calls with `@Import`, the compiler cannot see. For callers in C nothing changes.
- `@Import(name = "x", module = "m")` calls a C function of the library `m`, which needs no header and no import library, also when it is built on another system. Without a module it is one of `kernel32.dll`, or of C's own libraries on Linux and macOS, `dlopen` and `pthread_create` among them. On macOS `module = "Metal.framework"` names a framework, and a library that is named without a folder is looked for beside the program, in `/usr/local/lib` and in `/usr/lib`. Bindings are generated from C headers with [jextract-teavm](https://github.com/jarrunner/jextract), not typed by hand.
- **C functions with any number of arguments,** as in `printf(format, ...)`: the compiler has to know where the dots are, because on some systems what stands in their place is passed in another way. For those of C's own library, `printf`, `open`, `fcntl`, `ioctl` and their like, it knows. For others `@Import(name = "x", module = "m", variadic = 1)` says how many arguments stand before the dots. As in C, a `float` behind them arrives as a `double`, and a small number as an `int`. Each `@Import` still has a fixed list of parameters, so every combination that is needed gets a method of its own.
- **Old forms on macOS:** under some plain names the library keeps a function as it was long ago; `stat` on x64 answers with a structure that no header describes any more. C programs never notice, as the headers put another name in its place. The same is done here, in compiled programs and on the JVM.
- A C function that is found while the program runs (`GetProcAddress`, `dlsym`) is called through its address. An abstract class that extends TeaVM's `Function` says how, `abstract class AddFn extends Function { abstract int call(int a, int b); }`, and `((AddFn) (Object) address).call(1, 2)` calls it. An address of 0 stops with a NullPointerException. The other way round, `Function.get(MyFn.class, MyClass.class, "method")` is a static Java method as a C function, for C code that calls back.
- `--link` gives the libraries of `@Import` methods that name none, as they come from bindings for TeaVM: a file, or on Windows also the bare name of one that is part of the system, such as `--link ucrtbase`. That works for `windows-arm64` on an x64 PC too.
- **An object file** comes out when the name after `-o` ends in `.o` or `.obj`, for a C compiler to link with its own code. It has no entry point of its own. `memcpy` and its kin come from C's library then, and C's linker has to be given the libraries that the `@Import` methods name.
- **A program for Windows that uses C's library** tells it two things before it begins, as C's own start-up code does. There is a console. And a wrong argument, such as the number of a file that is closed, gives an error back instead of ending the process, as in every program built with mingw; one from Microsoft's compiler ends there. A library says none of this, as it is for the program that loads it to decide.
- **What only C's start or end would run** is refused, where it can be seen: an object file with code that runs before `main`, as a constructor of C++ is, in a program for Linux and in anything for Windows; and `_onexit` or `_crt_atexit` in a program for Windows. Inside a static library (`.a`, `.lib`) such code is not seen.
- **On the JVM** the same classes run without an agent: `Address` is written on the Foreign Function and Memory API. A program that calls C functions (`@Import`, `Function`) is started with `-Djava.system.class.loader=j2n.Loader`, which gives those methods a body while their classes are loaded. The library of a function is named with `@Import(module = "user32")` or `-Dj2n.libraries=user32;gdi32`.
- An `Address` is a number, so `a == b` and `a == null` are refused; on the JVM they would ask about a Java object. Compare with `toLong()`. Sources with TeaVM's names keep TeaVM's meaning.
- `--target` builds for Windows, Linux or macOS, x64 or ARM64; `--cpu` names the processor; `-O` sets how hard LLVM works, `s` and `z` for size instead of speed; `--heap` chooses the heap; `--main` makes a program from a class with a `main`, `--entry` one that starts at an exported method (without a heap; on Linux and macOS the method may take an `int` and an `Address`, as C's `main` does); `--keep` leaves LLVM's text and the assembly beside the result.

`mvn install` runs the tests, more random programs with `-Dprograms=200 -Dseed=1`. `bash bench/run.sh` builds and times everything in the tables above except the speech kernels and the audit of 336 runs. Those two live in a TeaVM fork, because they compare with TeaVM as well: [`kernel-whisper/run.sh`](https://github.com/j2native/teavm/blob/experiment/no-gc/kernel-whisper/run.sh) and [`kernel-yuv/run.sh`](https://github.com/j2native/teavm/blob/experiment/no-gc/kernel-yuv/run.sh). Set `J2LLVM` to the path of this compiler's `-all.jar`, and they add its column.

## How it works

1. **Read** the class files with the JDK's own `java.lang.classfile`, from the exported methods on, and only what they reach. A lambda becomes an ordinary class first.
2. **Follow the classes:** the program is translated again and again until no field, parameter or result is reached by a class that was not known there before. Then every object has its size and every call its targets.
3. **Write LLVM's text.** Locals, stack entries and objects all lie on the stack; LLVM's first pass turns them into registers, so no data-flow analysis is needed here.
4. **LLVM**, loaded into the same JVM through FFM (bindings by jextract), optimises and writes the object file. **lld** links it.

The compiler is about 3,400 lines of Java, `tjdk` another 1,500. The runtime, 450 lines, is Java too, compiled by the compiler itself and linked only when needed: the heap, the message of an exception, `%` on floats, the command line, and the memory functions that LLVM calls on its own.

## Licence

Apache License 2.0; what comes from others is in [NOTICE](NOTICE). Not affiliated with TeaVM, LLVM or Oracle.
