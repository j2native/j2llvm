package j2llvm;

/** A call whose target depends on the object: every class that can stand there needs its method compiled. */
record Virtual(String known, String sig) { }
