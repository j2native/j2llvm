package j2llvm.rt;

import j2n.Address;

/** What the runtime and tjdk need and Java has no words for; the compiler writes these itself. */
public final class Here {
	/** Eight bytes on the stack of the calling method. */
	static native Address eight();
	/** Ends the program at this instruction. */
	static native void trap();
	/** Where an object lies: its class number (4 bytes), then its fields. An array and a string have their length at 4 and their elements at 8. */
	public static native Address address(Object o);
	/** A new string of n characters, all 0, to be filled before anyone else sees it. */
	public static native String text(int n);
}
