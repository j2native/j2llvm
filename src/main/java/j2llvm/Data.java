package j2llvm;

import module java.base;

/** Fixed data of the program: enum constants, 'static final' objects and tables, as LLVM constants. */
final class Data {
	private static final String SAME = "internal unnamed_addr constant ";          // whoever has the same content may share the place
	final World w; final Layout layout; final Flows flows; final Statics statics; final Map<String, String> globals = new LinkedHashMap<>();
	private final Map<String, String> names = new HashMap<>(); private final Map<String, String> made = new IdentityHashMap<>();
	void clear() { globals.clear(); names.clear(); made.clear(); }

	Data(World w, Layout layout, Flows flows) { this.w = w; this.layout = layout; this.flows = flows; statics = new Statics(w); }

	static String text(List<Part> parts) { return parts.stream().map(Part::type).collect(Collectors.joining(", ", "<{ ", " }>")) + parts.stream().map(p -> p.type() + " " + p.value()).collect(Collectors.joining(", ", " <{ ", " }>")); }
	String global(List<Part> parts) {
		var text = text(parts);
		return names.computeIfAbsent(SAME + text, this::global);
	}
	private String global(String what) { var n = "@d" + globals.size(); globals.put(n, what); return n; }
	/** A string as fixed data. Two names for one string are one place, as == would tell; so one that was worked out while compiling stays apart from an equal literal. */
	String text(String s) {
		if (s == null) return "null"; w.make(World.STRING);
		var chars = s.chars().mapToObj(c -> "i16 " + c).collect(Collectors.joining(", ", "[", "]"));
		var all = "internal constant <{ i32, i32, [" + s.length() + " x i16] }> <{ i32 " + w.id(World.STRING) + ", i32 " + s.length() + ", [" + s.length() + " x i16] " + chars + " }>";
		return s == s.intern() ? names.computeIfAbsent(all, this::global) : made.computeIfAbsent(s, _ -> global(all));
	}

	/** A pointer to the object, with everything in it. */
	String object(Object o, String what) { return global(body(o, layout.room(classes(o, what)), what)); }
	/** The class of an object; on the way, what its fields hold is made known. */
	Set<String> classes(Object o, String what) {
		var c = classOf(o, what); if (o instanceof Enum<?> || World.BOXES.contains(c)) return Set.of(c);
		for (var k = c; k != null; k = w.superOf(k)) for (var f : w.fields(k).toList()) if (w.kind(World.name(f.fieldTypeSymbol())) == Kind.VALUE) {
			var key = k + "." + f.fieldName().stringValue(); flows.add(key, classes(read(o, key, what), World.dotted(key)));
		}
		return Set.of(c);
	}

	private String classOf(Object o, String what) {
		if (o == null) throw new Refusal(Rule.NULL, what + " is null after the start-up code has run");
		var c = o.getClass().getName().replace('.', '/');
		if (!w.user.contains(c) && !World.BOXES.contains(c))
			throw new Refusal(Rule.START, what, "it holds an object of " + o.getClass().getName().replaceAll("[$]+Lambda.*", "'s own lambda"));
		if (w.changing(c)) throw new Refusal(Rule.SHARED, World.dotted(c), "kept in " + what);
		w.make(c); return c;
	}

	private List<Part> body(Object o, int room, String what) {
		var c = classOf(o, what); var parts = new ArrayList<Part>(); parts.add(new Part("i32", w.id(c))); var at = 4;
		if (o instanceof Enum<?> e) { parts.add(new Part("i32", e.ordinal())); at = 8; }
		else for (var f : layout.of(c).entrySet()) {
			var p = f.getValue(); if (p.at() > at) parts.add(gap(p.at() - at)); at = p.at() + p.size();
			var v = World.BOXES.contains(c) ? o : read(o, f.getKey(), what);
			parts.addAll(held(v, p, what + "." + f.getKey().substring(f.getKey().lastIndexOf('.') + 1)));
		}
		if (room > at) parts.add(gap(room - at));
		return parts;
	}
	private List<Part> held(Object v, Place p, String what) {
		return switch (w.kind(p.type())) {
			case NUMBER -> List.of(new Part(p.type().ll, literal(v)));
			case VALUE -> body(v, p.size(), what);
			case TABLE -> List.of(new Part("ptr", table(v, p.type().cls, what)));
			case TEXT -> List.of(new Part("ptr", text((String) v)));
			case POINTER -> throw new Refusal(Rule.POINTER, what); default -> throw new Refusal(Rule.STRING, what);
		};
	}
	static Part gap(int n) { return new Part("[" + n + " x i8]", "zeroinitializer"); }
	Object read(Object o, String key, String what) {
		var dot = key.lastIndexOf('.');
		try {
			var f = Class.forName(w.real(key.substring(0, dot)), false, o.getClass().getClassLoader()).getDeclaredField(key.substring(dot + 1));
			f.setAccessible(true);
			return f.get(o);
		}
		catch (ReflectiveOperationException e) { throw new Refusal(Rule.START, what, e.toString()); }
	}

	static String literal(Object v) {
		return switch (v) {
			case Float f -> "0x%016X".formatted(Double.doubleToRawLongBits(f)); case Double d -> "0x%016X".formatted(Double.doubleToRawLongBits(d));
			case Boolean b -> b ? "1" : "0"; case Character c -> String.valueOf((int) c); default -> v.toString();
		};
	}
	/** The LLVM type of an array element in memory. */
	static String stored(String array) {
		return switch (array.charAt(1)) {
			case 'Z', 'B' -> "i8"; case 'S', 'C' -> "i16"; case 'I' -> "i32"; case 'J' -> "i64"; case 'F' -> "float"; case 'D' -> "double"; default -> null;
		};
	}

	static final String ELEMENTS = "the elements of every table";
	/** The classes in a table. All tables of objects use the same room for an element, so any of them can be read the same way. */
	Set<String> elements(Object array, String what) {
		var all = new TreeSet<String>(); if (array instanceof String[]) return Set.of(World.STRING);
		if (stored(array.getClass().descriptorString()) == null)
			for (int i = 0; i < Array.getLength(array); i++) all.addAll(classes(Array.get(array, i), what + "[" + i + "]"));
		flows.add(ELEMENTS, all);
		return all;
	}

	/** A table that never changes: its length, then its elements. */
	String table(Object array, String type, String what) {
		if (array == null) throw new Refusal(Rule.NULL, what + " is null after the start-up code has run");
		var n = Array.getLength(array); var store = stored(type); var parts = new ArrayList<>(List.of(new Part("i32", n), new Part("i32", 0)));
		if (store != null) {
			parts.add(new Part("[" + n + " x " + store + "]", IntStream.range(0, n).mapToObj(i -> store + " " + literal(Array.get(array, i))).collect(Collectors.joining(", ", "[", "]"))));
			return global(parts);
		}
		if (array instanceof String[] all) { for (var s : all) parts.add(new Part("ptr", text(s))); return global(parts); }
		var c = World.name(ClassDesc.ofDescriptor(type.substring(1))); if (w.kind(c) != Kind.VALUE) throw new Refusal(Rule.UNSUPPORTED, "a table of " + World.dotted(type));
		elements(array, what); var size = layout.room(flows.get(ELEMENTS)); for (int i = 0; i < n; i++) parts.addAll(body(Array.get(array, i), size, what + "[" + i + "]"));
		return global(parts);
	}

	/** Makes known what a field of an enum's constants holds. */
	void column(String key, Object[] all) {
		for (var o : all) if (has(o, key)) {
			var v = read(o, key, World.dotted(key));
			flows.add(key, v == null || v instanceof String ? Set.of(World.STRING) : v.getClass().isArray() ? elements(v, World.dotted(key)) : classes(v, World.dotted(key)));
		}
	}
	private boolean has(Object o, String key) { return w.supers(o.getClass().getName().replace('.', '/')).contains(key.substring(0, key.lastIndexOf('.'))); }

	/** The names of an enum's constants, as a table without a length. */
	String names(Object[] all) { return global(Arrays.stream(all).map(o -> new Part("ptr", text(((Enum<?>) o).name()))).toList()); }

	/** One field of every constant of an enum, as a table without a length. */
	String column(String key, Place p, Object[] all) {
		var rows = new ArrayList<Part>();
		for (var o : all) if (has(o, key)) rows.addAll(held(read(o, key, World.dotted(key)), p, World.dotted(key))); else rows.add(gap(p.size()));
		return global(rows);
	}
}
