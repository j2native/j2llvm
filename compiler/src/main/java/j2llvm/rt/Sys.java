package j2llvm.rt;

import j2n.Address;

/** What is asked of the system. The compiler puts SysWindows or SysLinux in its place. */
public final class Sys {
	/** Memory that is all 0, or the address 0. */
	static native Address memory(long bytes);
	/** A few words on the error stream, with as little code as can be. */
	static native void say(Address bytes, int n);
	public static native void write(boolean error, Address bytes, int n);
	public static native void exit(int code);
	/** A clock that only goes forward, and the time since 1970. */
	public static native long nanos();
	public static native long millis();
	/** What main(String[]) is given. */
	static native String[] arguments();
	/** A variable of the environment, or null. */
	public static native String variable(String name);
	/** What ends a line. */
	public static native String line();
}
