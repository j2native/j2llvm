package j2llvm;

/** Where a field lies in its object, and what it holds. */
record Place(int at, int size, Ty type) { }
