package j2llvm.rt;

import j2n.Address;

/** The end of a program: without a heap that is every exception. Say what happened, on the error stream, and stop. */
final class Stop {
	static void with(Address text, int length) { Sys.say(text, length); Here.trap(); }
	/** There is no memory left, not even for an exception. */
	static void memory() { var p = Here.eight(); p.putLong('n' | 'o' << 8 | ' ' << 16 | 'm' << 24 | (long) 'e' << 32 | (long) 'm' << 40 | (long) '.' << 48 | (long) '\n' << 56); Sys.say(p, 8); Here.trap(); }
}
