package j2llvm.rt;

import org.teavm.interop.Address;

/** Two things the runtime needs that Java has no words for; the compiler writes them itself. */
final class Here {
	/** Eight bytes on the stack of the calling method. */
	static native Address eight();
	/** Ends the program at this instruction. */
	static native void trap();
}
