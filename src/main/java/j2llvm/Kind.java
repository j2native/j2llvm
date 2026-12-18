package j2llvm;

/** What a reference is here: an object stored by value, a native address, fixed data, or something that may only be thrown. */
enum Kind { NUMBER, VALUE, POINTER, TABLE, THROWN, NULL }
