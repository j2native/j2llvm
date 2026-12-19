package j2llvm.rt;

import j2n.Address;

/** What main(String[]) is given: the command line, taken apart as C programs on Windows do it. */
final class Args {
	private static Address line;

	static String[] all() {
		line = Win.GetCommandLineW(); skip(true); var all = new String[4]; var n = 0;
		while (true) { while (here() == ' ' || here() == '\t') line = line.add(2); if (here() == 0) break; if (n == all.length) all = more(all, n * 2); all[n++] = skip(false); }
		return more(all, n);
	}
	private static char here() { return line.getChar(); }
	private static String[] more(String[] a, int n) { var r = new String[n]; for (int i = 0; i < n && i < a.length; i++) r[i] = a[i]; return r; }
	/** One argument. In the name of the program a backslash is never anything but itself. */
	private static String skip(boolean program) {
		var s = new StringBuilder(); var quoted = false;
		for (; here() != 0 && (quoted || here() != ' ' && here() != '\t'); line = line.add(2)) {
			var back = 0; while (!program && here() == '\\') { back++; line = line.add(2); }
			if (here() != '"') { while (back-- > 0) s.append('\\'); if (here() == 0 || !quoted && (here() == ' ' || here() == '\t')) break; s.append(here()); continue; }
			for (int i = 0; i < back / 2; i++) s.append('\\'); if (back % 2 == 1) { s.append('"'); continue; }
			if (quoted && !program && line.add(2).getChar() == '"') { s.append('"'); line = line.add(2); } else quoted = !quoted;
		}
		return s.toString();
	}
}
