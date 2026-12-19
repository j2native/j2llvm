package tjdk.java.lang;

import j2llvm.rt.*;
import java.util.Objects;
import tjdk.java.io.TPrintStream;

public final class TSystem {
	public static final TPrintStream out = new TPrintStream(false), err = new TPrintStream(true);
	public static int identityHashCode(Object o) { return o == null ? 0 : (int) (Here.address(o).toLong() >>> 3); }
	public static void exit(int code) { Sys.exit(code); }
	public static long nanoTime() { return Sys.nanos(); }
	public static long currentTimeMillis() { return Sys.millis(); }
	public static String getenv(String name) { return Sys.variable(Objects.requireNonNull(name)); }
	public static String lineSeparator() { return Sys.line(); }
}
