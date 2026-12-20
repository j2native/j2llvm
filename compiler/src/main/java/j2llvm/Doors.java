package j2llvm;

import module java.base;

/** Where C comes in: exported methods, methods that C calls back, and the start of a program. */
final class Doors {
	static final String EXPORT = "j2n/Export";
	final Compiler c;
	final World w;
	private final Set<String> inner;          // the only names wanted, or null for all
	final Map<String, Method> exports = new LinkedHashMap<>(); private final Map<String, Method> callbacks = new LinkedHashMap<>();

	final Set<String> foreign = new HashSet<>();          // classes of a library of Java: what they export is not for this result
	Doors(Compiler c, Set<String> inner) { this.c = c; w = c.w; this.inner = inner; }

	/** Makes the exported method that calls a class's main, with the command line when it asks for one, and ends with code 0. */
	String main(String dotted) {
		var k = dotted.replace('.', '/'); var full = w.resolve(k, "main([Ljava/lang/String;)V"); var plain = full != null && full.is(AccessFlag.STATIC) ? null : w.resolve(k, "main()V");
		if (full == null && plain == null || plain != null && !plain.is(AccessFlag.STATIC)) throw new IllegalArgumentException(dotted + " has no static void main(String[])");
		if (!w.heap) throw new IllegalArgumentException("--main needs --heap");
		var name = "j2n_start"; var self = ClassDesc.of("j2llvm.rt.Start"); var all = ClassDesc.of("java.lang.String").arrayType();
		w.user.add(w.add(ClassFile.of().build(self, b -> b.withMethod("start", ConstantDescs.MTD_void, ClassFile.ACC_STATIC, x -> x
			.with(java.lang.classfile.attribute.RuntimeVisibleAnnotationsAttribute.of(java.lang.classfile.Annotation.of(ClassDesc.ofInternalName(EXPORT), AnnotationElement.ofString("name", name))))
			.withCode(code -> {
				if (plain == null) code.invokestatic(ClassDesc.of("j2llvm.rt.Sys"), "arguments", MethodTypeDesc.of(all)).invokestatic(ClassDesc.ofInternalName(k), "main", MethodTypeDesc.of(ConstantDescs.CD_void, all));
				else code.invokestatic(ClassDesc.ofInternalName(k), "main", ConstantDescs.MTD_void);
				code.iconst_0().invokestatic(ClassDesc.of("j2llvm.rt.Sys"), "exit", MethodTypeDesc.of(ConstantDescs.CD_void, ConstantDescs.CD_int)).return_();
			})))));
		return name;
	}

	private Method uncaught() { return w.resolve(Heaped.RAISE, "uncaught(Ljava/lang/Throwable;)V"); }
	/** What can come out of these methods is for nobody: C does not know exceptions. */
	void unheard() {
		for (var m : Stream.concat(exports.values().stream(), List.copyOf(callbacks.values()).stream()).toList()) if (Raising.fails(c, m)) { var u = uncaught(); c.need(u, null); c.flows.add(u.key() + "#0", c.flows.get(m.key() + "#x")); }
	}
	String text(String how) {
		var r = new StringBuilder(); exports.forEach((name, m) -> r.append(export(name, m, how)));
		callbacks.forEach((key, m) -> r.append(export(key + "#called", m, "internal "))); return r.toString();
	}

	/** The method a program starts at: whether it gives an exit code, and whether it takes the command line, as C's main does on Linux. */
	record Entry(String name, boolean gives, boolean takes) { }
	Entry entry(String entry) {
		var m = exports.get(entry); if (m == null) throw new IllegalArgumentException("no method is exported as " + entry); var r = m.desc().returnType();
		var takes = !c.target.windows() && m.desc().parameterList().equals(List.of(ConstantDescs.CD_int, ClassDesc.ofInternalName(World.ADDRESS)));
		if (m.desc().parameterCount() > 0 && !takes || !r.equals(ConstantDescs.CD_void) && !r.equals(ConstantDescs.CD_int)) throw new IllegalArgumentException(World.dotted(m.owner()) + "." + m.name() + " cannot start a program: it must take nothing (on Linux and macOS also an int and an Address, as C's main does) and give an int or nothing");
		return new Entry(entry, r.equals(ConstantDescs.CD_int), takes);
	}

	Map<String, Method> exports() {
		var r = exports;
		for (var o : List.copyOf(w.user)) if (!foreign.contains(o)) for (var k : w.get(o).methods()) {
			var m = new Method(o, k); var name = m.named(EXPORT); if (name == null || inner != null && !inner.contains(name)) continue;
			var bad = !m.is(AccessFlag.STATIC) ? "it is not static" : r.containsKey(name) ? "another method is exported as " + name : Stream.concat(m.desc().parameterList().stream(), Stream.of(m.desc().returnType())).filter(d -> !d.isPrimitive() && !World.ADDRESS.equals(World.name(d))).map(d -> "it has the type " + d.displayName()).findFirst().orElse(null);
			if (bad == null) { r.put(name, m); continue; }
			var x = new Refusal(Rule.EXPORT, m.name(), bad);
			x.where = w.source(o) + ":" + k.code().flatMap(b -> b.elementStream().filter(LineNumber.class::isInstance).map(e -> ((LineNumber) e).line()).findFirst()).orElse(0);
			c.refusals.add(x);
		}
		return r;
	}
	/** An address may be that of a Java method, and whoever calls back into Java from a critical call ends the JVM. So nothing that a critical method reaches may call one. */
	void critical() {
		exports.forEach((name, m) -> {
			if (!m.critical()) return; var seen = new TreeSet<>(Set.of(m.key())); var next = new ArrayDeque<>(seen);
			while (!next.isEmpty()) for (var k : c.calls.getOrDefault(next.remove(), Set.of())) if (seen.add(k)) next.add(k);
			for (var k : seen) if (c.through.containsKey(k)) { var x = new Refusal(Rule.CRITICAL, name); x.where = c.through.get(k); c.refusals.add(x); }
		});
	}
	/** The function C calls: it widens and narrows Java's small numbers as C passes them. */
	private String export(String name, Method m, String how) {
		var sig = new StringJoiner(", ");
		var pass = new StringJoiner(", ");
		var body = new StringBuilder();
		var r = c.layout.of(m.desc().returnType(), "");
		var small = small(m.desc().returnType());
		for (int i = 0; i < m.desc().parameterCount(); i++) {
			var d = m.desc().parameterType(i);
			var s = small(d);
			var t = c.layout.of(d, "");
			sig.add((s == null ? t.ll : s) + " %p" + i);
			pass.add(t.ll + (s == null ? " %p" : " %x") + i);
			if (s != null)
				body.append(d.equals(ConstantDescs.CD_boolean) ? "  %b" + i + " = icmp ne i8 %p" + i + ", 0\n  %x" + i + " = zext i1 %b" + i + " to i32\n" : "  %x" + i + " = " + (d.equals(ConstantDescs.CD_char) ? "zext " : "sext ") + s + " %p" + i + " to i32\n");
		}
		var head = "define " + how + (small == null ? "" : m.desc().returnType().equals(ConstantDescs.CD_char) || m.desc().returnType().equals(ConstantDescs.CD_boolean) ? "zeroext " : "signext ") + (r == null ? "void" : small == null ? r.ll : small) + " @\"" + name + "\"(" + sig + ") #0 {\n" + body;
		if (w.heap && Raising.fails(c, m)) {
			var both = Raising.both(r == null ? null : r.ll);
			head += "  %both = call " + both + " " + m.symbol() + "(" + pass + ")\n  %x = " + (r == null ? "getelementptr i8, ptr %both, i64 0" : "extractvalue " + both + " %both, 1")
				+ "\n  %ok = icmp eq ptr %x, null\n  br i1 %ok, label %good, label %bad\nbad:\n  call void " + uncaught().symbol() + "(ptr %x)\n  unreachable\ngood:\n";
			if (r == null) return head + "  ret void\n}\n\n"; head += "  %r = extractvalue " + both + " %both, 0\n";
			return head + (small == null ? "  ret " + r.ll + " %r\n}\n\n" : "  %n = trunc i32 %r to " + small + "\n  ret " + small + " %n\n}\n\n");
		}
		var call = "call " + (r == null ? "void" : r.ll) + " " + m.symbol() + "(" + pass + ")\n"; if (r == null) return head + "  " + call + "  ret void\n}\n\n";
		return head + "  %r = " + call + (small == null ? "  ret " + r.ll + " %r\n}\n\n" : "  %n = trunc i32 %r to " + small + "\n  ret " + small + " %n\n}\n\n");
	}
	private static String small(ClassDesc d) { return switch (d.descriptorString()) { case "Z", "B" -> "i8"; case "S", "C" -> "i16"; default -> null; }; }

	/** A static method that C calls: its address is that of one more function, which takes what C gives. */
	String callback(String type, String in, String name, Emit by) {
		var what = World.dotted(in) + "." + name;
		var how = w.get(type).methods().stream().filter(k -> k.flags().has(AccessFlag.ABSTRACT)).findFirst().orElseThrow(() -> new Refusal(Rule.FUNCTION, World.dotted(type), "it declares no abstract method"));
		var t = w.resolve(in, name + how.methodType().stringValue());
		if (t == null || !t.is(AccessFlag.STATIC)) throw new Refusal(Rule.FUNCTION, what, "there is no static method of that name with the types of " + World.dotted(type) + "." + how.methodName().stringValue());
		Stream.concat(t.desc().parameterList().stream(), Stream.of(t.desc().returnType())).filter(d -> !d.isPrimitive() && !World.ADDRESS.equals(World.name(d))).findFirst().ifPresent(d -> { throw new Refusal(Rule.FUNCTION, what, "it has the type " + d.displayName()); });
		callbacks.put(t.key(), t); c.need(t, by); return "@\"" + t.key() + "#called\"";
	}
	/** Whether C calls this method, and so nobody in the program came before it. */
	boolean entered(Method m) { return m.named(EXPORT) != null || callbacks.containsKey(m.key()); }
}
