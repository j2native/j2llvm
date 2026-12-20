import java.util.*;

/** What a program is told when it starts: its arguments and the environment, every character as a number, so that nothing depends on how it is printed. */
public class Started {
	static void show(String s) { var b = new StringBuilder(); if (s == null) b.append("null"); else for (var c : s.toCharArray()) b.append(Integer.toHexString(c)).append(' '); System.out.println(b); }
	public static void main(String[] args) {
		System.out.println(args.length); for (var a : args) show(a);
		for (var n : List.of("J2N_PLAIN", "J2N_EMPTY", "J2N_\u00c4\u4e2d\ud83d\ude00", "J2N_PLAI", "J2N_PLAIN2", "J2N_PLAIN2=x", "", "J2N_NONE")) show(System.getenv(n));
		if (args.length == 0) return; if (args[0].equals("exit")) System.exit(Integer.parseInt(args[1])); if (args[0].equals("fail")) throw new IllegalStateException("on purpose");
	}
}
