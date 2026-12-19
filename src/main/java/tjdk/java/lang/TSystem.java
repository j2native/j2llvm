package tjdk.java.lang;

import j2llvm.rt.*;
import tjdk.java.io.TPrintStream;

public final class TSystem {
	public static final TPrintStream out = new TPrintStream(false), err = new TPrintStream(true);
	public static int identityHashCode(Object o) { return o == null ? 0 : (int) (Here.address(o).toLong() >>> 3); }
	public static void exit(int code) { Sys.exit(code); }
	public static String lineSeparator() { return Sys.line(); }
}
