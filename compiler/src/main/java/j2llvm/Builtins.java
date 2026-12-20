package j2llvm;

import module java.base;

/** Methods of the JDK that are one operation of the processor, or that the compiler answers itself. */
abstract class Builtins extends Pointers {
	static final Map<String, String> DIRECT = new HashMap<>();          // methods that are one LLVM operation
	static {
		for (var t : List.of("I i32", "J i64")) {
			var p = t.split(" ");
			for (var e : Map.of("max", "smax", "min", "smin").entrySet())
				DIRECT.put("java/lang/Math." + e.getKey() + "(" + p[0] + p[0] + ")" + p[0], e.getValue() + "." + p[1]);
			DIRECT.put("java/lang/Math.abs(" + p[0] + ")" + p[0], "abs." + p[1]);
		}
		for (var t : List.of("F f32", "D f64")) {
			var p = t.split(" ");
			for (var e : Map.of("max", "maximum", "min", "minimum").entrySet())
				DIRECT.put("java/lang/Math." + e.getKey() + "(" + p[0] + p[0] + ")" + p[0], e.getValue() + "." + p[1]);
			DIRECT.put("java/lang/Math.abs(" + p[0] + ")" + p[0], "fabs." + p[1]);
		}
		DIRECT.put("java/lang/Math.sqrt(D)D", "sqrt.f64");
		for (var t : List.of("Integer (I) i32", "Long (J) i64")) {
			var p = t.split(" ");
			for (var e : Map.of("bitCount", "ctpop", "numberOfLeadingZeros", "ctlz", "numberOfTrailingZeros", "cttz").entrySet())
				DIRECT.put("java/lang/" + p[0] + "." + e.getKey() + p[1] + "I", e.getValue() + "." + p[2]);
			DIRECT.put("java/lang/" + p[0] + ".reverseBytes" + p[1] + p[1].charAt(1), "bswap." + p[2]);
		}
		for (var t : List.of("Float.floatToRawIntBits(F)I", "Float.intBitsToFloat(I)F", "Double.doubleToRawLongBits(D)J", "Double.longBitsToDouble(J)D"))
			DIRECT.put("java/lang/" + t, "bitcast");
	}

	Builtins(Compiler c, Method m) { super(c, m); }

	/** Methods of the JDK that need no body of their own here. */
	boolean builtin(Method t, MethodTypeDesc d, Val self, Val[] args) {
		var key = t.key().replace("java/lang/StrictMath.", "java/lang/Math."); var f = DIRECT.get(key);
		if (f != null && f.equals("bitcast")) {
			var r = c.layout.of(d.returnType(), ""); push(r, let("bitcast " + args[0].t().ll + " " + args[0].v() + " to " + r.ll)); return true;
		}
		if (f != null) {
			var ll = args[0].t().ll;
			var flag = f.startsWith("abs") || f.startsWith("ct") && !f.startsWith("ctpop");
			c.declare("llvm." + f, ll, ll + (args.length == 2 ? ", " + ll : flag ? ", i1" : ""));
			var v = let("call " + ll + " @llvm." + f + "(" + ll + " " + args[0].v() + (args.length == 2 ? ", " + ll + " " + args[1].v() : flag ? ", i1 false" : "") + ")");
			var r = c.layout.of(d.returnType(), "");
			push(r, r.ll.equals(ll) ? v : let("trunc i64 " + v + " to i32"));
			return true;
		}
		if (key.startsWith("java/lang/Math.fma(")) {
			if (!c.fused) throw new Refusal(Rule.PROCESSOR, "Math.fma");
			var r = args[0].t(); var f3 = "llvm.fma." + (r.wide() ? "f64" : "f32"); c.declare(f3, r.ll, r.ll + ", " + r.ll + ", " + r.ll);
			push(r, let("call " + r.ll + " @" + f3 + "(" + Arrays.stream(args).map(a -> r.ll + " " + a.v()).collect(Collectors.joining(", ")) + ")")); return true;
		}
		if (w.heap) return false;
		if (World.BOXES.contains(t.owner()) && t.name().equals("valueOf") && args.length == 1 && args[0].t().cls == null) {
			w.make(t.owner());
			var box = c.layout.ref(t.owner(), Set.of(t.owner()));
			var b = fresh(box.size);
			ln("store i32 " + w.id(t.owner()) + ", ptr " + b);
			ln("store " + args[0].t().ll + " " + args[0].v() + ", ptr " + at(b, c.layout.place(t.owner(), "value").at()));
			push(box, b);
			return true;
		}
		switch (t.key()) {
			case "java/lang/Enum.ordinal()I" -> push(Ty.I32, ordinal(self.v()));
			case "java/lang/Enum.name()Ljava/lang/String;", "java/lang/Enum.toString()Ljava/lang/String;" -> {
				var of = self.t().can.stream().map(w::enumOf).distinct().toList();
				if (of.size() > 1) throw new Refusal(Rule.UNSUPPORTED, "the name of a constant that may belong to " + String.join(" or ", of));
				push(c.layout.ref(World.STRING, Set.of(World.STRING)), of.isEmpty() ? "null" : let("load ptr, ptr " + at(c.data.names(c.constants(of.getFirst())), let("mul i64 " + let("zext i32 " + ordinal(self.v()) + " to i64") + ", 8"))));
			}
			case "java/lang/Enum.compareTo(Ljava/lang/Enum;)I" -> push(Ty.I32, let("sub i32 " + ordinal(self.v()) + ", " + ordinal(args[0].v())));
			case "java/lang/Enum.equals(Ljava/lang/Object;)Z" -> push(Ty.I32, let("zext i1 " + same(self, args[0]) + " to i32"));
			default -> { return false; }
		}
		return true;
	}
}
