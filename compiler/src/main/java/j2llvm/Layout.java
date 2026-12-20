package j2llvm;

import module java.base;

/** An object is its class number (4 bytes) and its fields, the parent's first. An object held by another lies inside it, whole. */
final class Layout {
	final World w;
	final Flows flows;
	private final Map<String, SequencedMap<String, Place>> places = new HashMap<>();
	private final Set<String> open = new LinkedHashSet<>();
	private int version;

	Layout(World w, Flows flows) { this.w = w; this.flows = flows; }

	/** The fields of a class by "declaring class.name". An enum object holds only its place in the list of constants; its other fields are fixed tables. */
	SequencedMap<String, Place> of(String c) {
		if (version != flows.version && !w.heap) { places.clear(); version = flows.version; }
		var known = places.get(c); if (known != null) return known;
		var r = new LinkedHashMap<String, Place>();
		if (!open.add(c))
			throw new Refusal(Rule.ITSELF, w.title(c), Stream.concat(open.stream().dropWhile(k -> !k.equals(c)), Stream.of(c)).map(w::title).collect(Collectors.joining(" holds ")));
		try {
			if (w.heap) for (var k : parents(c)) tight(k, r);
			else if (w.isEnum(c)) r.put(World.ENUM + ".ordinal", new Place(4, 4, Ty.I32));
			else for (var k : parents(c)) for (var f : w.fields(k).toList()) {
				var name = k + "." + f.fieldName().stringValue(); var t = of(f.fieldTypeSymbol(), name); int size = width(t), step = Math.min(size, 8);
				r.put(name, new Place((end(r) + step - 1) / step * step, size, t));
			}
		} finally { open.remove(c); }
		places.put(c, r); return r;
	}
	/** The fields of one class on the heap, ordered so that no room is lost: a small one first when the last place ended in the middle of eight bytes. */
	private void tight(String k, SequencedMap<String, Place> r) {
		var small = new ArrayList<FieldModel>(); var wide = new ArrayList<FieldModel>(); w.fields(k).forEach(f -> (width(of(f.fieldTypeSymbol(), "")) == 4 ? small : wide).add(f));
		if (end(r) % 8 != 0 && !small.isEmpty()) wide.addFirst(small.removeFirst()); wide.addAll(small);
		for (var f : wide) { var name = k + "." + f.fieldName().stringValue(); var t = of(f.fieldTypeSymbol(), name); var size = width(t); r.put(name, new Place((end(r) + size - 1) / size * size, size, t)); }
	}
	/** The bytes an object of this class takes on the heap. */
	int size(String c) { return (end(of(c)) + 7) / 8 * 8; }
	/** What lies at a place, with the classes known by now: on the heap the places themselves never change. */
	Ty held(String field, Place p) { return w.heap && p.type().cls != null ? ref(p.type().cls, flows.get(field)) : p.type(); }
	private static int end(SequencedMap<String, Place> r) { return r.isEmpty() ? 4 : r.lastEntry().getValue().at() + r.lastEntry().getValue().size(); }
	private List<String> parents(String c) { var r = new ArrayList<String>(); for (var k = c; k != null; k = w.superOf(k)) r.addFirst(k); return r; }
	int width(Ty t) { return w.kind(t) == Kind.VALUE ? t.size : t.ll.equals("ptr") || t.wide() ? 8 : 4; }

	/** The type of a field, parameter or result, with the classes that reach this place. */
	Ty of(ClassDesc d, String place) {
		if (d.isPrimitive()) return switch (TypeKind.from(d)) { case LONG -> Ty.I64; case FLOAT -> Ty.F32; case DOUBLE -> Ty.F64; case VOID -> null; default -> Ty.I32; };
		return ref(World.name(d), flows.get(place));
	}
	Ty ref(String c, Set<String> can) { return new Ty(c, can, w.kind(c) == Kind.VALUE ? room(can) : 0); }
	/** The bytes that hold any object of these classes. */
	int room(Set<String> can) { var r = 8; for (var k : can) r = Math.max(r, (end(of(k)) + 7) / 8 * 8); return r; }

	Place place(String c, String field) { for (var k = c; k != null; k = w.superOf(k)) { var p = of(c).get(k + "." + field); if (p != null) return p; } return null; }
	/** The class that declares a field, seen from class c. */
	String holder(String c, String field) {
		for (var k = c; k != null; k = w.superOf(k)) if (w.fields(k).anyMatch(f -> f.fieldName().equalsString(field))) return k; return c;
	}
}
