package j2llvm;

import module java.base;

/** Writes random programs over objects: records in records, sealed types, enums with bodies, lambdas, pattern switches, and one object that changes. */
final class Things extends Numbers {
	record Part(String type, String name) { }
	final Map<String, List<Part>> records = new LinkedHashMap<>(); final Map<String, List<String>> enums = new LinkedHashMap<>(), sealed = new LinkedHashMap<>(); int lambdas;

	Things(long seed) { super(seed); }

	@Override String declarations() {
		var s = new StringBuilder(); s.append("\tinterface Mix { long mix(int a, long b); }\n\tinterface Maker { Low make(int a); }\n\tinterface Turn { Low turn(Low a); }\n");
		for (int i = 0; i < 2; i++) enumeration("E" + i, i == 1, s);
		for (int i = 0; i < 3; i++) record("P" + i, List.of("int", "long", "float", "double", "byte", "char", "boolean", "E0", "E1"), "Low", s);
		sealed.put("Low", List.of("P0", "P1", "P2", "E1")); face("Low", s);
		for (int i = 0; i < 3; i++) record("Q" + i, List.of("int", "long", "double", "E0", "P0", "P1", "Low", "Low", "Mix"), "High", s);
		sealed.put("High", List.of("Q0", "Q1", "Q2")); face("High", s);
		s.append("\tstatic final class Count { int n; long sum; Low last = P0.ZERO; final int step; Count(int step) { this.step = step; } void add(long v) { n += step; sum = sum * 31 + v; } Count_ look() { return new Count_(n, sum); } void keep(Low l) { last = l; } }\n\trecord Count_(int n, long sum) { }\n");
		hashes(s); return s.toString();
	}
	private void enumeration(String e, boolean low, StringBuilder s) {
		var names = IntStream.range(0, 2 + r.nextInt(4)).mapToObj(i -> e + "_" + (char) ('A' + i)).toList(); enums.put(e, names); var bodies = r.nextBoolean();
		s.append("\tenum ").append(e).append(low ? " implements Low" : "").append(" {\n\t\t").append(names.stream().map(n -> n + "(" + literal(INTS[r.nextInt(INTS.length)]) + ", " + literal(LONGS[r.nextInt(LONGS.length)]) + ", (a, b) -> a " + pick(List.of("+", "*", "^")) + " b + " + r.nextInt(100) + ")" + (bodies && r.nextBoolean() ? " { public int m(int x) { return x * " + r.nextInt(50) + " - w; } }" : "")).collect(Collectors.joining(", ")))
			.append(";\n\t\tfinal int w; final long big; final Mix op; ").append(e).append("(int w, long big, Mix op) { this.w = w; this.big = big; this.op = op; }\n\t\tpublic int m(int x) { return x ^ w; }\n\t}\n");
	}
	private void record(String n, List<String> types, String face, StringBuilder s) {
		var parts = IntStream.range(0, n.equals("P2") ? r.nextInt(2) : 1 + r.nextInt(4)).mapToObj(i -> new Part(pick(types), "c" + i)).toList(); records.put(n, parts);
		s.append("\trecord ").append(n).append("(").append(parts.stream().map(p -> p.type() + " " + p.name()).collect(Collectors.joining(", "))).append(") implements ").append(face).append(" {\n");
		if (n.equals("P0")) { vars = new ArrayList<>(); s.append("\t\tstatic final P0 ZERO = new P0(").append(parts.stream().map(p -> enums.containsKey(p.type()) ? p.type() + "." + enums.get(p.type()).getFirst() : "(" + p.type() + ") " + (p.type().equals("boolean") ? "true" : r.nextInt(100))).collect(Collectors.joining(", "))).append(");\n"); }
		s.append("\t\tpublic int m(int x) { return x * ").append(r.nextInt(9)).append(parts.stream().filter(p -> Set.of("int", "byte", "char").contains(p.type())).map(p -> " + " + p.name()).collect(Collectors.joining())).append("; }\n");
		if (r.nextBoolean()) s.append("\t\tpublic int d(int x) { return m(x) + ").append(r.nextInt(9)).append("; }\n"); s.append("\t}\n");
	}
	private void face(String n, StringBuilder s) { s.append("\tsealed interface ").append(n).append(" permits ").append(String.join(", ", sealed.get(n))).append(" { int m(int x); default int d(int x) { return m(x + 1) * 3; } default ").append(n).append(" self() { return this; } }\n"); }

	/** A number out of every part of an object, through record patterns, so that nothing can differ unseen. */
	private void hashes(StringBuilder s) {
		s.append("\tstatic long h(int v) { return v * 31L; }\n\tstatic long h(long v) { return v ^ v >>> 17; }\n\tstatic long h(boolean v) { return v ? 5 : 3; }\n\tstatic long h(float v) { return Float.floatToIntBits(v); }\n\tstatic long h(double v) { return Double.doubleToLongBits(v); }\n\tstatic long h(Mix m) { return m.mix(3, 1L << 40); }\n\tstatic long h(Count_ c) { return c.n() * 7L + c.sum(); }\n");
		enums.keySet().forEach(e -> s.append("\tstatic long h(").append(e).append(" v) { return switch (v) { ").append(enums.get(e).stream().skip(1).map(n -> "case " + n + " -> v.w + " + r.nextInt(99) + "; ").collect(Collectors.joining())).append("default -> v.big + v.ordinal() + v.op.mix(v.w, 2); }; }\n"));
		records.forEach((n, p) -> s.append("\tstatic long h(").append(n).append(" v) { return ").append(p.stream().map(x -> "h(v." + x.name() + "())").reduce(String.valueOf(r.nextInt(99)), (a, b) -> "(" + a + ") * 31 + " + b)).append("; }\n"));
		sealed.forEach((n, all) -> {
			s.append("\tstatic long h(").append(n).append(" v) {\n\t\treturn switch (v) {\n"); var k = 0;
			for (var c : all) {
				if (enums.containsKey(c)) { s.append("\t\t\tcase ").append(c).append(".").append(enums.get(c).getFirst()).append(" -> 77;\n\t\t\tcase ").append(c).append(" e -> h(e) + 1;\n"); continue; }
				if (r.nextBoolean()) s.append("\t\t\tcase ").append(c).append(" x when x.m(").append(r.nextInt(9)).append(") > ").append(literal(INTS[r.nextInt(INTS.length)])).append(" -> h(x) * ").append(3 + k++).append(";\n");
				s.append("\t\t\tcase ").append(pattern(c, "a" + k)).append(" -> ").append(bound.stream().map(b -> "h(" + b + ")").reduce("1", (a, b) -> "(" + a + ") * 17 + " + b)).append(";\n"); k++;
				if (!whole) s.append("\t\t\tcase ").append(c).append(" x -> h(x) - ").append(k).append(";\n");
			}
			s.append("\t\t};\n\t}\n");
		});
	}
	private final List<String> bound = new ArrayList<>(); private boolean whole;
	private String pattern(String c, String v) { bound.clear(); whole = true; return pattern(c, v, 2); }
	private String pattern(String c, String v, int depth) {
		var i = new int[1];
		return c + "(" + records.get(c).stream().map(p -> {
			var n = v + "_" + i[0]++;
			if (records.containsKey(p.type()) && depth > 0 && r.nextBoolean()) return pattern(p.type(), n, depth - 1);
			if (p.type().equals("Low") && r.nextBoolean()) { whole = false; var k = "P" + r.nextInt(2); return pattern(k, n, depth - 1); }
			bound.add(n); return (r.nextBoolean() ? "var" : p.type()) + " " + n;
		}).collect(Collectors.joining(", ")) + ")";
	}

	private String kind() { var all = new ArrayList<>(records.keySet()); all.addAll(enums.keySet()); all.addAll(List.of("Low", "Low", "High", "High", "Mix")); return pick(all); }

	@Override boolean more(int depth, String tab) {
		if (r.nextInt(3) == 0) return false;
		var mine = vars.stream().filter(v -> v.writable() && !v.type().equals("Count") && (v.type().equals("Mix") || records.containsKey(v.type()) || enums.containsKey(v.type()) || sealed.containsKey(v.type()))).toList();
		switch (r.nextInt(8)) {
			case 0, 1 -> { var t = kind(); var v = "o" + names++; out.append(tab).append(t).append(" ").append(v).append(" = ").append(expr(t, 3)).append(";\n"); vars.add(new Var(t, v, r.nextBoolean())); }
			case 2, 3 -> { if (mine.isEmpty()) return false; var v = pick(mine); out.append(tab).append(v.name()).append(" = ").append(expr(v.type(), 3)).append(";\n"); }
			case 4 -> { if (mine.isEmpty()) return false; var v = pick(mine); var x = "n" + names++; out.append(tab).append("long ").append(x).append(" = two(").append(v.name()).append(", ").append(v.name()).append(" = ").append(expr(v.type(), 2)).append(", ").append(v.name()).append(");\n"); pairs.add(v.type()); vars.add(new Var("long", x, true)); }
			case 5 -> { if (r.nextBoolean()) { var v = "f" + names++; var t = type(); out.append(tab).append("final ").append(t).append(" ").append(v).append(" = ").append(cast(t, 3)).append(";\n"); vars.add(new Var(t, v, false)); return true; } var v = "c" + names++; out.append(tab).append("Count ").append(v).append(" = new Count(").append(cast("int", 2)).append(");\n"); vars.add(new Var("Count", v, false)); }
			case 6 -> { var c = vars.stream().filter(v -> v.type().equals("Count")).toList(); if (c.isEmpty()) return false; out.append(tab).append(pick(c).name()).append(r.nextBoolean() ? ".add(" + cast("long", 2) : ".keep(" + expr("Low", 2)).append(");\n"); }
			default -> { if (depth <= 0) return false; var t = pick(List.of("Low", "High")); var v = "t" + names++; out.append(tab).append("if (((").append(t).append(") ").append(expr(t, 2)).append(") instanceof ").append(sealed.get(t).getFirst()).append(" ").append(v).append(") {\n"); vars.add(new Var(sealed.get(t).getFirst(), v, false)); block(depth - 1, 2, tab + "\t"); vars.removeIf(x -> x.name().equals(v)); out.append(tab).append("}\n"); }
		}
		return true;
	}
	final Set<String> pairs = new TreeSet<>();

	@Override String object(String t, int depth) {
		if (t.equals("long") || t.equals("int") || t.equals("boolean")) return depth > 0 && r.nextInt(3) == 0 ? number(t, depth) : null;
		if (List.of(TYPES).contains(t)) { var has = holders(t); return depth > 0 && !has.isEmpty() && r.nextInt(5) == 0 ? part(pick(has), t, depth) : null; }
		var same = vars.stream().filter(v -> v.type().equals(t)).toList(); if (!same.isEmpty() && (depth <= 0 || r.nextInt(3) == 0)) return pick(same).name();
		if (depth > 0) switch (r.nextInt(7)) {
			case 0 -> { return "(" + expr("boolean", depth - 1) + " ? " + expr(t, depth - 1) + " : " + expr(t, depth - 1) + ")"; }
			case 1 -> { var y = "y" + names++; return "(switch (" + cast("int", depth - 1) + " & 3) { case 0 -> " + expr(t, depth - 1) + "; case 1 -> { " + t + " " + y + " = " + expr(t, depth - 1) + "; yield " + y + "; } default -> " + expr(t, depth - 1) + "; })"; }
			case 2 -> { var has = holders(t); if (!has.isEmpty()) return part(pick(has), t, depth); }
			case 3 -> { if (sealed.containsKey(t)) return "(" + expr(t, depth - 1) + ").self()"; }
			case 4 -> { if (t.equals("Low")) return r.nextBoolean() ? "make(" + maker(depth) + ", " + cast("int", depth - 1) + ")" : "((Turn) " + pick(List.of("Low::self", "q -> q", "q -> q instanceof P0 z ? z : P0.ZERO")) + ").turn(" + expr("Low", depth - 1) + ")"; }
			case 5 -> { var c = vars.stream().filter(v -> v.type().equals("Count")).toList(); if (t.equals("Low") && !c.isEmpty()) return pick(c).name() + ".last"; }
			default -> { }
		}
		if (sealed.containsKey(t)) return expr(pick(sealed.get(t)), depth - 1);
		if (enums.containsKey(t)) return r.nextInt(3) == 0 ? t + ".values()[(" + cast("int", depth - 1) + " & 0x7FFFFFFF) % " + enums.get(t).size() + "]" : t + "." + pick(enums.get(t));
		if (t.equals("Mix")) return lambda();
		return "new " + t + "(" + records.get(t).stream().map(p -> List.of(TYPES).contains(p.type()) ? cast(p.type(), depth - 1) : expr(p.type(), depth - 1)).collect(Collectors.joining(", ")) + ")";
	}
	private String lambda() {
		var kept = vars.stream().filter(v -> !v.writable() && !v.name().startsWith("i") && !v.type().equals("Count")).toList(); var n = lambdas++;
		return "((Mix) ((a" + n + ", b" + n + ") -> a" + n + pick(List.of(" * ", " + ", " ^ ")) + "b" + n + (kept.isEmpty() || r.nextInt(3) == 0 ? " + " + r.nextInt(50) : " + h(" + pick(kept).name() + ")") + "))";
	}
	private String maker(int depth) { var n = "k" + lambdas++; var size = vars.size(); var was = vars; vars = new ArrayList<>(was.stream().filter(v -> !v.writable() && !v.name().startsWith("i") && !v.type().equals("Count")).toList()); vars.add(new Var("int", n, false)); var s = n + " -> " + expr("Low", depth - 1); vars = was; return s; }
	private List<String> holders(String t) { return records.entrySet().stream().filter(e -> e.getValue().stream().anyMatch(p -> p.type().equals(t))).map(Map.Entry::getKey).toList(); }
	private String part(String holder, String t, int depth) { return "(" + expr(holder, depth - 1) + ")." + pick(records.get(holder).stream().filter(p -> p.type().equals(t)).toList()).name() + "()"; }
	private boolean plain(String t) { return records.get(t).stream().allMatch(p -> List.of(TYPES).contains(p.type()) || records.containsKey(p.type()) && plain(p.type())); }

	private String number(String t, int depth) {
		var c = vars.stream().filter(v -> v.type().equals("Count")).toList();
		if (t.equals("boolean")) { var k = pick(List.of("P0", "P1", "Low", "E0", "E1")); return k.startsWith("E") ? "(" + expr(k, depth - 1) + pick(List.of(" == ", " != ")) + expr(k, depth - 1) + ")" : "(" + expr(k, depth - 1) + ").equals(" + expr(pick(List.of(k, "P0")), depth - 1) + ")"; }
		if (t.equals("int")) return switch (r.nextInt(6)) {
			case 0 -> "(" + expr(pick(List.of("Low", "High", "P0", "E1")), depth - 1) + ")." + pick(List.of("m", "d")) + "(" + cast("int", depth - 1) + ")"; case 1 -> "(" + expr("E0", depth - 1) + ").ordinal()"; case 2 -> { var k = pick(List.of("P0", "P1", "P2", "Q0")); yield plain(k) ? "(" + expr(k, depth - 1) + ").hashCode()" : "E1.values().length"; }
			case 3 -> "(" + expr("E1", depth - 1) + ").w"; case 4 -> "box(" + pick(List.of("z -> z + 1", "z -> z * 3", "Integer::reverse")) + ", " + cast("int", depth - 1) + ")"; default -> c.isEmpty() ? "apply(" + pick(List.of("Math::max", "Integer::sum", "(y, z) -> y - z")) + ", " + cast("int", depth - 1) + ", " + cast("int", depth - 1) + ")" : pick(c).name() + ".n";
		};
		if (!c.isEmpty() && r.nextInt(3) == 0) { var v = pick(c).name(); return r.nextBoolean() ? "h(" + v + ".look())" : "h(" + v + ".last)"; }
		var k = kind(); return k.equals("Mix") ? "(" + expr(k, depth - 1) + ").mix(" + cast("int", depth - 1) + ", " + cast("long", depth - 1) + ")" : "h(" + expr(k, depth - 1) + ")";
	}

	@Override String program(String name, int methods) {
		var s = super.program(name, methods); var last = s.lastIndexOf('}');
		return s.substring(0, last) + "\tstatic Low make(Maker m, int a) { return m.make(a); }\n\tstatic int box(java.util.function.Function<Integer, Integer> f, int v) { return f.apply(v); }\n\tstatic int apply(java.util.function.IntBinaryOperator f, int a, int b) { return f.applyAsInt(a, b); }\n" + pairs.stream().map(t -> "\tstatic long two(" + t + " a, " + t + " b, " + t + " c) { return h(a) * 31 + h(b) * 7 + h(c); }\n").collect(Collectors.joining()) + "}\n";
	}
}
