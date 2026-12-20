import j2n.*;

/** A program that shares its output with C's own library, which holds lines back until the program ends. */
public class Talks {
	@Import(name = "puts") static native int puts(Address text);
	@Import(name = "atexit") static native int last(Ending f);
	@Import(name = "getenv") static native Address variable(Address name);
	@Import(name = "setenv") static native int set(Address name, Address value, int over);
	@Import(name = "malloc") static native Address room(long n);
	static abstract class Ending extends Function { abstract void run(); }
	static Address text(String s) { var p = room(s.length() + 1); for (int i = 0; i < s.length(); i++) p.add(i).putByte((byte) s.charAt(i)); p.add(s.length()).putByte((byte) 0); return p; }
	static void ending() { puts(text("C calls Java at the end")); }

	public static void main(String[] args) {
		last(Function.get(Ending.class, Talks.class, "ending")); puts(text("from C, " + args.length)); System.out.println("from Java, " + args[0]);
		set(text("J2N_TEST"), text("new"), 1); puts(variable(text("J2N_TEST"))); System.out.println(System.getenv("J2N_TEST")); if (args.length > 1) System.exit(args.length);
	}
}
