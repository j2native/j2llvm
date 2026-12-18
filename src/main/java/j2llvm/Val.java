package j2llvm;

/** An entry taken from the stack: its type and the LLVM name of its value. */
record Val(Ty t, String v) { }
