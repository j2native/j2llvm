package tjdk.java.lang;

import j2llvm.rt.*;

/** java.lang.Throwable, with one place instead of a whole stack: where it was made. */
public class TThrowable {
	/** A source file and a line, as the compiler numbers them; set where the object is made. */
	int at;
	private String message;
	private TThrowable cause;
	private TThrowable[] suppressed;

	public TThrowable() { }
	public TThrowable(String message) { this.message = message; }
	public TThrowable(String message, TThrowable cause) { this.message = message; this.cause = cause; }
	public TThrowable(TThrowable cause) { this.cause = cause; message = cause == null ? null : cause.toString(); }
	protected TThrowable(String message, TThrowable cause, boolean suppression, boolean trace) { this(message, cause); }

	public String getMessage() { return message; }
	public String getLocalizedMessage() { return getMessage(); }
	public TThrowable getCause() { return cause; }
	public TThrowable initCause(TThrowable c) { if (c == this) throw new IllegalArgumentException("Self-causation not permitted"); if (cause != null) throw new IllegalStateException("Can't overwrite cause with " + (c == null ? "a null" : c.toString())); cause = c; return this; }
	public TThrowable fillInStackTrace() { return this; }
	public final void addSuppressed(TThrowable t) {
		if (t == this) throw new IllegalArgumentException("Self-suppression not permitted"); if (t == null) throw new NullPointerException("Cannot suppress a null exception.");
		var n = suppressed == null ? 0 : suppressed.length; var more = new TThrowable[n + 1]; for (int i = 0; i < n; i++) more[i] = suppressed[i]; more[n] = t; suppressed = more;
	}
	public final TThrowable[] getSuppressed() { return suppressed == null ? new TThrowable[0] : suppressed.clone(); }
	@Override public String toString() { var m = getLocalizedMessage(); var n = getClass().getName(); return m != null ? n + ": " + m : n; }
	public void printStackTrace() { Print.text(true, told()); }

	String told() {
		var s = ""; var t = this;
		for (int i = 0; t != null && i < 10; i++, t = t.cause) s += (i == 0 ? "" : "Caused by ") + (t.at == 0 ? "" : Here.files()[t.at >>> 16] + ":" + (t.at & 0xFFFF) + ": ") + t + "\n";
		return s;
	}
}
