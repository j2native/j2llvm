package j2llvm.rt;

import org.teavm.interop.Address;

/** An exception in a program without a heap: say what happened, on the error stream, and stop. */
final class Stop {
	static void windows(Address text, int length) { Win.WriteFile(Win.GetStdHandle(Win.STD_ERROR_HANDLE), text, length, Here.eight(), Address.fromLong(0)); Here.trap(); }
	static void linux(Address text, int length) { Posix.write(Posix.STDERR_FILENO, text, length); Here.trap(); }
}
