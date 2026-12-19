package tjdk.java.lang;

import j2llvm.rt.*;

/** The exceptions that Java's own operations throw. The compiler calls these; 'at' is the place in the program. */
final class TRaise {
	private static Throwable at(Throwable t, int at) { ((TThrowable) (Object) t).at = at; return t; }
	static Throwable NullPointerException(String m, int at) { return at(new NullPointerException(m), at); }
	static Throwable ArithmeticException(String m, int at) { return at(new ArithmeticException(m), at); }
	static Throwable ClassCastException(String m, int at) { return at(new ClassCastException(m), at); }
	static Throwable ArrayStoreException(String m, int at) { return at(new ArrayStoreException(m), at); }
	static Throwable index(int i, int n, int at) { return at(new ArrayIndexOutOfBoundsException("Index " + i + " out of bounds for length " + n), at); }
	/** Whether System.arraycopy has to fail. */
	static boolean copy(int from, int size, int to, int room, int n) { return (from | to | n) < 0 || from > size - n || to > room - n; }
	static Throwable copied(int from, int size, int to, int room, int n, int at) {
		var m = n < 0 ? "length " + n + " is negative" : from < 0 || to < 0 ? (from < 0 ? "source" : "destination") + " index " + Math.min(from, to) + " out of bounds for length " + (from < 0 ? size : room)
			: "last " + (from > size - n ? "source index " + ((long) from + n) + " out of bounds for length " + size : "destination index " + ((long) to + n) + " out of bounds for length " + room);
		return at(new ArrayIndexOutOfBoundsException("arraycopy: " + m), at);
	}
	/** Nobody took it: say what happened, and end the program as the JVM does. */
	static void uncaught(Throwable t) { Print.text(true, ((TThrowable) (Object) t).told()); Sys.exit(1); Here.end(); }
}
