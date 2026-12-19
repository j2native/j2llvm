package j2llvm;

/** One thing the program does that cannot be compiled without changing its meaning. */
public final class Refusal extends RuntimeException {
	final Rule rule; String where = "?";

	Refusal(Rule rule, Object... args) { super(rule.what.formatted(args), null, false, false); this.rule = rule; }
	/** The same once more, for another line. */
	Refusal(Refusal r) { super(r.getMessage(), null, false, false); rule = r.rule; }

	public String code() { return rule.code; }
	public String where() { return where; }
	@Override public String toString() { return where + ": [" + rule.code + "] " + getMessage() + "\n    Why: " + rule.why + "\n    Instead: " + rule.instead; }
}
