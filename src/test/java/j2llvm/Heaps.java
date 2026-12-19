package j2llvm;

import module java.base;

/** Writes random programs that need a heap: objects that change under several names, null, arrays, lists, maps, strings, static fields, and exceptions of every kind. */
final class Heaps extends Numbers {
	private static final List<String> KINDS = List.of("Node", "Node", "Object", "Object", "String", "String", "int[]", "Object[]", "Node[]", "ArrayList<Object>", "HashMap<String, Object>");
	private static final List<String> THROWN = List.of("RuntimeException", "IndexOutOfBoundsException", "NullPointerException", "ArithmeticException | ClassCastException", "IllegalStateException", "Own", "ArrayIndexOutOfBoundsException | NegativeArraySizeException");
	private int tries;

	Heaps(long seed) { super(seed); }

	@Override String declarations() {
		return """
				static class Node { int v; long w = 5; Node next; Object any; String s = "n"; int[] a; char c = 'q'; boolean on; final int id = ++made;
					Node(int v, Node next) { this.v = v; this.next = next; } int bump(int d) { v += d; return v; } Node self() { return this; } @Override public String toString() { return "N" + v + s; } }
				static class Sub extends Node { double d; Sub(int v) { super(v, null); d = v / 3.0; } @Override int bump(int d) { w ^= d; return super.bump(d * 2) + 1; } @Override Sub self() { on = !on; return this; } }
				static class Own extends RuntimeException { final long code; Own(String s, long code) { super(s); this.code = code; } }
				static int made, S0; static Node S1; static String S2 = "static"; static Object S3; static final ArrayList<Object> S4 = new ArrayList<>(); static int[] S5 = { 1, 2, 3 }; static long S6 = 9;
				static long h(Object o) { return h(o, 3); }
				static long h(Object o, int deep) {
					if (o == null) return 7; if (deep == 0) return 1;
					return switch (o) {
						case Integer i -> i * 3L; case Long l -> l ^ 77; case String s -> s.hashCode(); case Character c -> c + 1000; case Double d -> Double.doubleToLongBits(d); case Boolean b -> b ? 11 : 13;
						case Sub s -> h(s.v) * 5 + s.w + h(s.next, deep - 1) * 31 + h(s.any, deep - 1) * 17 + h(s.d) + h(s.s) + h(s.a, deep - 1) + s.c + (s.on ? 1 : 2);
						case Node n -> h(n.v) * 7 + n.w + h(n.next, deep - 1) * 31 + h(n.any, deep - 1) * 17 + h(n.s) + h(n.a, deep - 1) + n.c + (n.on ? 1 : 2);
						case int[] a -> { long r = a.length; for (var v : a) r = r * 31 + v; yield r; } case Object[] a -> { long r = a.length * 3; for (var v : a) r = r * 31 + h(v, deep - 1); yield r; }
						case ArrayList<?> l -> { long r = l.size() * 5; for (var v : l) r = r * 31 + h(v, deep - 1); yield r; } case HashMap<?, ?> m -> { long r = m.size(); for (var e : m.entrySet()) r = r * 31 + h(e.getKey()) + h(e.getValue(), deep - 1); yield r; }
						case Own e -> h(e.getMessage()) + e.code; case NullPointerException e -> 101; case ClassCastException e -> 102; case ArrayStoreException e -> 103; case RuntimeException e -> h(e.toString()); default -> -1;
					};
				}
				static String show(Object o) { return o == null ? "null" : o instanceof String s ? s : o instanceof Node n ? n.toString() : o instanceof Integer || o instanceof Long || o instanceof Character ? o + "!" : "?"; }
				static Node chain(int n) { Node r = null; for (int i = 0; i < (n & 7); i++) r = i % 3 == 1 ? new Sub(i) : new Node(i * n, r); return r; }
				static int fail(int n, String s) { if ((n & 3) == 0) throw new Own(s, n); if ((n & 7) == 1) throw new IllegalStateException("state " + n); return n; }
			""".indent(0).replace("\n\t\t", "\n\t");
	}
	@Override String start() { return "\t\ttry {\n"; }
	@Override String finish() { return "\t\t} catch (RuntimeException e) { return seen * 31 + h(e); }\n"; }

	private boolean object(String t) { return KINDS.contains(t); }
	private List<Var> of(String t) { return vars.stream().filter(v -> v.type().equals(t)).toList(); }
	private String index() { return r.nextInt(4) == 0 ? "(" + cast("int", 1) + " & 7)" : String.valueOf(r.nextInt(4)); }

	@Override boolean more(int depth, String tab) {
		if (r.nextInt(5) == 0) return false; var mine = vars.stream().filter(v -> v.writable() && object(v.type())).toList();
		switch (r.nextInt(12)) {
			case 0, 1, 2 -> { var t = pick(KINDS); var v = "o" + names++; out.append(tab).append(t).append(" ").append(v).append(" = ").append(expr(t, 3)).append(";\n"); vars.add(new Var(t, v, true)); seen(tab, v); }
			case 3 -> { if (mine.isEmpty()) return false; var v = pick(mine); out.append(tab).append(v.name()).append(" = ").append(expr(v.type(), 3)).append(";\n"); seen(tab, v.name()); }
			case 4, 5 -> { out.append(tab).append(change()).append(";\n"); if (!mine.isEmpty()) seen(tab, pick(mine).name()); }
			case 6, 7 -> {
				if (depth <= 0 || tries++ > 4) return false; var size = vars.size(); out.append(tab).append("try {\n"); block(depth - 1, 1 + r.nextInt(3), tab + "\t"); if (r.nextBoolean()) out.append(tab).append("\tS0 += fail(").append(cast("int", 2)).append(", ").append(expr("String", 2)).append(");\n"); while (vars.size() > size) vars.removeLast();
				var n = r.nextInt(3); var used = new HashSet<String>(); for (int i = 0; i < n; i++) { var t = pick(THROWN); if (!used.add(t) || used.contains("RuntimeException") && !t.equals("RuntimeException") || t.startsWith("ArrayIndex") && used.contains("IndexOutOfBoundsException")) continue; var e = "e" + names++; out.append(tab).append("} catch (").append(t).append(" ").append(e).append(") {\n"); seen(tab + "\t", e); block(depth - 1, 1, tab + "\t"); }
				if (used.isEmpty() || r.nextInt(3) == 0) { out.append(tab).append("} finally {\n"); block(depth - 1, 1 + r.nextInt(2), tab + "\t"); } out.append(tab).append("}\n");
			}
			case 8 -> { if (depth <= 0) return false; var v = "t" + names++; var t = pick(List.of("Node", "Sub", "String", "Integer", "int[]", "Object[]", "ArrayList<?>")); out.append(tab).append("if (").append(expr("Object", 2)).append(" instanceof ").append(t).append(" ").append(v).append(") {\n"); seen(tab + "\t", v); block(depth - 1, 1, tab + "\t"); out.append(tab).append("}\n"); }
			case 9 -> { if (depth <= 0 || loops++ > 1) return false; var v = "x" + names++; var list = r.nextBoolean(); out.append(tab).append("for (var ").append(v).append(" : ").append(list ? "new ArrayList<>(" + expr("ArrayList<Object>", 1) + ")" : expr("int[]", 2)).append(") {\n"); vars.add(new Var(list ? "Object" : "int", v, false)); seen(tab + "\t", v); block(depth - 1, 2, tab + "\t"); vars.removeIf(x -> x.name().equals(v)); out.append(tab).append("}\n"); }
			case 10 -> { var v = pick(List.of("S0", "S1", "S2", "S3", "S5", "S6")); var t = switch (v) { case "S0" -> "int"; case "S1" -> "Node"; case "S2" -> "String"; case "S3" -> "Object"; case "S5" -> "int[]"; default -> "long"; }; out.append(tab).append(v).append(" = ").append(object(t) ? v.equals("S2") ? "brief(" + expr(t, 2) + ")" : expr(t, 2) : cast(t, 2)).append(";\n"); seen(tab, v); }
			default -> { out.append(tab).append("if (S4.size() > 8) S4.clear(); S4.add(").append(expr("Object", 2)).append(");\n"); seen(tab, "S4"); }
		}
		return true;
	}
	/** A change to an object that others may hold as well. */
	private String change() {
		var n = expr("Node", 1);
		return switch (r.nextInt(14)) {
			case 0 -> n + ".v " + pick(List.of("= ", "+= ", "^= ")) + cast("int", 2); case 1 -> n + ".next = " + expr("Node", 2); case 2 -> n + ".any = " + expr("Object", 2); case 3 -> n + ".s = brief(" + expr("String", 2) + ")"; case 4 -> n + ".a = " + expr("int[]", 2); case 5 -> n + ".w++";
			case 6 -> expr("int[]", 1) + "[" + index() + "] " + pick(List.of("= ", "+= ", "*= ")) + cast("int", 2); case 7 -> expr("Object[]", 1) + "[" + index() + "] = " + expr("Object", 2); case 8 -> expr("Node[]", 1) + "[" + index() + "] = " + expr("Node", 2);
			case 9 -> "grow(" + expr("ArrayList<Object>", 1) + ").add(" + expr("Object", 2) + ")"; case 10 -> expr("ArrayList<Object>", 1) + ".set(" + index() + ", " + expr("Object", 2) + ")"; case 11 -> expr("ArrayList<Object>", 1) + ".remove((int) " + index() + ")";
			case 12 -> expr("HashMap<String, Object>", 1) + ".put(" + expr("String", 2) + ", " + expr("Object", 2) + ")"; default -> n + ".c = " + cast("char", 2);
		};
	}

	@Override String object(String t, int depth) {
		if (!object(t)) return depth > 0 && r.nextInt(4) == 0 ? number(t, depth) : null;
		var same = of(t); if (!same.isEmpty() && (depth <= 0 || r.nextInt(3) == 0)) return pick(same).name(); var d = depth - 1;
		if (depth <= 0) return switch (t) { case "Node" -> "chain(3)"; case "String" -> "S2"; case "int[]" -> "S5"; case "Object" -> "S3"; case "ArrayList<Object>" -> "S4"; case "Object[]" -> "(new Object[2])"; case "Node[]" -> "(new Node[2])"; default -> "new HashMap<String, Object>()"; };
		if (r.nextInt(14) == 0) return "((" + t + ") null)"; if (r.nextInt(8) == 0) return "(" + expr("boolean", d) + " ? " + expr(t, d) + " : " + expr(t, d) + ")";
		return switch (t) {
			case "Node" -> switch (r.nextInt(9)) { case 0 -> "new Node(" + cast("int", d) + ", " + expr(t, d) + ")"; case 1 -> "((Node) new Sub(" + cast("int", d) + "))"; case 2 -> expr(t, d) + ".next"; case 3 -> "((Node) " + expr("Object", d) + ")"; case 4 -> expr("Node[]", d) + "[" + index() + "]"; case 5 -> expr(t, d) + ".self()"; case 6 -> "S1"; case 7 -> "((Node) (Object) ((Sub) " + expr(t, d) + "))"; default -> "chain(" + cast("int", d) + ")"; };
			case "String" -> switch (r.nextInt(10)) { case 0 -> "(" + expr(t, d) + " + " + expr(t, d) + ")"; case 1 -> "(\"<\" + " + cast(pick(List.of("int", "long", "char", "boolean", "double", "byte")), d) + " + show(" + expr("Object", d) + "))"; case 2 -> expr(t, d) + ".substring(" + index() + ")"; case 3 -> expr("Node", d) + ".s"; case 4 -> "show(" + expr("Object", d) + ")"; case 5 -> expr(t, d) + pick(List.of(".toUpperCase()", ".strip()", ".replace('1', 'x')", ".replace(\"n\", \"mm\")", ".concat(\"c\")")); case 6 -> "\"" + pick(List.of("", "a", "lit", "1 2", "\u00e9\u4e2d")) + "\""; case 7 -> "String.valueOf(" + cast("int", d) + ")"; case 8 -> "new StringBuilder(" + expr(t, d) + ").append(" + cast("int", d) + ").reverse().toString()"; default -> "((String) " + expr("Object", d) + ")"; };
			case "int[]" -> switch (r.nextInt(6)) { case 0 -> "(new int[" + cast("int", d) + " & 7])"; case 1 -> "(new int[] { " + cast("int", d) + ", " + cast("int", d) + " })"; case 2 -> expr("Node", d) + ".a"; case 3 -> expr(t, d) + ".clone()"; case 4 -> "Arrays.copyOf(" + expr(t, d) + ", " + index() + ")"; default -> "((int[]) " + expr("Object", d) + ")"; };
			case "Object[]" -> switch (r.nextInt(5)) { case 0 -> "(new Object[" + index() + "])"; case 1 -> "(new Object[] { " + expr("Object", d) + ", " + expr("Object", d) + " })"; case 2 -> "((Object[]) " + expr("Node[]", d) + ")"; case 3 -> "((Object[]) " + expr("Object", d) + ")"; default -> expr("ArrayList<Object>", d) + ".toArray()"; };
			case "Node[]" -> switch (r.nextInt(3)) { case 0 -> "(new Node[" + index() + "])"; case 1 -> "((Node[]) " + expr("Object[]", d) + ")"; default -> "(new Node[] { " + expr("Node", d) + ", " + expr("Node", d) + ", null })"; };
			case "ArrayList<Object>" -> switch (r.nextInt(3)) { case 0 -> "new ArrayList<Object>(" + expr(t, d) + ")"; case 1 -> "new ArrayList<Object>(Arrays.asList(" + expr("Object", d) + ", " + expr("Object", d) + "))"; default -> "S4"; };
			case "HashMap<String, Object>" -> r.nextBoolean() ? "new HashMap<String, Object>(" + expr(t, d) + ")" : "map(" + expr("String", d) + ", " + expr("Object", d) + ")";
			default -> switch (r.nextInt(8)) { case 0 -> "((Object) " + cast(pick(List.of("int", "long", "char", "boolean", "double")), d) + ")"; case 1 -> expr("Node", d) + ".any"; case 2 -> expr("Object[]", d) + "[" + index() + "]"; case 3 -> expr("ArrayList<Object>", d) + ".get(" + index() + ")"; case 4 -> expr("HashMap<String, Object>", d) + ".get(" + expr("String", d) + ")"; default -> "((Object) " + expr(pick(KINDS), d) + ")"; };
		};
	}
	private String number(String t, int depth) {
		var d = depth - 1;
		return switch (t) {
			case "boolean" -> switch (r.nextInt(6)) { case 0 -> "(" + expr("Node", d) + pick(List.of(" == ", " != ")) + expr("Node", d) + ")"; case 1 -> "(" + expr(pick(KINDS), d) + " == null)"; case 2 -> "(" + expr("Object", d) + " instanceof " + pick(List.of("Node", "Sub", "String", "Integer", "int[]", "Object[]", "Node[]", "Comparable<?>", "List<?>", "CharSequence")) + ")"; case 3 -> expr("String", d) + ".equals(" + expr("Object", d) + ")"; case 4 -> expr("Node", d) + ".on"; default -> expr("ArrayList<Object>", d) + ".contains(" + expr("Object", d) + ")"; };
			case "int" -> switch (r.nextInt(12)) { case 0 -> expr("Node", d) + ".v"; case 1 -> expr("Node", d) + ".bump(" + cast("int", d) + ")"; case 2 -> expr("int[]", d) + "[" + index() + "]"; case 3 -> expr(pick(List.of("int[]", "Object[]", "Node[]")), d) + ".length"; case 4 -> expr("String", d) + ".length()"; case 5 -> expr("String", d) + ".indexOf(" + expr("String", d) + ")"; case 6 -> expr("ArrayList<Object>", d) + ".size()"; case 7 -> expr("Node", d) + ".v++"; case 8 -> expr("int[]", d) + "[" + index() + "]--"; case 9 -> "S0++"; case 10 -> "((int) (Integer) " + expr("Object", d) + ")"; default -> "Integer.parseInt(" + expr("String", d) + ")"; };
			case "char" -> expr("String", d) + ".charAt(" + index() + ")"; case "long" -> r.nextBoolean() ? "h(" + expr(pick(KINDS), d) + ")" : expr("Node", d) + ".w"; default -> null;
		};
	}

	@Override String program(String name, int methods) {
		var s = super.program(name, methods); var last = s.lastIndexOf('}');
		return s.substring(0, last).replaceFirst("import j2n.\\*;", "import j2n.*;\nimport java.util.*;") + "\tstatic String brief(String s) { return s != null && s.length() > 40 ? s.substring(0, 40) : s; }\n\tstatic ArrayList<Object> grow(ArrayList<Object> l) { if (l.size() > 12) l.clear(); return l; }\n\tstatic HashMap<String, Object> map(String k, Object v) { var m = new HashMap<String, Object>(); m.put(k, v); m.put(\"k\", 1); m.put(\"z\" + k, k); return m; }\n}\n".replace("short_", "brief");
	}
}
