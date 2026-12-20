package j2llvm;

/** What a reference is here. With a heap: an object, whatever its class. Without: an object stored by value, a fixed table, a string, or something that may only be thrown. */
enum Kind { NUMBER, POINTER, NULL, OBJECT, VALUE, TABLE, TEXT, THROWN }
