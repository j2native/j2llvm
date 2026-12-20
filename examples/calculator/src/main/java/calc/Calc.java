package calc;

import java.util.*;

/** calc "2 * (3 + x)" x=4 : a native tool with strings, records, a map and exceptions. The same class runs on the JVM. */
public class Calc {
	sealed interface Expr permits Num, Name, Minus, Two { }
	record Num(long value) implements Expr { }
	record Name(String name) implements Expr { }
	record Minus(Expr of) implements Expr { }
	record Two(char how, Expr a, Expr b) implements Expr { }

	static long value(Expr e, Map<String, Long> names) {
		return switch (e) {
			case Num(var v) -> v;
			case Name(var n) -> { var v = names.get(n); if (v == null) throw new IllegalArgumentException("what is " + n + "? Say it like this: " + n + "=3"); yield v; }
			case Minus(var of) -> Math.negateExact(value(of, names));
			case Two(var how, var a, var b) -> {
				var x = value(a, names); var y = value(b, names);
				yield switch (how) { case '+' -> Math.addExact(x, y); case '-' -> Math.subtractExact(x, y); case '*' -> Math.multiplyExact(x, y); case '/' -> x / y; default -> x % y; };
			}
		};
	}

	public static void main(String[] args) {
		var text = new StringBuilder(); var names = new HashMap<String, Long>(); var tree = false;
		try {
			for (var a : args) { var at = a.indexOf('='); if (a.equals("--tree")) tree = true; else if (at > 0) names.put(a.substring(0, at).strip(), Long.parseLong(a.substring(at + 1).strip())); else text.append(a).append(' '); }
			if (text.isEmpty()) { System.out.println("calc \"2 * (3 + x)\" x=4   works it out; --tree shows how it was read"); return; }
			var e = new Reader(text.toString()).all(); if (tree) System.out.println(e); System.out.println(value(e, names));
		}
		catch (Reader.Wrong e) { System.err.println(text.toString().stripTrailing()); System.err.println(" ".repeat(e.at) + "^ " + e.getMessage()); System.exit(1); }
		catch (ArithmeticException | IllegalArgumentException e) { System.err.println("calc: " + e.getMessage()); System.exit(1); }
	}
}
