# Examples

Each folder is a Maven project of its own, to be copied and changed. They need JDK 25 and nothing else: no C compiler, no SDK. Build one with `mvn package` in its folder.

## [picture](picture): a Java program with a native inner loop

A filter runs over the pixels of a picture. [`Filters`](picture/src/main/java/picture/Filters.java) is the part that becomes a native library; it uses records, a sealed type and a pattern switch. [`App`](picture/src/main/java/picture/App.java) is an ordinary program on the JVM. It calls `FiltersNative`, which the plugin writes, and then the same class on the JVM, and compares.

```
cd picture
mvn package
java -jar target/picture.jar
```

The library is inside the jar. `mvn j2llvm:dev` builds it again whenever `Filters.java` is saved. With `<targets>` in the pom the jar carries the library for Windows, Linux and macOS, x64 and ARM64, from one build on any of them.

## [calculator](calculator): a small native tool

```
cd calculator
mvn package
target/calc "2 * (3 + x)" x=4
```

Text goes into a tree of records, and the tree is worked out with a pattern switch. Strings, a `HashMap`, exceptions that are caught, an exit code. The tool is one file of 28 KB on Windows. On Linux it needs no library at all, not even C's.

It is ordinary Java: `java -cp target/classes calc.Calc "2 * 3"` does the same, and that is where one sets a breakpoint.

## [graphics-card](graphics-card): computing on the graphics card, for Windows

```
cd graphics-card
mvn package
target\graphics-card.exe
```

Two matrices are multiplied through Direct3D 11, which every Windows has. The program finds the graphics card, compiles a shader of four lines, runs it, and checks every number against the same loop on the processor. No C, no SDK, 13 KB. `@Import(module = "d3d11")` is all it takes to call a function of a Windows library; the methods of Direct3D's objects are called through their addresses, as C does it. The pom names Windows as the target, so it can be built on Linux as well.
