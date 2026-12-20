package j2llvm.rt;

import j2n.Address;

/** What the runtime and tjdk need and Java has no words for; the compiler writes these itself. */
public final class Here {
	/** Eight bytes on the stack of the calling method. */
	static native Address eight();
	static native Address sixteen();
	/** A call to the kernel of Linux: its number, then up to six numbers. A result between -4095 and -1 is an error. */
	static native long kernel(int number, long a, long b, long c, long d, long e, long f);
	/** Whether the processor is an ARM64, and whether this is a library: both known while compiling. */
	static native boolean arm();
	static native boolean library();
	/** On Linux: the stack as the program found it, and the end of the program, which C may want to hear of. */
	static native Address stack();
	static native void leave(int code);
	/** Ends the program at this instruction. */
	static native void trap();
	/** Says that nothing comes back to this place. */
	public static native void end();
	/** Where an object lies: its class number (4 bytes), then its fields. An array and a string have their length at 4 and their elements at 8. */
	public static native Address address(Object o);
	/** A new string of n characters, all 0, to be filled before anyone else sees it. */
	public static native String text(int n);
	/** A new array of n elements, of the same class as this one. */
	public static native <T> T like(T array, int n);
	/** Inside a box class: its object number i of those that stand for small numbers. */
	public static native Object small(int i);
	/** The class of an object. */
	public static native Class<?> type(Object o);
	/** The names of the source files that the places of exceptions mean. */
	public static native String[] files();
}
