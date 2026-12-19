# j2llvm

Java class files to small native libraries and programs, through LLVM loaded in the JVM. No C compiler, no garbage collector, no runtime: what comes out is the code you wrote, and nothing beside it.

Write plain Java, run and debug it on the JVM, and compile the same class files when you want them native:

```java
import org.teavm.interop.*;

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
java -jar j2llvm-all.jar classes -o shapes.dll
```

`shapes.dll` is 2 KB. Its loop makes an object on every turn and touches no memory: LLVM keeps the objects in registers.

## How objects live without a heap

An object is a value: its class number and its fields, on the stack, or inside the object that holds it. Nothing is allocated, so nothing has to be freed. This works for records, sealed types, pattern switches, interface and virtual calls, default methods, enums with fields and bodies, lambdas and method references, generic records, boxed numbers, and tables in `static final` fields.

A copy must never be noticed. Where it would be, the compiler refuses, names the line and the reason, and says what to write instead:

```
Counter.java:11: [V3-shared] 'Counter' can change after it is made, and here a second copy of it would be needed (stored in a second variable).
    Why: On the JVM both names would mean the same object, so a change made through one is seen through the other. A copy would not see it.
    Instead: Make it a record and build a new one for each change, or keep it in one local variable and pass it to methods, which is allowed.
```

Refused, each with its own message: arrays made at run time, strings as values, collections and other library code, `null` for an object, `==` between objects, a changing object under two names, a structure that contains itself, changing static fields, and `catch`. An exception stops the program with its class, its message and its line.

`static final` values are computed once, when the program is compiled, by running the class's own start-up code on the JVM. Start-up code that could give another result on another day (the clock, files, random numbers) is refused.

## Arithmetic

Exactly Java's: integers wrap, shifts mask their count, division by zero stops, `float` and `double` round after every operation. C compilers fuse `a * b + c` into one operation with one rounding, which is faster and gives other results; Java says so explicitly, with `Math.fma`, and then it is one instruction here too (`--cpu x86-64-v3` or later).

## Native memory and C

`Address`, `@Import` and `@Export` are the names of [TeaVM](https://teavm.org)'s `teavm-interop`, so the same source also builds with TeaVM. `Address` is a C pointer. `@Export(name = "x")` makes a static method a C function; `@Import(name = "x")` calls one. Bindings for C libraries are generated with jextract-teavm, not typed.

## What it needs

JDK 25 on Windows x64. The first run fetches one pinned LLVM and linker (four files, 34 MB, checked by SHA-256) into `~/j2native/j2llvm`. Options: `--target` (Windows and Linux, x64 and ARM64), `--cpu`, `--entry` for a program instead of a library, `--keep` to see LLVM's text and the assembly.

## How it is tested

Random programs are compiled once by javac and run twice, on the JVM and natively, and every result is compared: one kind over all of Java's arithmetic with the numbers where it breaks, one over objects. Beside them, one program for each feature and one for each refusal. `mvn test`; more random programs with `-Dprograms=200 -Dseed=1`.

## Licence

Apache License 2.0.
