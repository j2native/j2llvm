package tjdk.java.lang;

import java.util.*;
import java.util.function.*;

/** Unicode's properties as runs. The tables are worked out by the JDK while a program is compiled, and only those that are used become part of it. */
final class TTables {
	private static final int END = 0x110000;
	static final int[] SPACE = runs(Character::isWhitespace), DIGIT = runs(Character::isDigit), LETTER = runs(Character::isLetter), UPPER = runs(Character::isUpperCase), LOWER = runs(Character::isLowerCase);
	static final int[] TO_UPPER = moves(Character::toUpperCase), TO_LOWER = moves(Character::toLowerCase);

	/** First, and one after the last, of each run above 127. */
	private static int[] runs(IntPredicate p) {
		var r = new ArrayList<Integer>(); for (int c = 128, in = 0; c <= END; c++) { var now = c < END && p.test(c) ? 1 : 0; if (now != in) { r.add(c); in = now; } }
		return r.stream().mapToInt(Integer::intValue).toArray();
	}
	/** Runs of characters that move by the same distance: the first, the last with the step (1 or 2) in its top bits, and the distance. */
	private static int[] moves(IntUnaryOperator to) {
		var r = new ArrayList<Integer>(); var c = 128;
		while (c < END) {
			var by = to.applyAsInt(c) - c; if (by == 0) { c++; continue; }
			var step = moves(to, c + 1, 0) && moves(to, c + 2, by) ? 2 : 1; var last = c; while (moves(to, last + step, by) && (step == 1 || moves(to, last + 1, 0))) last += step;
			r.addAll(List.of(c, last | step << 24, by)); c = last + 1;
		}
		return r.stream().mapToInt(Integer::intValue).toArray();
	}
	private static boolean moves(IntUnaryOperator to, int c, int by) { return c < END && to.applyAsInt(c) - c == by; }

	static boolean in(int[] runs, int c) { int a = 0, b = runs.length; while (a < b) { var m = a + b >>> 1; if (runs[m] <= c) a = m + 1; else b = m; } return (a & 1) == 1; }
	static int moved(int[] moves, int c) {
		int a = 0, b = moves.length / 3; while (a < b) { var m = a + b >>> 1; if (moves[m * 3] <= c) a = m + 1; else b = m; }
		if (a == 0) return c; var k = (a - 1) * 3; var last = moves[k + 1] & 0xFFFFFF; var step = moves[k + 1] >>> 24; return c <= last && (c - moves[k]) % step == 0 ? c + moves[k + 2] : c;
	}
	/** Digits come in runs of ten that start at 0; a run of several tens is a whole number of them. */
	static int value(int c) { var r = DIGIT; for (int i = 0; i < r.length; i += 2) if (c < r[i + 1]) return (c - r[i]) % 10; return -1; }
}
