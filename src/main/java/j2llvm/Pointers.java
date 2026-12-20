package j2llvm;

import module java.base;

/** The methods of Address: one instruction each. */
abstract class Pointers extends Switches {
	Pointers(Compiler c, Method m) { super(c, m); }

	/** The methods of Here: what the runtime cannot say in Java. */
	void here(String name) {
		switch (name) {
			case "eight", "sixteen" -> { var n = name.equals("eight") ? 8 : 16; var b = fresh(n); ln("store i" + n * 8 + " 0, ptr " + b); push(c.pointer, b); }
			case "kernel" -> { var all = new String[7]; for (int k = 6; k >= 0; k--) all[k] = num(); push(Ty.I64, let(Start.kernel(c.target, all))); }
			case "arm" -> push(Ty.I32, c.target.arm() ? "1" : "0");
			case "library" -> push(Ty.I32, c.library ? "1" : "0");
			case "stack" -> { c.outside(Start.STACK, "global ptr"); push(c.pointer, let("load ptr, ptr @" + Start.STACK)); }
			case "leave" -> { c.declare(Start.EXIT, "hidden void", "i32"); ln("call void @" + Start.EXIT + "(i32 " + num() + ")"); }
			case "address" -> push(c.pointer, num());
			case "end" -> { end("unreachable"); mark("U" + tmp++); }
			case "text" -> { if (!w.heap) throw new Refusal(Rule.STRING, "a new one"); w.make(World.STRING); var n = num(); push(c.layout.ref(World.STRING, Set.of(World.STRING)).fresh(true), call(HEAP, "array(III)Lj2n/Address;", number(w.id(World.STRING)), new Val(Ty.I32, n), number(1)).v()); }
			case "like" -> { var n = num(); var a = pop(); sure(a); if (a.t().can.isEmpty()) never(a, null); else push(c.layout.ref(a.t().cls, a.t().can).fresh(true), call(HEAP, "checked(III)Lj2n/Address;", new Val(Ty.I32, classOf(a.v())), new Val(Ty.I32, n), number(shift(a.t().can.iterator().next()))).v()); }
			case "small" -> { var i = num(); var k = m.owner(); push(c.layout.ref(k, Set.of(k)).fresh(true), at(c.image.table(k), let("mul i64 " + let("zext i32 " + i + " to i64") + ", " + c.layout.size(k)))); }
			case "type" -> { var o = pop(); sure(o); w.make("java/lang/Class"); var t = c.layout.ref("java/lang/Class", Set.of("java/lang/Class")).fresh(true); if (o.t().can.isEmpty()) never(o, null); else push(t, o.t().can.size() == 1 ? c.image.described(o.t().can.iterator().next()) : let("load ptr, ptr " + at(c.image.described(o.t().can), let("mul i64 " + let("zext i32 " + classOf(o.v()) + " to i64") + ", 8")))); }
			case "files" -> { w.make(Compiler.FILES); c.data.globals.putIfAbsent("@files", ""); c.flows.add(Compiler.FILES + "[]", Set.of(World.STRING)); push(array(Compiler.FILES), "@files"); }
			default -> { c.declare("llvm.trap", "void", ""); ln("call void @llvm.trap()"); }
		}
	}

	void address(String name, MethodTypeDesc d) {
		switch (name) {
			case "add" -> {
				if (d.parameterCount() == 2) throw new Refusal(Rule.UNSUPPORTED, "Address.add with a structure class");
				var v = pop();
				var by = v.t().wide() ? v.v() : let("sext i32 " + v.v() + " to i64");
				push(c.pointer, let("getelementptr i8, ptr " + num() + ", i64 " + by));
			}
			case "toLong" -> push(Ty.I64, let("ptrtoint ptr " + num() + " to i64"));
			case "toInt" -> push(Ty.I32, let("trunc i64 " + let("ptrtoint ptr " + num() + " to i64") + " to i32"));
			case "fromLong" -> push(c.pointer, let("inttoptr i64 " + num() + " to ptr"));
			case "fromInt" -> push(c.pointer, let("inttoptr i64 " + let("sext i32 " + num() + " to i64") + " to ptr"));
			case "isLessThan" -> { var b = num(); var a = num(); push(Ty.I32, let("zext i1 " + let("icmp ult ptr " + a + ", " + b) + " to i32")); }
			case "diff" -> {
				var b = let("ptrtoint ptr " + num() + " to i64"); var a = let("ptrtoint ptr " + num() + " to i64"); push(Ty.I64, let("sub i64 " + a + ", " + b));
			}
			case "align" -> {
				var n = let("sext i32 " + num() + " to i64");
				var a = let("ptrtoint ptr " + num() + " to i64");
				var up = let("add i64 " + a + ", " + let("sub i64 " + n + ", 1"));
				need(let("icmp ne i64 " + n + ", 0"), "java.lang.ArithmeticException: alignment 0");
				push(c.pointer, let("inttoptr i64 " + let("mul i64 " + let("udiv i64 " + up + ", " + n) + ", " + n) + " to ptr"));
			}
			case "sizeOf" -> push(Ty.I32, "8");
			case "fillZero", "fill" -> {
				var n = let("sext i32 " + num() + " to i64");
				var v = name.equals("fill") ? let("trunc i32 " + num() + " to i8") : "0";
				c.declare("llvm.memset.p0.i64", "void", "ptr, i8, i64, i1");
				ln("call void @llvm.memset.p0.i64(ptr " + num() + ", i8 " + v + ", i64 " + n + ", i1 false)");
			}
			case "moveMemoryBlock" -> {
				var n = let("sext i32 " + num() + " to i64");
				var to = num();
				c.declare("llvm.memmove.p0.p0.i64", "void", "ptr, ptr, i64, i1");
				ln("call void @llvm.memmove.p0.p0.i64(ptr " + to + ", ptr " + num() + ", i64 " + n + ", i1 false)");
			}
			default -> {
				var what = name.substring(Math.min(3, name.length()));
				var stored = switch (what) {
					case "Byte" -> "i8";
					case "Short", "Char" -> "i16";
					case "Int" -> "i32";
					case "Long" -> "i64";
					case "Float" -> "float";
					case "Double" -> "double";
					case "Address" -> "ptr";
					default -> throw new Refusal(Rule.UNSUPPORTED, "Address." + name);
				};
				var small = stored.equals("i8") || stored.equals("i16");
				if (name.startsWith("put")) {
					var v = pop(); var x = small ? let("trunc i32 " + v.v() + " to " + stored) : v.v(); ln("store " + stored + " " + x + ", ptr " + num() + ", align 1");
				}
				else {
					var x = let("load " + stored + ", ptr " + num() + ", align 1");
					push(what.equals("Address") ? c.pointer : small ? Ty.I32 : switch (stored) {
						case "i64" -> Ty.I64; case "float" -> Ty.F32; case "double" -> Ty.F64; default -> Ty.I32;
					}, small ? let((what.equals("Char") ? "zext " : "sext ") + stored + " " + x + " to i32") : x);
				}
			}
		}
	}
}
