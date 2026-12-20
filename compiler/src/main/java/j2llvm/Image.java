package j2llvm;

import module java.base;

/** Objects that start-up code made while the program was compiled, as data of a program with a heap: each once, and whoever held it holds it again. */
final class Image {
	final World w; final Layout layout; final Flows flows; final Data data; final Map<Object, String> names = new IdentityHashMap<>();

	Image(World w, Layout layout, Flows flows, Data data) { this.w = w; this.layout = layout; this.flows = flows; this.data = data; }

	/** The value of a static field in LLVM's text. */
	String constant(Object v, ClassDesc type, String what, String key) {
		if (type.isPrimitive()) return v == null ? TypeKind.from(type) == TypeKind.FLOAT || TypeKind.from(type) == TypeKind.DOUBLE ? "0.0" : "0" : Data.literal(v);
		if (v == null) return "null"; if (w.kind(World.name(type)) == Kind.POINTER) throw new Refusal(Rule.START, what, "an Address is known only when the program runs");
		flows.add(key, Set.of(type(v, what))); return object(v, what);
	}
	/** The class of an object, under its name in the program. */
	String type(Object v, String what) {
		if (v instanceof Class<?>) return "java/lang/Class"; var n = v.getClass().descriptorString().replaceAll("Ltjdk/((?:\\w+/)*)T", "L$1");
		var c = n.startsWith("[") ? n : n.substring(1, n.length() - 1); if (c.startsWith("[") || c.equals(World.STRING) || World.BOXES.contains(c)) return c;
		for (var k = c; k != null; k = w.superOf(k)) if (w.get(k) == null || !w.user.contains(k) && !w.ours.contains(k) && !Set.of(World.OBJECT, World.RECORD).contains(k) || w.supers(k).contains(World.THROWABLE)) throw new Refusal(Rule.START, what, "it holds an object of " + World.dotted(k));
		return c;
	}

	String object(Object v, String what) {
		if (v == null) return "null"; if (v instanceof String s) return data.text(s); var known = names.get(v); if (known != null) return known;
		if (v instanceof Class<?> k) return described(k.descriptorString().startsWith("L") ? k.getName().replace('.', '/') : k.descriptorString());
		var c = type(v, what); w.make(c); var small = small(v, c); if (small != null) { names.put(v, small); return small; }
		var n = "@o" + names.size(); names.put(v, n); data.globals.put(n, ""); var parts = new ArrayList<Part>(); parts.add(new Part("i32", w.id(c)));
		var still = c.startsWith("[") ? array(v, c, parts, what) : fields(v, c, parts, what);
		data.globals.put(n, (still ? "internal constant " : "internal global ") + Data.text(parts)); return n;
	}
	/** Looks at everything an object holds, and refuses what cannot become data. */
	void possible(Object v, String what, Set<Object> seen) {
		if (v == null || v instanceof String || v instanceof Class<?> || !seen.add(v)) return; var c = type(v, what); if (World.BOXES.contains(c)) return;
		if (c.startsWith("[")) { if (Data.stored(c) == null) for (var e : (Object[]) v) possible(e, what, seen); return; }
		for (var f : layout.of(c).entrySet()) if (f.getValue().type().cls != null && !f.getKey().startsWith(World.ENUM + ".")) { if (w.kind(f.getValue().type()) == Kind.POINTER) throw new Refusal(Rule.POINTER, what); possible(data.read(v, f.getKey(), what), what, seen); }
	}
	/** Whether the program never changes it. */
	private boolean array(Object v, String c, List<Part> parts, String what) {
		var n = Array.getLength(v); var stored = Data.stored(c); parts.add(new Part("i32", n));
		if (stored != null) parts.add(new Part("[" + n + " x " + stored + "]", IntStream.range(0, n).mapToObj(i -> stored + " " + Data.literal(Array.get(v, i))).collect(Collectors.joining(", ", "[", "]"))));
		else for (int i = 0; i < n; i++) { var e = Array.get(v, i); if (e != null) flows.add(c + "[]", Set.of(type(e, what))); parts.add(new Part("ptr", object(e, what))); }
		return flows.get(c + Heaped.STORED).isEmpty();
	}
	private boolean fields(Object v, String c, List<Part> parts, String what) {
		var at = 4; var still = true;
		for (var f : layout.of(c).entrySet()) {
			var p = f.getValue(); var dot = f.getKey().lastIndexOf('.'); var k = f.getKey().substring(0, dot); var name = f.getKey().substring(dot + 1);
			if (p.at() > at) parts.add(Data.gap(p.at() - at)); at = p.at() + p.size(); still &= w.fields(k).anyMatch(x -> x.fieldName().equalsString(name) && x.flags().has(AccessFlag.FINAL));
			var e = k.equals(World.ENUM) ? name.equals("name") ? ((Enum<?>) v).name() : (Object) ((Enum<?>) v).ordinal() : World.BOXES.contains(k) ? v : data.read(v, f.getKey(), what);
			if (p.type().cls != null && e != null) flows.add(f.getKey(), Set.of(type(e, what))); if (w.kind(p.type()) == Kind.POINTER) throw new Refusal(Rule.POINTER, what);
			parts.add(new Part(p.type().ll, p.type().cls == null ? Data.literal(e) : object(e, what)));
		}
		var size = layout.size(c); if (size > at) parts.add(Data.gap(size - at)); return still;
	}

	/** The boxes of small numbers, which Java promises to be one object each. */
	private String small(Object v, String c) {
		if (!World.BOXES.contains(c) || v instanceof Float || v instanceof Double) return null; if (v instanceof Boolean b) return small(c, b ? 1 : 0);
		var n = v instanceof Character ch ? ch : ((Number) v).longValue();
		var i = v instanceof Character ? n : n + 128; return i < 0 || i >= count(c) ? null : small(c, (int) i);
	}
	private String small(String c, int i) { return "getelementptr (i8, ptr " + table(c) + ", i64 " + (long) i * layout.size(c) + ")"; }
	static int count(String c) { return switch (c) { case "java/lang/Boolean" -> 2; case World.CHARACTER -> 128; default -> 256; }; }
	/** All of them in a row. */
	String table(String c) {
		w.make(c); var n = "@\"" + c + "#small\""; var p = layout.place(c, "value"); var first = count(c) == 256 ? -128 : 0; var size = layout.size(c);
		data.globals.put(n, "internal constant " + Data.text(IntStream.range(0, count(c)).boxed().flatMap(i -> {
			var r = new ArrayList<>(List.of(new Part("i32", w.id(c)))); if (p.at() > 4) r.add(Data.gap(p.at() - 4)); r.add(new Part(p.type().ll, i + first));
			if (size > p.at() + p.size()) r.add(Data.gap(size - p.at() - p.size())); return r.stream();
		}).toList())); return n;
	}
	/** What stands for a class in the program: its names. */
	String described(String c) {
		var t = "java/lang/Class"; w.make(t); var n = "@\"" + c + "#class\""; if (data.globals.containsKey(n)) return n;
		var full = World.dotted(c); var simple = c.startsWith("[") ? World.desc(c).displayName().replaceAll(".*\\$\\d*", "") : w.simple(c);
		var v = new LinkedHashMap<String, String>(); v.put("name", full); v.put("simple", simple); var parts = new ArrayList<Part>(); parts.add(new Part("i32", w.id(t))); var at = 4;
		for (var f : layout.of(t).entrySet()) { var p = f.getValue(); if (p.at() > at) parts.add(Data.gap(p.at() - at)); at = p.at() + p.size(); flows.add(f.getKey(), Set.of(World.STRING)); parts.add(new Part("ptr", data.text(v.get(f.getKey().substring(f.getKey().lastIndexOf('.') + 1)).intern()))); }
		data.globals.put(n, "internal constant " + Data.text(parts)); return n;
	}
	/** The descriptions of these classes by their number. */
	String described(Set<String> can) {
		var all = new TreeMap<Integer, String>(); can.forEach(c -> all.put(w.id(c), described(c))); var last = all.isEmpty() ? 0 : all.lastKey();
		return data.global(IntStream.rangeClosed(0, last).mapToObj(i -> new Part("ptr", all.getOrDefault(i, "null"))).toList());
	}
}
