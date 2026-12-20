package j2llvm;

import module java.base;

/** Objects on a heap: a reference is a pointer to a class number and the fields. Here a type marked 'fresh' is one that is known not to be null. */
abstract class Heaped extends Arith {
	static final String HEAP = "j2llvm/rt/Heap", STORED = "#stored";

	Heaped(Compiler c, Method m) { super(c, m); }
	abstract Val call(String owner, String sig, Val... args);
	abstract void start(String k);

	/** A new object, all zero but for its class number. A string gets its place only when its length is known, in its constructor. */
	Ty create(String k) {
		c.allowed(k, "<init>"); w.make(k); var t = c.layout.ref(k, Set.of(k)).site(++tmp); if (k.equals(World.STRING)) { push(t, "null"); return t; }
		begin(k); var p = let("call noalias nonnull align 8 ptr " + c.runtime("Heap", "take(J)Lj2n/Address;", this) + "(i64 " + c.layout.size(k) + ") #2");
		ln("store i32 " + w.id(k) + ", ptr " + p);
		if (w.supers(k).contains(World.THROWABLE)) ln("store i32 " + c.place(m, line) + ", ptr " + at(p, c.layout.of(k).get(World.THROWABLE + ".at").at()));
		push(t, p); return t;
	}
	void sure(Val o) { if (!o.t().fresh && o.t().site == 0) exists(o.v()); }

	/** Runs a class's start-up code at its first use, when it could not be run while compiling. */
	void begin(String k) {
		if (!w.supers(m.owner()).contains(k) && !m.owner().startsWith(k + "$$L") && c.late(k)) begun(k);
	}
	void begun(String k) {
		var up = w.superOf(k);
		var flag = "@\"" + k + "#begun\""; c.data.globals.put(flag, "internal global i8 0");
		need(let("icmp ne i8 " + let("load i8, ptr " + flag) + ", 0"), () -> { ln("store i8 1, ptr " + flag); if (up != null) begin(up); if (w.starts(k)) start(k); });
	}
	void fixed(Opcode op, String owner, String name, ClassDesc type) {
		var what = World.dotted(owner) + "." + name; if (name.equals("$assertionsDisabled")) { if (op == Opcode.GETSTATIC) push(Ty.I32, "1"); else pop(); return; }
		var k = w.supers(owner).stream().filter(x -> w.get(x) != null && w.get(x).fields().stream().anyMatch(f -> f.fieldName().equalsString(name))).findFirst().orElseThrow(() -> new Refusal(Rule.TJDK, what));
		c.allowed(k, name); begin(k);
		var f = w.get(k).fields().stream().filter(x -> x.fieldName().equalsString(name)).findFirst().orElseThrow(); var key = k + "." + name; var late = c.late(k);
		var first = late ? null : c.first(k, f);
		if (op == Opcode.GETSTATIC && !late && f.flags().has(AccessFlag.FINAL)) { var v = c.image.constant(first, type, what, key); push(c.layout.of(type, key).fresh(first != null), v); return; }
		var place = "@\"" + key + "\""; var t = c.layout.of(type, key);
		c.data.globals.put(place, "internal global " + t.ll + " " + (first == null ? t.real() ? "0.0" : t.ll.equals("ptr") ? "null" : "0" : c.image.constant(first, type, what, key)));
		if (op == Opcode.GETSTATIC) push(c.layout.of(type, key), let("load " + t.ll + ", ptr " + place));
		else { var v = pop(); if (v.t().cls != null) fits(v.t(), World.name(type), "static field " + name); flows(key, v.t()); ln("store " + t.ll + " " + v.v() + ", ptr " + place); }
	}

	/** How far an index is shifted to find an element: 0 for a byte, 3 for a long or a reference. */
	static int shift(String array) { var s = Data.stored(array); return s == null ? 3 : switch (s) { case "i8" -> 0; case "i16" -> 1; case "i32", "float" -> 2; default -> 3; }; }
	String length(String a) { return let("load i32, ptr " + at(a, 4)); }
	Ty array(String type) { w.make(type); return c.layout.ref(type, Set.of(type)).fresh(true); }
	void array(String type, String n) { var checked = !n.matches("\\d+"); push(array(type), call(HEAP, (checked ? "checked" : "array") + "(III)Lj2n/Address;", number(w.id(type)), new Val(Ty.I32, n), number(shift(type))).v()); }
	static Val number(int v) { return new Val(Ty.I32, String.valueOf(v)); }

	void arrays(String type, int levels) {
		var sizes = block("sizes", levels * 4); for (int i = levels - 1; i >= 0; i--) ln("store i32 " + num() + ", ptr " + at(sizes, i * 4)); var types = new ArrayList<Part>();
		var t = type; var up = "";
		for (int i = 0; i < levels; i++) { var a = array(t); types.add(new Part("i32", w.id(t))); types.add(new Part("i32", shift(t))); if (i > 0) flows(up + "[]", a); up = t; t = t.substring(1); }
		push(array(type), call(HEAP, "grid(Lj2n/Address;Lj2n/Address;II)Lj2n/Address;", new Val(c.pointer, c.data.global(types)), new Val(c.pointer, sizes), number(0), number(levels)).v());
	}
	/** The place of an element, after Java's checks. */
	private String place(Val a, String i, String stored) {
		sure(a); var n = length(a.v());
		need(let("icmp ult i32 " + i + ", " + n), () -> raise(call(RAISE, "index(III)Ljava/lang/Throwable;", new Val(Ty.I32, i), new Val(Ty.I32, n), number(c.place(m, line)))));
		return let("getelementptr inbounds " + stored + ", ptr " + at(a.v(), 8) + ", i64 " + let("zext i32 " + i + " to i64"));
	}
	static final String RAISE = "java/lang/Raise";
	void read(TypeKind k) {
		var i = num(); var a = pop(); if (w.kind(a.t()) == Kind.NULL || a.t().can.isEmpty()) { never(a, k == TypeKind.REFERENCE ? null : of(k)); return; }
		var stored = Data.stored(a.t().cls); if (stored == null) stored = k == TypeKind.REFERENCE ? "ptr" : Data.stored(a.t().can.iterator().next());
		var v = let("load " + stored + ", ptr " + place(a, i, stored));
		if (k == TypeKind.REFERENCE) { var can = new TreeSet<String>(); a.t().can.forEach(x -> can.addAll(c.flows.get(x + "[]"))); push(c.layout.ref(a.t().cls.startsWith("[") ? World.part(a.t().cls) : World.OBJECT, can), v); return; }
		var t = of(k); push(t, stored.equals(t.ll) ? v : let((k == TypeKind.CHAR ? "zext " : "sext ") + stored + " " + v + " to i32"));
	}
	void write(TypeKind k) {
		var v = pop(); var i = num(); var a = pop(); if (w.kind(a.t()) == Kind.NULL || a.t().can.isEmpty()) { sure(a); return; }
		var stored = k == TypeKind.REFERENCE ? "ptr" : Data.stored(a.t().can.iterator().next()); a.t().can.forEach(x -> c.flows.add(x + STORED, Set.of("yes")));
		if (k == TypeKind.REFERENCE) { if (w.kind(v.t()) == Kind.POINTER) throw new Refusal(Rule.POINTER, "stored in an array"); a.t().can.forEach(x -> c.flows.add(x + "[]", fitting(x, v.t().can))); }
		var p = place(a, i, stored); if (k == TypeKind.REFERENCE) fitting(a, v);
		ln("store " + stored + " " + (stored.equals(v.t().ll) ? v.v() : let("trunc i32 " + v.v() + " to " + stored)) + ", ptr " + p);
	}
	/** Those of these classes that an array of class x can hold: storing another throws. */
	private Set<String> fitting(String x, Set<String> can) { return can.stream().filter(k -> w.supers(k).contains(World.part(x))).collect(Collectors.toCollection(TreeSet::new)); }
	/** An array may be one of a narrower type than the program sees. Asked only where the classes that get there make it possible. */
	private void fitting(Val a, Val v) {
		for (var x : a.t().can) {
			var bad = v.t().can.stream().filter(k -> !w.supers(k).contains(World.part(x))).toList(); if (bad.isEmpty()) continue;
			var wrong = when(let("icmp ne ptr " + v.v() + ", null"), () -> let("and i1 " + let("icmp eq i32 " + classOf(a.v()) + ", " + w.id(x)) + ", " + one(v, bad)));
			need(let("xor i1 " + wrong + ", true"), "java.lang.ArrayStoreException");
		}
	}
	String classOf(String object) { return let("load i32, ptr " + object); }
	String one(Val o, List<String> of) {
		var id = classOf(o.v()); var r = "false"; for (var k : of) { var hit = let("icmp eq i32 " + id + ", " + w.id(k)); r = r.equals("false") ? hit : let("or i1 " + r + ", " + hit); } return r;
	}
	/** Code that can only be reached with null in hand, as far as is known by now. */
	void never(Val o, Ty result) { sure(o); end("unreachable"); mark("U" + tmp++); if (result == null) push(Ty.NULL, "null"); else push(result, result.real() ? "0.0" : "0"); }

	/** System.arraycopy, and the copy of a whole array. Both arrays hold elements of one size, or the JVM would throw. */
	void move(Val from, Val at, Val to, Val into, Val n) {
		sure(from); sure(to); if (from.t().can.isEmpty() || to.t().can.isEmpty()) return; var types = new TreeSet<>(from.t().can); types.addAll(to.t().can);
		var sizes = types.stream().filter(x -> x.startsWith("[")).map(Data::stored).map(s -> s == null ? "ptr" : s).distinct().toList();
		if (sizes.size() != 1 || !types.stream().allMatch(x -> x.startsWith("["))) throw new Refusal(Rule.UNSUPPORTED, "System.arraycopy between " + String.join(" and ", types));
		var all = new ArrayList<String>();
		if (sizes.getFirst().equals("ptr")) for (var x : to.t().can) { var fits = true; for (var y : from.t().can) { var more = c.flows.get(y + "[]"); c.flows.add(x + "[]", fitting(x, more)); fits &= fitting(x, more).size() == more.size(); } if (fits) all.add(x); }
		if (sizes.getFirst().equals("ptr") && all.size() < to.t().can.size()) need(let("or i1 " + let("icmp eq i32 " + classOf(from.v()) + ", " + classOf(to.v())) + ", " + one(to, all)), "java.lang.UnsupportedOperationException: System.arraycopy between arrays of different classes");
		to.t().can.forEach(x -> c.flows.add(x + STORED, Set.of("yes"))); var place = number(c.place(m, line));
		var bad = call(RAISE, "copy(IIIII)Z", at, new Val(Ty.I32, length(from.v())), into, new Val(Ty.I32, length(to.v())), n);
		need(let("icmp eq i32 " + bad.v() + ", 0"), () -> raise(call(RAISE, "copied(IIIIILjava/lang/String;I)Ljava/lang/Throwable;", at, new Val(Ty.I32, length(from.v())), into, new Val(Ty.I32, length(to.v())), n, new Val(c.layout.ref(World.STRING, Set.of(World.STRING)), c.data.text((sizes.getFirst().equals("ptr") ? "object array" : World.desc(types.first()).componentType().displayName()).intern())), place)));
		call(HEAP, "move(Lj2n/Address;ILj2n/Address;III)V", new Val(c.pointer, from.v()), at, new Val(c.pointer, to.v()), into, n, number(shift(types.first())));
	}
	void copied(Val a) {
		sure(a); if (a.t().can.isEmpty()) { never(a, null); return; }
		push(c.layout.ref(a.t().cls, a.t().can).fresh(true), call(HEAP, "copy(Lj2n/Address;I)Lj2n/Address;", new Val(c.pointer, a.v()), number(shift(a.t().can.iterator().next()))).v());
	}
}
