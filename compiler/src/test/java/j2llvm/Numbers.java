package j2llvm;

import module java.base;

/** Writes random programs over Java's numbers: every operator, conversion and loop, with the numbers where arithmetic breaks. */
class Numbers {
	static final int[] INTS = { 0, 1, -1, 2, -2, 7, 31, 32, 33, 63, 64, 127, 128, 255, 256, 32767, 32768, 65535, 65536, 46341, 0x55555555, 0xAAAAAAAA, 1 << 30, Integer.MAX_VALUE, Integer.MAX_VALUE - 1, Integer.MIN_VALUE, Integer.MIN_VALUE + 1 };
	static final long[] LONGS = { 0, 1, -1, 2, 10, 63, 64, Integer.MAX_VALUE, Integer.MIN_VALUE, 1L << 31, 1L << 32, 0xFFFFFFFFL, 1L << 53, (1L << 53) + 1, 1L << 62, Long.MAX_VALUE, Long.MIN_VALUE, Long.MIN_VALUE + 1, 3037000500L, 0x5555555555555555L };
	static final float[] FLOATS = { 0f, -0f, 1f, -1f, 0.5f, 1.5f, 2.5f, -2.5f, 1e-45f, Float.MIN_NORMAL, 1.7632415e-38f, 16777216f, 16777218f, 2147483648f, -2147483648f, 9.223372e18f, 1e20f, -1e20f, 3.14159f, Float.MAX_VALUE, -Float.MAX_VALUE, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.NaN };
	static final double[] DOUBLES = { 0d, -0d, 1d, -1d, 0.1, 0.5, 1.5, 4.9e-324, Double.MIN_NORMAL, 3.337610787760802e-308, 2147483647d, 2147483648d, -2147483649d, 4503599627370497.5, 9007199254740993d, 9.223372036854775807e18, -9.3e18, 1e300, -1e300, 3.141592653589793, Double.MAX_VALUE, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NaN };
	static final String[] TYPES = { "int", "long", "float", "double", "byte", "short", "char", "boolean" };
	record Var(String type, String name, boolean writable) { }
	record Sig(String name, String result, List<String> parameters) { }

	final Random r; final StringBuilder out = new StringBuilder(); final List<Sig> made = new ArrayList<>(); List<Var> vars; int names, loops;

	Numbers(long seed) { r = new Random(seed); }
	<T> T pick(List<T> l) { return l.get(r.nextInt(l.size())); }
	String type() { return TYPES[r.nextInt(3) == 0 ? r.nextInt(8) : r.nextInt(4)]; }

	String program(String name, int methods) {
		out.append("import j2n.*;\nclass ").append(name).append(" {\n\tstatic int some(int v) { return v == 0 ? 7 : v; }\n\tstatic long some(long v) { return v == 0 ? -3 : v; }\n\tstatic long h(int v) { return v * 31L; }\n\tstatic long h(long v) { return v ^ v >>> 17; }\n\tstatic long h(boolean v) { return v ? 5 : 3; }\n\tstatic long h(float v) { return Float.floatToIntBits(v); }\n\tstatic long h(double v) { return Double.doubleToLongBits(v); }\n").append(declarations());
		for (int i = 0; i < methods; i++) method(i);
		return out.append("}\n").toString();
	}
	private void method(int i) {
		vars = new ArrayList<>(); loops = 0; var types = new ArrayList<String>(); var sig = new StringJoiner(", "); var n = 1 + r.nextInt(5);
		for (int k = 0; k < n; k++) { var t = type(); types.add(t); vars.add(new Var(t, "p" + k, true)); sig.add(t + " p" + k); }
		var result = type(); out.append("\t@Export(name = \"f").append(i).append("\") static long f").append(i).append("(").append(sig).append(") {\n\t\tlong seen = 0;\n").append(start());
		block(2, 3 + r.nextInt(6), "\t\t"); out.append("\t\treturn seen * 31 + h(").append(cast(result, 4)).append(");\n").append(finish()).append("\t}\n"); made.add(new Sig("f" + i, "long", types));
	}
	/** Folds a value that was just assigned into the result, so that nothing is computed without being looked at. */
	void seen(String tab, String name) { out.append(tab).append("seen = seen * 31 + h(").append(name).append(");\n"); }
	void block(int depth, int statements, String tab) { var before = vars.size(); for (int k = 0; k < statements; k++) statement(depth, tab); while (vars.size() > before) vars.removeLast(); }

	private void statement(int depth, String tab) {
		if (more(depth, tab)) return; var writable = vars.stream().filter(v -> v.writable() && List.of(TYPES).contains(v.type())).toList(); if (writable.isEmpty()) return;
		switch (r.nextInt(depth > 0 ? 9 : 5)) {
			case 0, 1 -> { var t = type(); var v = "v" + names++; out.append(tab).append(t).append(" ").append(v).append(" = ").append(cast(t, 4)).append(";\n"); vars.add(new Var(t, v, true)); seen(tab, v); }
			case 2 -> { var v = pick(writable); out.append(tab).append(v.name()).append(" = ").append(cast(v.type(), 4)).append(";\n"); seen(tab, v.name()); }
			case 3 -> { var v = pick(writable); if (v.type().equals("boolean")) out.append(tab).append(v.name()).append(" ^= ").append(expr("boolean", 2)).append(";\n"); else { var ops = v.type().equals("float") || v.type().equals("double") ? List.of("+=", "-=", "*=", "/=", "%=") : List.of("+=", "-=", "*=", "&=", "|=", "^=", "<<=", ">>=", ">>>="); var op = pick(ops); out.append(tab).append(v.name()).append(" ").append(op).append(" ").append(op.contains("<") || op.contains(">") || op.matches("[&|^]=") ? expr(r.nextBoolean() ? "int" : "long", 2) : expr(TYPES[r.nextInt(7)], 2)).append(";\n"); } seen(tab, v.name()); }
			case 4 -> { var v = pick(writable); if (!v.type().equals("boolean")) out.append(tab).append(r.nextBoolean() ? v.name() + "++" : "--" + v.name()).append(";\n"); seen(tab, v.name()); }
			case 5, 6 -> { out.append(tab).append("if (").append(expr("boolean", 3)).append(") {\n"); block(depth - 1, 1 + r.nextInt(3), tab + "\t"); if (r.nextBoolean()) { out.append(tab).append("} else {\n"); block(depth - 1, 1 + r.nextInt(3), tab + "\t"); } out.append(tab).append("}\n"); }
			case 7 -> {
				if (loops++ > 1) return; var v = "i" + names++; var n = 1 + r.nextInt(9); var before = vars.size(); vars.add(new Var("int", v, false));
				out.append(tab).append(switch (r.nextInt(3)) { case 0 -> "for (int " + v + " = 0; " + v + " < " + n + "; " + v + "++) {\n"; case 1 -> "for (int " + v + " = " + n + "; " + v + " != 0; " + v + "--) {\n"; default -> "for (int " + v + " = " + (Integer.MAX_VALUE - n) + "; " + v + " > 0; " + v + "++) {\n"; });
				block(depth - 1, 1 + r.nextInt(4), tab + "\t"); if (r.nextInt(3) == 0) out.append(tab).append("\tif (").append(expr("boolean", 2)).append(") ").append(r.nextBoolean() ? "break" : "continue").append(";\n"); out.append(tab).append("}\n"); while (vars.size() > before) vars.removeLast();
			}
			default -> {
				out.append(tab).append("switch (").append(cast("int", 2)).append(r.nextBoolean() ? " & 7" : "").append(") {\n"); var used = new HashSet<Integer>();
				for (int k = 0; k < 4; k++) { var label = r.nextBoolean() ? k : INTS[r.nextInt(INTS.length)]; if (!used.add(label)) continue; out.append(tab).append("\tcase ").append(label).append(": {\n"); block(depth - 1, 1 + r.nextInt(2), tab + "\t\t"); out.append(tab).append("\t}").append(r.nextInt(3) == 0 ? "" : " break;").append("\n"); }
				out.append(tab).append("\tdefault: {\n"); block(depth - 1, 1, tab + "\t\t"); out.append(tab).append("\t}\n").append(tab).append("}\n");
			}
		}
	}

	/** What stands around the body of every method. */
	String start() { return ""; }
	String finish() { return ""; }
	/** What a kind of program adds to the numbers: statements, and expressions. */
	boolean more(int depth, String tab) { return false; }
	String object(String t, int depth) { return null; }
	String declarations() { return ""; }

	/** An expression of exactly this type. */
	String cast(String t, int depth) { return t.equals("boolean") ? expr(t, depth) : "(" + t + ") (" + expr(t, depth) + ")"; }
	private String number(int depth) { return expr(TYPES[r.nextInt(7)], depth); }

	/** An expression that this type's operators accept; byte, short and char may come out as int. */
	String expr(String t, int depth) {
		var other = object(t, depth); if (other != null) return other;
		if (depth <= 0 || r.nextInt(6) == 0) return leaf(t);
		if (r.nextInt(12) == 0) { var can = made.stream().filter(s -> s.result().equals(t)).toList(); if (!can.isEmpty() && loops == 0) { var s = pick(can); return s.name() + "(" + s.parameters().stream().map(p -> cast(p, depth - 2)).collect(Collectors.joining(", ")) + ")"; } }
		if (r.nextInt(9) == 0) return "(" + expr("boolean", depth - 1) + " ? " + cast(t, depth - 1) + " : " + cast(t, depth - 1) + ")";
		return switch (t) {
			case "boolean" -> switch (r.nextInt(6)) { case 0 -> "(" + expr(t, depth - 1) + pick(List.of(" && ", " || ", " ^ ", " & ", " == ")) + expr(t, depth - 1) + ")"; case 1 -> "!" + expr(t, depth - 1); case 2 -> "Float.isNaN(" + cast("float", depth - 1) + ")"; default -> "(" + number(depth - 1) + pick(List.of(" < ", " <= ", " > ", " >= ", " == ", " != ")) + number(depth - 1) + ")"; };
			case "float", "double" -> switch (r.nextInt(8)) {
				case 0 -> "(" + t + ") " + "(" + number(depth - 1) + ")"; case 1 -> "Math." + pick(List.of("min", "max")) + "(" + cast(t, depth - 1) + ", " + cast(t, depth - 1) + ")"; case 2 -> t.equals("float") ? "Float.intBitsToFloat(" + expr("int", depth - 1) + ")" : "Math." + pick(List.of("sqrt", "floor", "ceil", "rint")) + "(" + expr(t, depth - 1) + ")";
				case 3 -> pick(List.of("-", "Math.abs")) + "(" + cast(t, depth - 1) + ")"; default -> "(" + cast(t, depth - 1) + pick(List.of(" + ", " - ", " * ", " / ", " % ")) + cast(pick(List.of(t, "float", "int")), depth - 1) + ")";
			};
			default -> {
				var big = t.equals("long"); var w = big ? "long" : "int"; var box = big ? "Long" : "Integer";
				yield switch (r.nextInt(12)) {
					case 0 -> "(" + w + ") (" + number(depth - 1) + ")"; case 1 -> "(" + expr(w, depth - 1) + pick(List.of(" << ", " >> ", " >>> ")) + expr(r.nextBoolean() ? "int" : "long", depth - 1) + ")"; case 2, 3 -> "(" + cast(w, depth - 1) + pick(List.of(" / ", " % ")) + "some(" + cast(w, depth - 1) + "))";
					case 4 -> pick(List.of("-", "~")) + "(" + expr(w, depth - 1) + ")"; case 5 -> "Math." + pick(List.of("min", "max", "floorMod")).replace("floorMod", "min") + "(" + cast(w, depth - 1) + ", " + cast(w, depth - 1) + ")"; case 6 -> big ? "Double.doubleToLongBits(" + cast("double", depth - 1) + ")" : "Float.floatToIntBits(" + cast("float", depth - 1) + ")";
					case 7 -> box + "." + pick(List.of("bitCount", "numberOfLeadingZeros", "numberOfTrailingZeros", "reverseBytes", "reverse", "highestOneBit", "signum")) + "(" + cast(w, depth - 1) + ")"; case 8 -> box + "." + pick(List.of("rotateLeft", "rotateRight")) + "(" + cast(w, depth - 1) + ", " + cast("int", depth - 1) + ")"; case 9 -> big ? "Math.multiplyHigh(" + cast(w, depth - 1) + ", " + cast(w, depth - 1) + ")" : "Math.round(" + cast("float", depth - 1) + ")";
					default -> "(" + expr(w, depth - 1) + pick(List.of(" + ", " - ", " * ", " & ", " | ", " ^ ")) + expr(w, depth - 1) + ")";
				};
			}
		};
	}
	private String leaf(String t) {
		var same = vars.stream().filter(v -> v.type().equals(t)).toList(); if (!same.isEmpty() && r.nextInt(4) != 0) return pick(same).name();
		return switch (t) {
			case "boolean" -> r.nextBoolean() ? "true" : "false"; case "long" -> literal(LONGS[r.nextInt(LONGS.length)]); case "float" -> "Float.intBitsToFloat(" + Float.floatToIntBits(FLOATS[r.nextInt(FLOATS.length)]) + ")"; case "double" -> { var d = DOUBLES[r.nextInt(DOUBLES.length)]; yield Double.isNaN(d) ? "Double.NaN" : Double.isInfinite(d) ? d > 0 ? "Double.POSITIVE_INFINITY" : "Double.NEGATIVE_INFINITY" : "(" + d + ")"; }
			case "int" -> literal(INTS[r.nextInt(INTS.length)]); default -> "(" + t + ") " + literal(INTS[r.nextInt(INTS.length)]);
		};
	}
	static String literal(int v) { return v == Integer.MIN_VALUE ? "Integer.MIN_VALUE" : "(" + v + ")"; }
	static String literal(long v) { return v == Long.MIN_VALUE ? "Long.MIN_VALUE" : "(" + v + "L)"; }

	/** An argument: an extreme number half of the time. */
	static Object value(Class<?> t, Random r) {
		var odd = r.nextBoolean(); var i = odd ? INTS[r.nextInt(INTS.length)] : r.nextInt();
		return switch (t.descriptorString()) { case "I" -> i; case "B" -> (byte) i; case "S" -> (short) i; case "C" -> (char) i; case "Z" -> r.nextBoolean(); case "J" -> odd ? LONGS[r.nextInt(LONGS.length)] : r.nextLong(); case "F" -> odd ? FLOATS[r.nextInt(FLOATS.length)] : Float.intBitsToFloat(i); default -> odd ? DOUBLES[r.nextInt(DOUBLES.length)] : Double.longBitsToDouble(r.nextLong()); };
	}
}
