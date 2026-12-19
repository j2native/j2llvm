package j2llvm;

import module java.base;

/** Objects without a heap: an object is a class number and its fields; a type test compares class numbers, for the whole world is known. */
abstract class Values extends Heaped {
	final Map<Label, Ty> sites = new HashMap<>();

	Values(Compiler c, Method m) { super(c, m); }


	void make(String k, List<Label> here) {
		if (w.function(k)) throw new Refusal(Rule.FUNCTION, World.dotted(k), "it is made here, and such an object would point at no function");
		if (w.heap) { var t = create(k); here.forEach(l -> sites.put(l, t)); return; }
		if (w.kind(k) == Kind.THROWN) { push(new Ty(k, Set.of(k), 0).site(++tmp), "null"); return; }
		if (!w.user.contains(k) && !k.contains("$$L")) throw new Refusal(Rule.LIBRARY, World.dotted(k));
		c.data.statics.ready(k, World.dotted(k)); w.make(k); var t = c.layout.ref(k, Set.of(k)).site(++tmp); var size = t.size; var b = fresh(size);
		if (w.changing(k)) {
			c.declare("llvm.memset.p0.i64", "void", "ptr, i8, i64, i1"); ln("call void @llvm.memset.p0.i64(ptr align 8 " + b + ", i8 0, i64 " + size + ", i1 false)");
		}
		ln("store i32 " + w.id(k) + ", ptr " + b); here.forEach(l -> sites.put(l, t)); push(t, b);
	}
	/** After the constructor: the other copies of the reference now hold a finished object. Only one that has no twin may be moved. */
	void made(int site, String text) {
		var n = stack.stream().filter(t -> t.site == site).count();
		stack.replaceAll(t -> t.site == site ? (text == null ? t : t.text(text)).fresh(w.heap || n == 1) : t);
	}

	void field(FieldInstruction f) {
		var owner = f.owner().asInternalName(); var name = f.name().stringValue(); var type = f.typeSymbol(); if (w.heap) { onHeap(f.opcode(), owner, name, type); return; }
		switch (f.opcode()) {
			case GETSTATIC -> constant(owner, name, type);
			case PUTSTATIC -> throw new Refusal(Rule.STATIC, World.dotted(owner) + "." + name);
			case GETFIELD -> {
				var o = pop();
				if (w.isEnum(owner) && !owner.equals(World.ENUM)) column(o, owner, name, type); else get(o, owner, c.layout.place(owner, name), World.dotted(owner) + "." + name);
			}
			default -> {
				if (w.isEnum(owner)) throw new Refusal(Rule.STATIC, World.dotted(owner) + "." + name);
				var v = pop();
				var o = pop();
				flows(c.layout.holder(owner, name) + "." + name, v.t());
				var p = c.layout.place(owner, name);
				var place = at(o.v(), p.at());
				fits(v.t(), p.type().cls, "field " + name);
				switch (w.kind(p.type())) {
					case VALUE -> {
						if (changing(v.t()) && !(v.t().fresh && isFinal(owner, name)))
							throw shared(v.t(), "kept in field " + name + (v.t().fresh ? ", which is not final" : ""));
						copy(place, v.v(), v.t().size);
					}
					case THROWN -> throw new Refusal(Rule.STRING, "field " + name);
					default -> ln("store " + p.type().ll + " " + v.v() + ", ptr " + place);
				}
			}
		}
	}
	private void onHeap(Opcode op, String owner, String name, ClassDesc type) {
		if (op == Opcode.GETSTATIC || op == Opcode.PUTSTATIC) { fixed(op, owner, name, type); return; }
		var v = op == Opcode.PUTFIELD ? pop() : null; var o = pop();
		if (w.kind(o.t()) == Kind.NULL) { if (v == null) never(o, type.isPrimitive() ? c.layout.of(type, "") : null); else sure(o); return; }
		var p = c.layout.place(owner, name); if (p == null) throw new Refusal(Rule.TJDK, World.dotted(owner) + "." + name); sure(o); var place = at(o.v(), p.at());
		if (v == null) { push(c.layout.held(c.layout.holder(owner, name) + "." + name, p), let("load " + p.type().ll + ", ptr " + place)); return; }
		if (v.t().cls != null) { fits(v.t(), World.name(type), "field " + name); flows(c.layout.holder(owner, name) + "." + name, v.t()); }
		ln("store " + p.type().ll + " " + v.v() + ", ptr " + place);
	}
	private boolean isFinal(String c, String field) {
		for (var k = c; k != null; k = w.superOf(k)) for (var f : w.fields(k).toList()) if (f.fieldName().equalsString(field)) return f.flags().has(AccessFlag.FINAL);
		return false;
	}

	private void get(Val o, String owner, Place p, String what) {
		var place = at(o.v(), p.at()); var t = p.type();
		if (w.kind(t) == Kind.THROWN) throw new Refusal(Rule.STRING, what);
		if (!object(t)) { push(t, let("load " + t.ll + ", ptr " + place)); return; }
		if (w.changing(owner)) need(let("icmp ne i32 " + classOf(place) + ", 0"), "java.lang.NullPointerException: " + what + " is used before it is set");
		if (w.changing(owner) && !changing(t)) { var b = fresh(t.size); copy(b, place, t.size); push(t, b); } else push(t.from(changing(t) ? Ty.UNKNOWN : o.t().from == Ty.THIS ? Ty.TEMP : o.t().from), place);
	}
	/** A field of an enum constant: a row of a fixed table. */
	private void column(Val o, String owner, String name, ClassDesc type) {
		var key = c.layout.holder(owner, name) + "." + name;
		var all = c.constants(w.enumOf(owner));
		if (w.kind(World.name(type)) == Kind.VALUE || w.kind(World.name(type)) == Kind.TABLE) c.data.column(key, all);
		var t = c.layout.of(type, key); var size = c.layout.width(t); var table = c.data.column(key, new Place(0, size, t), all);
		var row = at(table, let("mul i64 " + let("zext i32 " + ordinal(o.v()) + " to i64") + ", " + size)); push(t, object(t) ? row : let("load " + t.ll + ", ptr " + row));
	}
	String ordinal(String o) { return let("load i32, ptr " + at(o, w.heap ? c.layout.place(World.ENUM, "ordinal").at() : 4)); }

	private void constant(String owner, String name, ClassDesc type) {
		var what = World.dotted(owner) + "." + name;
		if (name.equals("$assertionsDisabled")) { push(Ty.I32, "1"); return; }
		var f = w.get(owner) == null ? null : w.supers(owner).stream().map(w::get).filter(java.util.Objects::nonNull).flatMap(k -> k.fields().stream()).filter(x -> x.fieldName().equalsString(name)).findFirst().orElse(null);
		if (f == null || !w.user.contains(owner) && !w.ours.contains(owner) && !World.BOXES.contains(owner)) throw new Refusal(Rule.LIBRARY, what);
		if (!f.flags().has(AccessFlag.FINAL)) throw new Refusal(Rule.STATIC, what);
		var t = c.layout.of(type, what); if (w.kind(t) == Kind.POINTER) throw new Refusal(Rule.START, what, "an Address is known only when the program runs");
		if (w.isEnum(owner) && type.equals(World.desc(owner))) c.constants(owner);
		var v = c.data.statics.get(w.supers(owner).stream().filter(k -> w.get(k).fields().contains(f)).findFirst().orElse(owner), name);
		switch (w.kind(t)) {
			case NUMBER -> push(t, Data.literal(v));
			case TEXT -> push(t.text((String) v), c.data.text((String) v));
			case TABLE -> { var d = c.data.table(v, t.cls, what); push(c.layout.ref(t.cls, c.data.elements(v, what)), d); }
			default -> { var d = c.data.object(v, what); push(c.layout.ref(t.cls, c.data.classes(v, what)), d); }
		}
	}

	/** Whether an object known as a 'known' is a 'wanted': "true", "false", or a test of its class number. */
	String is(Val o, String wanted) {
		var can = o.t().can; var yes = can.stream().filter(k -> w.supers(k).contains(wanted)).toList();
		return yes.size() == can.size() ? "true" : yes.isEmpty() ? "false" : one(o, yes);
	}
	/** The same for a reference that may be null, which is no object of any class. */
	String some(Val o, String wanted) { return w.kind(o.t()) == Kind.NULL || o.t().can.isEmpty() ? "false" : o.t().fresh ? is(o, wanted) : when(let("icmp ne ptr " + o.v() + ", null"), () -> is(o, wanted)); }
	void cast(String to) {
		var t = stack.getLast(); var k = w.kind(t); var b = w.kind(to);
		if (k == Kind.OBJECT && b == k) {
			var can = t.can.stream().filter(x -> w.supers(x).contains(to)).collect(Collectors.toCollection(TreeSet::new));
			if (can.size() == t.can.size()) { stack.set(stack.size() - 1, t.as(to, t.can)); return; }
			var v = pop(); need(let("or i1 " + let("icmp eq ptr " + v.v() + ", null") + ", " + some(v, to)), "java.lang.ClassCastException: not a " + World.dotted(to));
			push(t.as(to, can), v.v()); return;
		}
		if (k != Kind.VALUE || b != Kind.VALUE) { if (k != Kind.NULL && k != b) fits(t, to, "cast to " + World.dotted(to)); return; }
		if (w.supers(t.cls).contains(to)) return;
		var v = pop();
		need(is(v, to), "java.lang.ClassCastException: not a " + World.dotted(to));
		push(t.as(to, t.can.stream().filter(x -> w.supers(x).contains(to)).collect(Collectors.toCollection(TreeSet::new))), v.v());
	}
	void test(String to) {
		var v = pop(); if (w.kind(v.t()) == Kind.NULL) { push(Ty.I32, "0"); return; }
		if (w.heap && w.kind(v.t()) == Kind.OBJECT) { push(Ty.I32, let("zext i1 " + some(v, to) + " to i32")); return; }
		if (w.kind(v.t()) == Kind.TEXT) { push(Ty.I32, w.supers(World.STRING).contains(to) ? let("zext i1 " + let("icmp ne ptr " + v.v() + ", null") + " to i32") : "0"); return; }
		if (!object(v.t())) throw new Refusal(Rule.UNSUPPORTED, "instanceof on this kind of reference"); push(Ty.I32, let("zext i1 " + is(v, to) + " to i32"));
	}

	/** == between references: fine for an Address and for enum constants; for any other object it would ask for an identity it does not have. */
	String same(Val a, Val b) {
		var x = w.kind(a.t()); var y = w.kind(b.t());
		if (x == Kind.NULL && y == Kind.VALUE || y == Kind.NULL && x == Kind.VALUE) return "false";
		if (w.heap && x != Kind.POINTER && y != Kind.POINTER) return let("icmp eq ptr " + a.v() + ", " + b.v());
		if (x != Kind.VALUE || y != Kind.VALUE) {
			if ((x == Kind.POINTER && y == x || World.ADDRESS.equals(a.t().cls) || World.ADDRESS.equals(b.t().cls)) && w.strict(m.owner())) throw new Refusal(Rule.POINTER, "== between addresses");
			if (x == Kind.TABLE && y == x) throw new Refusal(Rule.IDENTITY, "== between arrays"); return let("icmp eq ptr " + a.v() + ", " + b.v());
		}
		if (!constants(a.t()) && !constants(b.t())) throw new Refusal(Rule.IDENTITY, "== between two objects of " + World.dotted(a.t().cls));
		var kind = let("icmp eq i32 " + classOf(a.v()) + ", " + classOf(b.v()));
		return let("select i1 " + kind + ", i1 " + let("icmp eq i32 " + ordinal(a.v()) + ", " + ordinal(b.v())) + ", i1 false");
	}

	private boolean constants(Ty t) { return t.can.stream().allMatch(w::isEnum); }

	void element(ArrayLoadInstruction l) {
		if (w.heap) { read(l.typeKind()); return; }
		var i = num(); var a = pop(); if (w.kind(a.t()) != Kind.TABLE) throw new Refusal(Rule.NULL, "as an array");
		exists(a.v()); need(let("icmp ult i32 " + i + ", " + let("load i32, ptr " + a.v())), "java.lang.ArrayIndexOutOfBoundsException");
		var store = Data.stored(a.t().cls); var n = let("zext i32 " + i + " to i64");
		if (a.t().cls.equals("[Ljava/lang/String;")) { push(c.layout.ref(World.STRING, Set.of(World.STRING)), let("load ptr, ptr " + at(a.v(), let("add i64 8, " + let("mul i64 " + n + ", 8"))))); return; }
		if (store == null) {
			var room = c.layout.room(c.flows.get(Data.ELEMENTS));
			push(c.layout.ref(World.name(ClassDesc.ofDescriptor(a.t().cls.substring(1))), a.t().can), at(a.v(), let("add i64 8, " + let("mul i64 " + n + ", " + room))));
			return;
		}
		var v = let("load " + store + ", ptr " + let("getelementptr inbounds " + store + ", ptr " + at(a.v(), 8) + ", i64 " + n)); var t = of(l.typeKind());
		push(t, store.equals(t.ll) ? v : let((l.typeKind() == TypeKind.CHAR ? "zext " : "sext ") + store + " " + v + " to i32"));
	}
}
