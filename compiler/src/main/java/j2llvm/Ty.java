package j2llvm;

import module java.base;

/**
 * What a stack entry or a local variable holds: a number, or a reference with the class it is known as and the classes it can really be.
 * For an object, size is how many bytes are valid behind its pointer, and from says whose memory that is: a local variable's, or a temporary's.
 */
final class Ty {
	static final int TEMP = -1, UNKNOWN = -2, THIS = -3;
	static final Ty I32 = new Ty("i32"), I64 = new Ty("i64"), F32 = new Ty("float"), F64 = new Ty("double"), NULL = new Ty("null", Set.of(), 0);

	final String ll, cls, text; final Set<String> can; final int size, from, site; final boolean fresh;

	private Ty(String ll) { this(ll, null, Set.of(), 0, TEMP, 0, false, null); }
	Ty(String cls, Set<String> can, int size) { this("ptr", cls, can, size, TEMP, 0, false, null); }
	private Ty(String ll, String cls, Set<String> can, int size, int from, int site, boolean fresh, String text) {
		this.ll = ll; this.cls = cls; this.can = can; this.size = size; this.from = from; this.site = site; this.fresh = fresh; this.text = text;
	}

	Ty from(int slot) { return new Ty(ll, cls, can, size, slot, site, false, text); }
	/** Not constructed yet: every copy of this reference carries the number of the 'new' that made it. */
	Ty site(int site) { return new Ty(ll, cls, can, size, from, site, false, text); }
	Ty fresh(boolean fresh) { return new Ty(ll, cls, can, size, from, 0, fresh, text); }
	Ty text(String text) { return new Ty(ll, cls, can, size, from, 0, fresh, text); }
	Ty as(String cls, Set<String> can) { return new Ty(ll, cls, can, size, from, site, fresh, text); }
	boolean wide() { return ll.equals("i64") || ll.equals("double"); }
	boolean real() { return ll.equals("float") || ll.equals("double"); }
}
