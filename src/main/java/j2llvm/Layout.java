package j2llvm;

import module java.base;

/** An object is its class number (4 bytes) and its fields, the parent's first. An object held by another lies inside it, whole. */
final class Layout {
	final World w; final Map<String, Map<String, Place>> places = new HashMap<>(); final Map<String, Integer> sizes = new HashMap<>(); final Set<String> open = new LinkedHashSet<>(); int made;

	Layout(World w) { this.w = w; }

	/** The fields of a class by "declaring class.name". An enum object holds only its place in the list of constants; its other fields are fixed tables. */
	Map<String, Place> of(String c) {
		if (made != w.made.size()) { places.clear(); sizes.clear(); made = w.made.size(); }
		var known = places.get(c); if (known != null) return known;
		var r = new LinkedHashMap<String, Place>(); open.add(c);
		try {
			if (w.isEnum(c)) r.put(World.ENUM + ".ordinal", new Place(4, 4, Ty.I32));
			else for (var k : parents(c)) for (var f : w.fields(k).toList()) {
				var t = type(f.fieldTypeSymbol(), c, f.fieldName().stringValue()); int size = w.kind(t) == Kind.VALUE ? t.size : t.ll.equals("ptr") || t.wide() ? 8 : 4;
				var at = end(r); at = (at + Math.min(size, 8) - 1) / Math.min(size, 8) * Math.min(size, 8); r.put(k + "." + f.fieldName().stringValue(), new Place(at, size, t));
			}
		} finally { open.remove(c); }
		places.put(c, r); return r;
	}
	private static int end(Map<String, Place> r) { return r.isEmpty() ? 4 : ((SequencedMap<String, Place>) r).lastEntry().getValue().at() + ((SequencedMap<String, Place>) r).lastEntry().getValue().size(); }
	private List<String> parents(String c) { var r = new ArrayList<String>(); for (var k = c; k != null; k = w.superOf(k)) r.addFirst(k); return r; }

	private Ty type(ClassDesc d, String holder, String field) {
		var c = World.name(d);
		if (w.kind(c) == Kind.VALUE) for (var k : w.concrete(c)) if (open.contains(k)) throw c.startsWith("java/") ? new Refusal(Rule.OPEN_TYPE, World.dotted(holder) + "." + field, World.dotted(c), World.dotted(k)) : new Refusal(Rule.ITSELF, World.dotted(k), World.dotted(k));
		return of(d);
	}

	/** The type of a field, parameter or result. */
	Ty of(ClassDesc d) {
		if (d.isPrimitive()) return switch (TypeKind.from(d)) { case LONG -> Ty.I64; case FLOAT -> Ty.F32; case DOUBLE -> Ty.F64; case VOID -> null; default -> Ty.I32; };
		return ref(World.name(d));
	}
	Ty ref(String c) { return new Ty(c, w.kind(c) == Kind.VALUE ? size(c) : 0); }

	/** Room for any object that can be known as a c. */
	int size(String c) {
		if (made != w.made.size()) { places.clear(); sizes.clear(); made = w.made.size(); }
		var known = sizes.get(c); if (known != null) return known;
		var r = w.concrete(c).stream().mapToInt(k -> (end(of(k)) + 7) / 8 * 8).max().orElse(8);
		sizes.put(c, r); return r;
	}

	Place place(String c, String field) {
		for (var k = c; k != null; k = w.superOf(k)) { var p = of(c).get(k + "." + field); if (p != null) return p; }
		return null;
	}
}
