package j2llvm;

import module java.base;

/** Class files to LLVM's text: everything the exported methods reach, and nothing else. */
public final class Compiler {
	static final String EXPORT = "j2n/Export", IMPORT = "j2n/Import";
	static final Set<String> PURE = Set.of("java/lang/Math", "java/lang/StrictMath", "java/util/Objects");
	private record Caller(Method by, int line) { }

	final World w;
	final Flows flows = new Flows();
	final Layout layout;
	final Data data;
	final Image image;
	private final List<String> files = new ArrayList<>();          // the source files that exceptions tell of
	final Target target;
	final boolean messages;
	boolean fused;          // the processor multiplies and adds in one step
	String small = "";          // LLVM's words for: rather small than fast
	private final Set<String> inner;
	final Ty pointer = new Ty(World.ADDRESS, Set.of(), 0);
	final Map<String, Method> reached = new LinkedHashMap<>();
	private final List<Method> order = new ArrayList<>();
	private final Map<String, Caller> callers = new HashMap<>();
	private final Map<String, String> declares = new TreeMap<>();
	private final List<Refusal> refusals = new ArrayList<>();
	private final Map<String, Object[]> enums = new HashMap<>();
	private final Map<String, Method> callbacks = new LinkedHashMap<>();
	private final Map<String, String> texts = new LinkedHashMap<>();
	private final Map<String, Refusal> needing = new HashMap<>();          // methods of tjdk that cannot work in this program: refused where they are called

	public Compiler(List<byte[]> program, Target target, boolean messages) { this(program, target, messages, false, null); }
	public Compiler(List<byte[]> program, Target target, boolean messages, boolean heap) { this(program, target, messages, heap, null); }
	/** With a set of names: only those functions, and for the linker's eyes only. */
	Compiler(List<byte[]> program, Target target, boolean messages, boolean heap, Set<String> inner) {
		this.inner = inner; w = new World(program, heap); layout = new Layout(w, flows); data = new Data(w, layout, flows); image = new Image(w, layout, flows, data); data.statics.image = image;
		this.target = target; fused = target.arm(); this.messages = messages;
	}

	/** The program as LLVM's text. It is written until nothing new is found: only then is every method, every class and every size known. */
	public String compile() {
		var exports = exports();
		if (exports.isEmpty() && refusals.isEmpty()) throw new IllegalArgumentException("no method is marked @Export, so there is nothing to compile");
		refuse();
		for (var m : exports.values()) try { need(m, null); } catch (Refusal r) {
			r.where = w.source(m.owner()) + ":" + m.model().code().orElseThrow().elementStream().filter(LineNumber.class::isInstance).map(e -> ((LineNumber) e).line()).findFirst().orElse(0);
			refusals.add(r);
		}
		refuse(); var out = new StringBuilder(); long before;
		do { before = known(); pass(out, exports.values()); } while (before != known());
		if (w.heap) { w.order(); pass(out, exports.values()); }
		refuse(); exports.forEach((name, m) -> out.append(export(name, m, inner != null ? "hidden " : target.windows() ? "dllexport " : "")));
		callbacks.forEach((key, m) -> out.append(export(key + "#called", m, "internal ")));

		var ir = new StringBuilder("target triple = \"" + target.triple + "\"\n\n"); declares.values().forEach(d -> ir.append(d).append('\n')); ir.append('\n');
		data.globals.forEach((n, v) -> ir.append(n).append(" = ").append(v).append(", align 8\n"));
		texts.forEach((v, n) -> ir.append(n).append(" = internal unnamed_addr constant ").append(v).append('\n'));
		return ir.append('\n').append(out).append("attributes #0 = { nounwind uwtable null_pointer_is_valid" + (small.isEmpty() ? "" : " " + small) + (inner != null ? " optsize \"no-builtins\"" : "") + " }\nattributes #1 = { nounwind uwtable cold noinline noreturn }\n"
			+ (w.heap ? "attributes #2 = { nounwind uwtable noinline willreturn allockind(\"alloc,zeroed\") allocsize(0) \"alloc-family\"=\"j2n\" memory(inaccessiblemem: readwrite) }\n!0 = !{!\"branch_weights\", i32 1048575, i32 1}\n" : "")).toString();
	}
	private long known() { return flows.version * 1_000_000L + (order.size() + needing.size()) * 1000L + w.made.size(); }
	/** Makes the exported method that calls a class's main, with the command line when it asks for one, and ends with code 0. */
	String main(String dotted) {
		var c = dotted.replace('.', '/'); var full = w.resolve(c, "main([Ljava/lang/String;)V"); var plain = full != null && full.is(AccessFlag.STATIC) ? null : w.resolve(c, "main()V");
		if (full == null && plain == null || plain != null && !plain.is(AccessFlag.STATIC)) throw new IllegalArgumentException(dotted + " has no static void main(String[])");
		if (!w.heap) throw new IllegalArgumentException("--main needs --heap"); if (!target.windows() && plain == null) throw new IllegalArgumentException("main(String[]) is built for Windows only so far; export a method and name it with --entry");
		var name = "j2n_start"; var self = ClassDesc.of("j2llvm.rt.Start"); var all = ClassDesc.of("java.lang.String").arrayType();
		w.user.add(w.add(ClassFile.of().build(self, b -> b.withMethod("start", ConstantDescs.MTD_void, ClassFile.ACC_STATIC, x -> x
			.with(java.lang.classfile.attribute.RuntimeVisibleAnnotationsAttribute.of(java.lang.classfile.Annotation.of(ClassDesc.ofInternalName(EXPORT), AnnotationElement.ofString("name", name))))
			.withCode(k -> {
				if (plain == null) k.invokestatic(ClassDesc.of("j2llvm.rt.Args"), "all", MethodTypeDesc.of(all)).invokestatic(ClassDesc.ofInternalName(c), "main", MethodTypeDesc.of(ConstantDescs.CD_void, all));
				else k.invokestatic(ClassDesc.ofInternalName(c), "main", ConstantDescs.MTD_void);
				k.iconst_0().invokestatic(ClassDesc.of("j2llvm.rt.Sys"), "exit", MethodTypeDesc.of(ConstantDescs.CD_void, ConstantDescs.CD_int)).return_();
			})))));
		return name;
	}
	private void pass(StringBuilder out, Collection<Method> exports) {
		out.setLength(0); refusals.clear(); data.clear(); image.names.clear(); declares.clear(); texts.clear();
		for (int i = 0; i < order.size(); i++) out.append(translate(order.get(i)));
		for (var m : Stream.concat(exports.stream(), List.copyOf(callbacks.values()).stream()).toList()) if (w.heap && Raising.fails(this, m)) { var u = uncaught(); need(u, null); flows.add(u.key() + "#0", flows.get(m.key() + "#x")); }
		if (data.globals.containsKey("@files")) data.globals.put("@files", "internal constant " + Data.text(Stream.concat(Stream.of(new Part("i32", w.id(FILES)), new Part("i32", files.size())), files.stream().map(f -> new Part("ptr", data.text(f.intern())))).toList()));
	}
	static final String FILES = "[Ljava/lang/String;";
	private Method uncaught() { return w.resolve(Heaped.RAISE, "uncaught(Ljava/lang/Throwable;)V"); }
	/** A line of a source file as one number. */
	int place(Method m, int line) {
		if (!messages) return 0; var f = w.source(m.owner()); var i = files.indexOf(f); if (i < 0) { i = files.size(); files.add(f); } return i << 16 | Math.min(line, 0xFFFF);
	}
	/** Whether a class's start-up code has to run in the program, at its first use. */
	boolean late(String k) { return !data.statics.why(k).isEmpty(); }
	/** What a static field holds from the start, or null for nothing and zero. */
	Object first(String k, FieldModel f) {
		var v = f.findAttribute(java.lang.classfile.Attributes.constantValue()).map(a -> (Object) a.constant().constantValue()).orElse(null); if (v instanceof String s) return s.intern();
		return v != null ? v : w.starts(k) ? data.statics.get(k, f.fieldName().stringValue()) : null;
	}
	private void refuse() { if (!refusals.isEmpty()) throw new Refused(refusals); }

	private String translate(Method m) {
		Fn f = null; if (needing.containsKey(m.key())) return "";
		try { f = new Fn(this, m); return f.text(); } catch (Refusal r) {
			if (w.ours.contains(m.owner()) && Set.of(Rule.STRING, Rule.ARRAY, Rule.LIBRARY).contains(r.rule)) { needing.put(m.key(), new Refusal(r.rule, "in " + World.dotted(m.owner()) + "." + m.name())); return ""; }
			r.where = locate(m, f == null ? 0 : f.line); refusals.add(r); return "";
		}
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
			var m = new Method(c, k); var name = m.named(EXPORT); if (name == null || inner != null && !inner.contains(name)) continue;
			var bad = !m.is(AccessFlag.STATIC) ? "it is not static" : r.containsKey(name) ? "another method is exported as " + name : Stream.concat(m.desc().parameterList().stream(), Stream.of(m.desc().returnType())).filter(d -> !d.isPrimitive() && !World.ADDRESS.equals(World.name(d))).map(d -> "it has the type " + d.displayName()).findFirst().orElse(null);
			if (bad == null) { r.put(name, m); continue; }
			var x = new Refusal(Rule.EXPORT, m.name(), bad);
			x.where = w.source(c) + ":" + k.code().flatMap(b -> b.elementStream().filter(LineNumber.class::isInstance).map(e -> ((LineNumber) e).line()).findFirst()).orElse(0);
			refusals.add(x);
		}
		return r;
	}
	/** The function C calls: it widens and narrows Java's small numbers as C passes them. */
	private String export(String name, Method m, String how) {
		var sig = new StringJoiner(", ");
		var pass = new StringJoiner(", ");
		var body = new StringBuilder();
		var r = layout.of(m.desc().returnType(), "");
		var small = small(m.desc().returnType());
		for (int i = 0; i < m.desc().parameterCount(); i++) {
			var d = m.desc().parameterType(i);
			var s = small(d);
			var t = layout.of(d, "");
			sig.add((s == null ? t.ll : s) + " %p" + i);
			pass.add(t.ll + (s == null ? " %p" : " %x") + i);
			if (s != null)
				body.append(d.equals(ConstantDescs.CD_boolean) ? "  %b" + i + " = icmp ne i8 %p" + i + ", 0\n  %x" + i + " = zext i1 %b" + i + " to i32\n" : "  %x" + i + " = " + (d.equals(ConstantDescs.CD_char) ? "zext " : "sext ") + s + " %p" + i + " to i32\n");
		}
		var head = "define " + how + (small == null ? "" : m.desc().returnType().equals(ConstantDescs.CD_char) || m.desc().returnType().equals(ConstantDescs.CD_boolean) ? "zeroext " : "signext ") + (r == null ? "void" : small == null ? r.ll : small) + " @\"" + name + "\"(" + sig + ") #0 {\n" + body;
		if (w.heap && Raising.fails(this, m)) {
			var both = Raising.both(r == null ? null : r.ll); head += "  %both = call " + both + " " + m.symbol() + "(" + pass + ")\n  %x = " + (r == null ? "getelementptr i8, ptr %both, i64 0" : "extractvalue " + both + " %both, 1")
				+ "\n  %ok = icmp eq ptr %x, null\n  br i1 %ok, label %good, label %bad\nbad:\n  call void " + uncaught().symbol() + "(ptr %x)\n  unreachable\ngood:\n";
			if (r == null) return head + "  ret void\n}\n\n"; head += "  %r = extractvalue " + both + " %both, 0\n";
			return head + (small == null ? "  ret " + r.ll + " %r\n}\n\n" : "  %n = trunc i32 %r to " + small + "\n  ret " + small + " %n\n}\n\n");
		}
		var call = "call " + (r == null ? "void" : r.ll) + " " + m.symbol() + "(" + pass + ")\n"; if (r == null) return head + "  " + call + "  ret void\n}\n\n";
		return head + "  %r = " + call + (small == null ? "  ret " + r.ll + " %r\n}\n\n" : "  %n = trunc i32 %r to " + small + "\n  ret " + small + " %n\n}\n\n");
	}
	private static String small(ClassDesc d) { return switch (d.descriptorString()) { case "Z", "B" -> "i8"; case "S", "C" -> "i16"; default -> null; }; }

	/** Puts a method on the list of those to compile. */
	void need(Method m, Emit by) {
		var need = needing.get(m.key()); if (need != null) throw new Refusal(need);
		if (reached.containsKey(m.key())) return; var no = banned(m); if (no != null) throw no;
		if (!w.heap) data.statics.ready(m.owner(), World.dotted(m.owner()));
		reached.put(m.key(), m);
		order.add(m);
		callers.put(m.key(), new Caller(by == null ? null : by.m, by == null ? 0 : by.line));
	}
	/** Why a library method cannot be used, or null when it can. */
	Refusal banned(Method m) { return banned(m.owner(), m.name()); }
	void allowed(String owner, String name) { var no = banned(owner, name); if (no != null) throw no; }
	private Refusal banned(String o, String name) {
		var what = World.dotted(o) + "." + name; w.get(o);
		if (w.heap) return w.user.contains(o) || w.ours.contains(o) || o.contains("$$L") || o.startsWith("j2llvm/rt/") || o.startsWith("[") || w.isInterface(o) || PURE.contains(o) || o.equals(World.RECORD) || o.equals("java/lang/Number") || w.supers(o).contains(World.THROWABLE) ? null : new Refusal(Rule.TJDK, what);
		if (o.equals(World.OBJECT) || o.equals(World.ENUM)) return switch (name) {
			case "ordinal", "compareTo", "name" -> null;
			case "toString" -> o.equals(World.ENUM) ? null : new Refusal(Rule.STRING, what);
			case "equals" -> o.equals(World.ENUM) ? null : new Refusal(Rule.IDENTITY, what);
			case "valueOf" -> new Refusal(Rule.STRING, what);
			case "getDeclaringClass", "describeConstable", "clone", "finalize" -> new Refusal(Rule.UNSUPPORTED, what);
			default -> new Refusal(Rule.IDENTITY, what);
		};
		return w.user.contains(o) || w.ours.contains(o) || o.contains("$$L") || o.startsWith("j2llvm/rt/") || w.isInterface(o) || World.BOXES.contains(o) || PURE.contains(o) ? null : new Refusal(Rule.LIBRARY, what);
	}

	/** A static method that C calls: its address is that of one more function, which takes what C gives. */
	String callback(String type, String in, String name, Emit by) {
		var what = World.dotted(in) + "." + name; var how = w.get(type).methods().stream().filter(k -> k.flags().has(AccessFlag.ABSTRACT)).findFirst().orElseThrow(() -> new Refusal(Rule.FUNCTION, World.dotted(type), "it declares no abstract method"));
		var t = w.resolve(in, name + how.methodType().stringValue()); if (t == null || !t.is(AccessFlag.STATIC)) throw new Refusal(Rule.FUNCTION, what, "there is no static method of that name with the types of " + World.dotted(type) + "." + how.methodName().stringValue());
		Stream.concat(t.desc().parameterList().stream(), Stream.of(t.desc().returnType())).filter(d -> !d.isPrimitive() && !World.ADDRESS.equals(World.name(d))).findFirst().ifPresent(d -> { throw new Refusal(Rule.FUNCTION, what, "it has the type " + d.displayName()); });
		callbacks.put(t.key(), t); need(t, by); return "@\"" + t.key() + "#called\"";
	}
	/** Whether C calls this method, and so nobody in the program came before it. */
	boolean entered(Method m) { return m.named(EXPORT) != null || callbacks.containsKey(m.key()); }

	Object[] constants(String c) {
		var all = enums.computeIfAbsent(c, data.statics::constants); for (var e : all) w.make(e.getClass().getName().replace('.', '/')); return all;
	}
	void declare(String name, String result, String parameters) { declares.put(name, "declare " + result + " @" + name + "(" + parameters + ")"); }
	/** A C function, by the name in its @Import. */
	String imported(Method m) {
		var no = banned(m); if (no != null) throw no;
		var name = m.named(IMPORT);
		if (name == null || !m.is(AccessFlag.STATIC)) throw new Refusal(Rule.NATIVE, World.dotted(m.owner()) + "." + m.name());
		var r = layout.of(m.desc().returnType(), "");
		declares.put(name, "declare " + (target.windows() ? "dllimport " : "") + (r == null ? "void" : r.ll) + " @" + name + "(" + m.desc().parameterList().stream().map(d -> layout.of(d, "").ll).collect(Collectors.joining(", ")) + ")");
		return "@" + name;
	}
	/** A method of this compiler's own small runtime, which is Java as well and is compiled only when something needs it. */
	String runtime(String c, String sig, Emit by) { var m = w.resolve("j2llvm/rt/" + c, sig); need(m, by); return m.symbol(); }

	/** The call that ends the program, with a message when they are wanted. */
	String stop(String text, Emit by) {
		if (!messages) { declare("llvm.trap", "void", ""); return "@llvm.trap()"; }
		var bytes = (text + "\n").getBytes(StandardCharsets.UTF_8);
		var s = new StringBuilder("[" + bytes.length + " x i8] c\"");
		for (var b : bytes) s.append(b >= 32 && b < 127 && b != '"' && b != '\\' ? String.valueOf((char) b) : "\\%02X".formatted(b));
		s.append('"');
		return runtime("Stop", "with(Lj2n/Address;I)V", by) + "(ptr " + texts.computeIfAbsent(s.toString(), _ -> "@m" + texts.size()) + ", i32 " + bytes.length + ")";
	}
}
