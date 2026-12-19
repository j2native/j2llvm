package j2llvm;

/** What a reference is here: an object stored by value, a native address, a fixed table, a string, or something that may only be thrown. */
enum Kind { NUMBER, VALUE, POINTER, TABLE, TEXT, THROWN, NULL }
