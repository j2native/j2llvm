package tjdk.java.lang;

import java.util.*;

/** The characters that become several when their case changes. Worked out by the JDK while a program is compiled. */
final class TCases {
	private static final char[] FROM = from();
	private static final String[] TO = to();

	private static char[] from() { var r = new StringBuilder(); for (int c = 128; c < 0x10000; c++) if (!Character.isSurrogate((char) c) && String.valueOf((char) c).toUpperCase(Locale.ROOT).length() > 1) r.append((char) c); return r.toString().toCharArray(); }
	private static String[] to() { var r = new String[from().length]; for (int i = 0; i < r.length; i++) r[i] = String.valueOf(from()[i]).toUpperCase(Locale.ROOT).intern(); return r; }

	static String special(int c, boolean upper) {
		if (!upper) return c == 0x130 ? "i\u0307" : null; if (c > 0xFFFF) return null;
		for (int a = 0, b = FROM.length; a < b; ) { var m = a + b >>> 1; if (FROM[m] == c) return TO[m]; if (FROM[m] < c) a = m + 1; else b = m; } return null;
	}
}
