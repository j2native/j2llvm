package j2llvm;

import module java.base;

/** Class files to LLVM's text: everything the exported methods reach, and nothing else. */
public final class Compiler {
	static final String EXPORT = "org/teavm/interop/Export", IMPORT = "org/teavm/interop/Import"; static final Set<String> PURE = Set.of("java/lang/Math", "java/lang/StrictMath", "java/util/Objects");
	private record Caller(Method by, int line) { }

	final World w; final Layout layout; final Data data; final Target target; final boolean messages; final Ty pointer = new Ty(World.ADDRESS, 0);
	final Map<String, Method> reached = new LinkedHashMap<>(); final Set<Virtual> virtuals = new LinkedHashSet<>(); private final List<Method> order = new ArrayList<>(); private final Map<String, Caller> callers = new HashMap<>();
	private final Map<String, String> declares = new TreeMap<>(); private final List<Refusal> refusals = new ArrayList<>(); private final Map<String, Object[]> enums = new HashMap<>(); private final Map<String, String> texts = new LinkedHashMap<>(); private boolean last;

	public Compiler(List<byte[]> program, Target target, boolean messages) { w = new World(program); layout = new Layout(w); data = new Data(w, layout); this.target = target; this.messages = messages; }

	/** The program as LLVM's text. It is written twice: the first time finds every method and class, so that the second knows every size. */
	public String compile() {
		var exports = exports(); if (exports.isEmpty() && refusals.isEmpty()) throw new IllegalArgumentException("no method is marked @Export, so there is nothing to compile");
		exports.values().forEach(m -> need(m, null)); int done = 0;
		do {
			for (; done < order.size(); done++) translate(order.get(done));
			for (var v : List.copyOf(virtuals)) for (var k : w.concrete(v.known())) { var t = w.resolve(k, v.sig()); if (t != null && banned(t) == null && !t.is(AccessFlag.NATIVE)) need(t, null); }
		} while (done < order.size());
		refuse(); last = true; data.globals.clear(); declares.clear(); texts.clear();
		var out = new StringBuilder(); for (var m : order) out.append(translate(m)); exports.forEach((name, m) -> out.append(export(name, m))); refuse();

		var ir = new StringBuilder("target triple = \"" + target.triple + "\"\n\n"); declares.values().forEach(d -> ir.append(d).append('\n')); ir.append('\n');
		data.globals.forEach((n, v) -> ir.append(n).append(" = internal unnamed_addr constant ").append(v).append(", align 8\n")); texts.forEach((v, n) -> ir.append(n).append(" = internal unnamed_addr constant ").append(v).append('\n'));
		return ir.append('\n').append(out).append("attributes #0 = { nounwind uwtable }\n").toString();
	}
	private void refuse() { if (!refusals.isEmpty()) throw new Refused(refusals); }

	private String translate(Method m) {
		Fn f = null;
		try { f = new Fn(this, m); return f.text(); } catch (Refusal r) { r.where = locate(m, f == null ? 0 : f.line); refusals.add(r); return ""; }
		catch (RuntimeException e) { throw new IllegalStateException("j2llvm itself failed in " + m.key() + " at " + locate(m, f == null ? 0 : f.line), e); }
	}
	/** The place in the programmer's own code: when library code is at fault, the call that led there. */
	private String locate(Method m, int line) {
		var at = where(m, line); if (w.user.contains(m.owner())) return at;
		var by = callers.get(m.key()); return by == null || by.by() == null ? at : locate(by.by(), by.line()) + " (in " + World.dotted(m.owner()) + "." + m.name() + ")";
	}
	String where(Method m, int line) { return w.source(m.owner()) + ":" + line; }

	private Map<String, Method> exports() {
		var r = new LinkedHashMap<String, Method>();
		for (var c : List.copyOf(w.user)) for (var k : w.get(c).methods()) {
			var m = new Method(c, k); var name = m.named(EXPORT); if (name == null) continue;
			var bad = !m.is(AccessFlag.STATIC) ? "it is not static" : r.containsKey(name) ? "another method is exported as " + name : Stream.concat(m.desc().parameterList().stream(), Stream.of(m.desc().returnType())).filter(d -> !d.isPrimitive() && !World.ADDRESS.equals(World.name(d))).map(d -> "it has the type " + d.displayName()).findFirst().orElse(null);
			if (bad == null) { r.put(name, m); continue; }
			var x = new Refusal(Rule.EXPORT, m.name(), bad); x.where = w.source(c) + ":" + k.code().flatMap(b -> b.elementStream().filter(LineNumber.class::isInstance).map(e -> ((LineNumber) e).line()).findFirst()).orElse(0); refusals.add(x);
		}
		return r;
	}
	/** The function C calls: it widens and narrows Java's small numbers as C passes them. */
	private String export(String name, Method m) {
		var sig = new StringJoiner(", "); var pass = new StringJoiner(", "); var body = new StringBuilder(); var r = layout.of(m.desc().returnType()); var small = small(m.desc().returnType());
		for (int i = 0; i < m.desc().parameterCount(); i++) {
			var d = m.desc().parameterType(i); var s = small(d); var t = layout.of(d); sig.add((s == null ? t.ll : s) + " %p" + i); pass.add(t.ll + (s == null ? " %p" : " %x") + i);
			if (s != null) body.append(d.equals(ConstantDescs.CD_boolean) ? "  %b" + i + " = icmp ne i8 %p" + i + ", 0\n  %x" + i + " = zext i1 %b" + i + " to i32\n" : "  %x" + i + " = " + (d.equals(ConstantDescs.CD_char) ? "zext " : "sext ") + s + " %p" + i + " to i32\n");
		}
		var head = "define " + (target.windows() ? "dllexport " : "") + (small == null ? "" : m.desc().returnType().equals(ConstantDescs.CD_char) || m.desc().returnType().equals(ConstantDescs.CD_boolean) ? "zeroext " : "signext ") + (r == null ? "void" : small == null ? r.ll : small) + " @" + name + "(" + sig + ") #0 {\n" + body;
		var call = "call " + (r == null ? "void" : r.ll) + " " + m.symbol() + "(" + pass + ")\n"; if (r == null) return head + "  " + call + "  ret void\n}\n\n";
		return head + "  %r = " + call + (small == null ? "  ret " + r.ll + " %r\n}\n\n" : "  %n = trunc i32 %r to " + small + "\n  ret " + small + " %n\n}\n\n");
	}
	private static String small(ClassDesc d) { return switch (d.descriptorString()) { case "Z", "B" -> "i8"; case "S", "C" -> "i16"; default -> null; }; }

	/** Puts a method on the list of those to compile. */
	void need(Method m, Emit by) {
		if (reached.containsKey(m.key())) return; var no = banned(m); if (no != null) throw no;
		if (last) throw new IllegalStateException("found too late: " + m.key());
		reached.put(m.key(), m); order.add(m); callers.put(m.key(), new Caller(by == null ? null : by.m, by == null ? 0 : by.line));
	}
	/** Why a library method cannot be used, or null when it can. */
	Refusal banned(Method m) {
		var o = m.owner(); var what = World.dotted(o) + "." + m.name();
		if (o.equals(World.OBJECT) || o.equals(World.ENUM)) return switch (m.name()) { case "ordinal", "compareTo" -> null; case "equals" -> o.equals(World.ENUM) ? null : new Refusal(Rule.IDENTITY, what); case "name", "toString" -> new Refusal(Rule.STRING, what); default -> new Refusal(Rule.IDENTITY, what); };
		return w.user.contains(o) || o.contains("$$L") || o.startsWith("j2llvm/rt/") || w.isInterface(o) || World.BOXES.contains(o) || PURE.contains(o) ? null : new Refusal(Rule.LIBRARY, what);
	}

	Object[] constants(String c) { var all = enums.computeIfAbsent(c, data.statics::constants); for (var e : all) w.make(e.getClass().getName().replace('.', '/')); return all; }
	void declare(String name, String result, String parameters) { declares.put(name, "declare " + result + " @" + name + "(" + parameters + ")"); }
	/** A C function, by the name in its @Import. */
	String imported(Method m) {
		var name = m.named(IMPORT); if (name == null || !m.is(AccessFlag.STATIC)) throw new Refusal(Rule.NATIVE, World.dotted(m.owner()) + "." + m.name()); var r = layout.of(m.desc().returnType());
		declares.put(name, "declare " + (target.windows() ? "dllimport " : "") + (r == null ? "void" : r.ll) + " @" + name + "(" + m.desc().parameterList().stream().map(d -> layout.of(d).ll).collect(Collectors.joining(", ")) + ")"); return "@" + name;
	}
	/** A method of this compiler's own small runtime, which is Java as well and is compiled only when something needs it. */
	String runtime(String c, String sig, Emit by) { var m = w.resolve("j2llvm/rt/" + c, sig); need(m, by); return m.symbol(); }

	/** The call that ends the program with a message. */
	String stop(String text) { declare("llvm.trap", "void", ""); return "@llvm.trap()"; }
}
