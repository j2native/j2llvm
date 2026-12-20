package tjdk.java.lang;

/** The JDK's reports itself to the flight recorder. */
public class TError extends Throwable {
	public TError() { }
	public TError(String message) { super(message); }
	public TError(String message, Throwable cause) { super(message, cause); }
	public TError(Throwable cause) { super(cause); }
	protected TError(String message, Throwable cause, boolean suppression, boolean trace) { super(message, cause, suppression, trace); }
}
