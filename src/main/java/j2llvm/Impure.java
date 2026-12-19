package j2llvm;

/** Start-up code that cannot run while compiling, and why. */
final class Impure extends RuntimeException { Impure(String why) { super(why, null, false, false); } }
