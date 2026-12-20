import j2n.*;

/** A program that shares its output with C's own library. What that holds back must not be lost, and when C sends the output elsewhere, Java's goes there too. */
public class Talks {
	@Import(name = "puts", module = "ucrtbase") static native int puts(Address text);
	@Import(name = "malloc", module = "ucrtbase") static native Address room(long n);
	@Import(name = "_open", module = "ucrtbase") static native int open(Address file, int how, int mode);
	@Import(name = "_dup2", module = "ucrtbase") static native int instead(int file, int of);
	@Import(name = "_setmode", module = "ucrtbase") static native int mode(int file, int how);
	@Import(name = "_close", module = "ucrtbase") static native int close(int file);
	static Address text(String s) { var p = room(s.length() + 1); for (int i = 0; i < s.length(); i++) p.add(i).putByte((byte) s.charAt(i)); p.add(s.length()).putByte((byte) 0); return p; }

	public static void main(String[] args) {
		puts(text("from C")); if (args.length == 0) return; if (args[0].equals("exit")) System.exit(3); if (args[0].equals("wrong")) { System.out.println(mode(9, 0x8000) + " " + close(9) + " and it goes on"); return; }
		System.out.println("from Java, before"); instead(open(text(args[0]), 0x8301, 0x180), 1); System.out.println("from Java, after");
	}
}
