package j2llvm;

import module java.base;

/** Java's arithmetic, exactly: it wraps, shift counts are masked, x / 0 stops, MIN_VALUE / -1 does not, and float to int saturates. */
abstract class Arith extends Raising {
	String[] compared;          // the operands of a float comparison, when the next instruction is the branch on it

	Arith(Compiler c, Method m) { super(c, m); }

	static Ty of(TypeKind k) { return switch (k) { case LONG -> Ty.I64; case FLOAT -> Ty.F32; case DOUBLE -> Ty.F64; case REFERENCE, VOID -> null; default -> Ty.I32; }; }

	void operator(OperatorInstruction o) {
		var n = o.opcode().name(); var t = of(o.typeKind());
		if (n.contains("CMP")) { compare(n); return; }
		if (n.equals("ARRAYLENGTH")) { var v = pop(); var a = v.v(); if (!v.t().fresh) exists(a); push(Ty.I32, let("load i32, ptr " + (w.heap ? at(a, 4) : a))); return; }
		var op = n.substring(1);
		if (op.equals("NEG")) { var a = num(); push(t, let(t.real() ? "fneg " + t.ll + " " + a : "sub " + t.ll + " 0, " + a)); return; }
		var b = num(); var a = num();
		push(t, switch (op) {
			case "SHL" -> shift("shl", t, a, b);
			case "USHR" -> shift("lshr", t, a, b);
			case "DIV", "REM" -> t.real() ? op.equals("DIV") ? let("fdiv " + t.ll + " " + a + ", " + b) : rest(t, a, b) : divide(t, a, b, op.equals("DIV"));
			default -> n.equals("ISHR") || n.equals("LSHR") ? shift("ashr", t, a, b) : let((t.real() ? "f" : "") + op.toLowerCase() + " " + t.ll + " " + a + ", " + b);
		});
	}

	private String shift(String how, Ty t, String a, String count) {
		var s = let("and i32 " + count + ", " + (t.wide() ? 63 : 31)); if (t.wide()) s = let("zext i32 " + s + " to i64");
		return let(how + " " + t.ll + " " + a + ", " + s);
	}

	private String divide(Ty t, String a, String b, boolean quotient) {
		need(let("icmp ne " + t.ll + " " + b + ", 0"), "java.lang.ArithmeticException: / by zero");
		var minus = let("icmp eq " + t.ll + " " + b + ", -1"); var safe = let("select i1 " + minus + ", " + t.ll + " 1, " + t.ll + " " + b);
		if (!quotient) return let("srem " + t.ll + " " + a + ", " + safe);          // a % 1 and a % -1 are both 0
		var q = let("sdiv " + t.ll + " " + a + ", " + safe);
		var neg = let("sub " + t.ll + " 0, " + a);
		return let("select i1 " + minus + ", " + t.ll + " " + neg + ", " + t.ll + " " + q);
	}
	/** The remainder of two floats: a C library call in LLVM, our own Java code here. */
	private String rest(Ty t, String a, String b) {
		var f = c.runtime("Remainder", "of(DD)D", this);
		if (t == Ty.F64) return let("call double " + f + "(double " + a + ", double " + b + ")");
		return let("fptrunc double " + let("call double " + f + "(double " + let("fpext float " + a + " to double") + ", double " + let("fpext float " + b + " to double") + ")") + " to float");
	}

	private void compare(String n) {
		var b = num(); var a = num();
		if (n.equals("LCMP")) { c.declare("llvm.scmp.i32.i64", "i32", "i64, i64"); push(Ty.I32, let("call i32 @llvm.scmp.i32.i64(i64 " + a + ", i64 " + b + ")")); return; }
		var ll = n.startsWith("F") ? "float " : "double "; var nan = n.endsWith("G");
		var less = let("fcmp " + (nan ? "olt " : "ult ") + ll + a + ", " + b); var more = let("fcmp " + (nan ? "ugt " : "ogt ") + ll + a + ", " + b);
		push(Ty.I32, let("select i1 " + less + ", i32 -1, i32 " + let("zext i1 " + more + " to i32"))); compared = new String[] { n, ll + a + ", " + b };
	}

	/** The condition of a branch, for an opcode such as IFLT or IF_ICMPGE. */
	String condition(String n, String[] floats) {
		if (n.startsWith("IF_ICMP")) { var y = num(); var x = num(); return let("icmp " + signed(n.substring(7)) + " i32 " + x + ", " + y); }
		var x = num(); var op = n.substring(2); if (floats == null) return let("icmp " + signed(op) + " i32 " + x + ", 0");
		var nan = floats[0].endsWith("G");         // which answer a comparison with NaN gives: 1 or -1
		return let("fcmp " + switch (op) {
			case "EQ" -> "oeq";
			case "NE" -> "une";
			case "LT" -> nan ? "olt" : "ult";
			case "LE" -> nan ? "ole" : "ule";
			case "GT" -> nan ? "ugt" : "ogt";
			default -> nan ? "uge" : "oge";
		} + " " + floats[1]);
	}
	private static String signed(String op) {
		return switch (op) { case "EQ" -> "eq"; case "NE" -> "ne"; case "LT" -> "slt"; case "GE" -> "sge"; case "GT" -> "sgt"; default -> "sle"; };
	}

	void convert(TypeKind from, TypeKind to) { push(of(to), converted(num(), of(from), to)); }
	String converted(String a, Ty f, TypeKind to) {
		var t = of(to);
		return switch (to) {
			case BYTE -> let("sext i8 " + let("trunc i32 " + a + " to i8") + " to i32");
			case SHORT -> let("sext i16 " + let("trunc i32 " + a + " to i16") + " to i32");
			case CHAR -> let("zext i16 " + let("trunc i32 " + a + " to i16") + " to i32");
			case FLOAT, DOUBLE -> let((f.real() ? to == TypeKind.FLOAT ? "fptrunc " : "fpext " : "sitofp ") + f.ll + " " + a + " to " + t.ll);
			case INT, BOOLEAN, LONG -> {
				if (!f.real() && f == t) yield a;
				if (!f.real()) yield let((t.wide() ? "sext " : "trunc ") + f.ll + " " + a + " to " + t.ll);
				var n = "llvm.fptosi.sat." + t.ll + "." + (f == Ty.F32 ? "f32" : "f64");
				c.declare(n, t.ll, f.ll);
				yield let("call " + t.ll + " @" + n + "(" + f.ll + " " + a + ")");         // NaN is 0, out of range is the nearest: Java's rule
			}
			default -> throw new IllegalStateException(to.name());
		};
	}
}
