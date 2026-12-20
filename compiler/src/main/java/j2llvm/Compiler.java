package j2llvm;

import module java.base;

/** Class files to LLVM's text: everything the exported methods reach, and nothing else. */
public final class Compiler {
	static final String IMPORT = "j2n/Import";
	static final Set<String> PURE = Set.of("java/lang/Math", "java/lang/StrictMath", "java/util/Objects");
	private record Caller(Method by, int line) { }

	final World w;
	final Flows flows = new Flows();
	final Layout layout;
	final Data data;
	final Image image;
	private final List<String> files = new ArrayList<>();          // the source files that exceptions tell of
	final Target target;
	final boolean messages; boolean library = true;          // and not a program
	boolean fused;          // the processor multiplies and adds in one step
	String small = "";          // LLVM's words for: rather small than fast
	private final boolean inner;          // only for the linker's eyes
	final Doors doors;
	final Ty pointer = new Ty(World.ADDRESS, Set.of(), 0);
	final Map<String, Method> reached = new LinkedHashMap<>();
	private final List<Method> order = new ArrayList<>();
	private final Map<String, Caller> callers = new HashMap<>();
	final Map<String, Set<String>> calls = new HashMap<>(); final Map<String, String> through = new TreeMap<>();          // who calls whom; and who calls a function by its address, with the place
	private final Map<String, String> declares = new TreeMap<>(); final Map<String, String> modules = new TreeMap<>();          // modules: the C functions, and the library each @Import names
	final List<Refusal> refusals = new ArrayList<>();
	private final Map<String, Object[]> enums = new HashMap<>();

	private final Map<String, String> texts = new LinkedHashMap<>();
	private final Map<String, Refusal> needing = new HashMap<>();          // methods of tjdk that cannot work in this program: refused where they are called

	public Compiler(List<byte[]> program, Target target, boolean messages) { this(program, target, messages, false, null); }
	public Compiler(List<byte[]> program, Target target, boolean messages, boolean heap) { this(program, target, messages, heap, null); }
	/** With a set of names: only those functions, and for the linker's eyes only. */
	Compiler(List<byte[]> program, Target target, boolean messages, boolean heap, Set<String> inner) {
		this.inner = inner != null; w = new World(program, heap); layout = new Layout(w, flows); data = new Data(w, layout, flows); image = new Image(w, layout, flows, data);
		data.statics.image = image;
		this.target = target; fused = target.arm(); this.messages = messages; doors = new Doors(this, inner);
	}

	/** The program as LLVM's text. It is written until nothing new is found: only then is every method, every class and every size known. */
	public String compile() {
		var exports = doors.exports();
		if (exports.isEmpty() && refusals.isEmpty()) throw new IllegalArgumentException("no method is marked @Export, so there is nothing to compile");
		refuse();
		for (var m : exports.values()) try { need(m, null); } catch (Refusal r) {
			r.where = w.source(m.owner()) + ":" + m.model().code().orElseThrow().elementStream().filter(LineNumber.class::isInstance).map(e -> ((LineNumber) e).line()).findFirst().orElse(0);
			refusals.add(r);
		}
		refuse(); var out = new StringBuilder(); long before;
		do { if (w.heap) settle(); before = known(); pass(out); } while (before != known());
		if (w.heap) { w.order(); pass(out); }
		doors.critical(); refuse(); out.append(doors.text(inner ? "hidden " : target.windows() ? "dllexport " : ""));

		var ir = new StringBuilder("target triple = \"" + target.triple + "\"\n\n"); declares.values().forEach(d -> ir.append(d).append('\n')); ir.append('\n');
		data.globals.forEach((n, v) -> ir.append(n).append(" = ").append(v).append(", align 8\n"));
		texts.forEach((v, n) -> ir.append(n).append(" = internal unnamed_addr constant ").append(v).append('\n'));
		var table = library || target.windows() ? "nounwind uwtable" : "nounwind";
		return ir.append('\n').append(out).append("attributes #0 = { " + table + " null_pointer_is_valid" + (small.isEmpty() ? "" : " " + small) + (inner ? " optsize \"no-builtins\"" : "") + " }\nattributes #1 = { " + table + " cold noinline noreturn }\n"
			+ (w.heap ? "attributes #2 = { " + table + " noinline willreturn allockind(\"alloc,zeroed\") allocsize(0) \"alloc-family\"=\"j2n\" memory(inaccessiblemem: readwrite) }\n!0 = !{!\"branch_weights\", i32 1048575, i32 1}\n" : "")).toString();
	}
	private long known() { return flows.version * 1_000_000L + (order.size() + needing.size()) * 1000L + w.made.size(); }

	/** Follows the classes by translating again only the methods that asked for something that has grown. A whole pass afterwards is the proof that nothing was missed. */
	private void settle() {
		for (int done = 0; done < order.size() || !flows.stale.isEmpty(); ) {
			var next = new ArrayList<>(order.subList(done, order.size())); done = order.size(); flows.stale.forEach(k -> next.add(reached.get(k))); flows.stale.clear();
			for (var m : next) { flows.reader = m.key(); translate(m); }
		}
		flows.reader = null; flows.stale.clear();
	}
	/** Writes every method once, with what is known by now. */
	private void pass(StringBuilder out) {
		out.setLength(0); refusals.clear(); data.clear(); image.names.clear(); declares.clear(); modules.clear(); texts.clear();
		for (int i = 0; i < order.size(); i++) out.append(translate(order.get(i)));
		if (w.heap) doors.unheard();
		if (data.globals.containsKey("@files")) data.globals.put("@files", "internal constant " + Data.text(Stream.concat(Stream.of(new Part("i32", w.id(FILES)), new Part("i32", files.size())), files.stream().map(f -> new Part("ptr", data.text(f.intern())))).toList()));
	}
	static final String FILES = "[Ljava/lang/String;";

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
	String locate(Method m, int line) {
		var at = where(m, line); if (w.user.contains(m.owner())) return at;
		var by = callers.get(m.key()); return by == null || by.by() == null ? at : locate(by.by(), by.line()) + " (in " + World.dotted(m.owner()) + "." + m.name() + ")";
	}
	String where(Method m, int line) { return w.source(m.owner()) + ":" + line; }

	/** Puts a method on the list of those to compile. */
	void need(Method m, Emit by) {
		var need = needing.get(m.key()); if (need != null) throw new Refusal(need); if (by != null) calls.computeIfAbsent(by.m.key(), _ -> new HashSet<>()).add(m.key());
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

	Object[] constants(String c) {
		var all = enums.computeIfAbsent(c, data.statics::constants); for (var e : all) w.make(e.getClass().getName().replace('.', '/')); return all;
	}
	void declare(String name, String result, String parameters) { declares.put(name, "declare " + result + " @" + name + "(" + parameters + ")"); }
	/** Something that another part of the result holds. */
	void outside(String name, String what) { declares.put(name, "@" + name + " = external hidden " + what); }
	/** A C function, by the name in its @Import. */
	String imported(Method m) {
		var no = banned(m); if (no != null) throw no;
		var name = m.named(IMPORT); var module = Objects.requireNonNullElse(m.named(IMPORT, "module"), "");
		if (name == null || !m.is(AccessFlag.STATIC)) throw new Refusal(Rule.NATIVE, World.dotted(m.owner()) + "." + m.name());
		if (doors.exports.containsKey(name)) throw new Refusal(Rule.EXPORT, doors.exports.get(name).name(), "the program also calls a C function of the name " + name);
		if (target.windows() && !library && Set.of("atexit", "_onexit", "_crt_atexit").contains(name)) throw new Refusal(Rule.UNSUPPORTED, name + " in a program for Windows, which ends without C's exit, so that the function would never be called");
		var symbol = target.mac() ? MacLibrary.symbol(target, name, module) : name;
		modules.merge(symbol, module, (a, b) -> { if (!a.isEmpty() && !b.isEmpty() && !a.equals(b)) throw new Refusal(Rule.UNSUPPORTED, "two C functions of the name " + name + ", in " + a + " and in " + b); return a.isEmpty() ? b : a; });
		var r = layout.of(m.desc().returnType(), "");
		var dots = Dots.before(m); var types = m.desc().parameterList().stream().limit(dots < 0 ? Long.MAX_VALUE : dots).map(d -> Objects.requireNonNullElse(small(d), layout.of(d, "").ll)).collect(Collectors.toCollection(ArrayList::new)); if (dots >= 0) types.add("..."); var takes = "(" + String.join(", ", types) + ")";
		declares.put(symbol, "declare " + (target.windows() ? "dllimport " : "") + (r == null ? "void" : r.ll) + " @" + symbol + takes);
		return (dots < 0 ? "@" : takes.replace(" signext", "").replace(" zeroext", "") + " @") + symbol;          // a function with dots is called with its type
	}
	/** A small number goes to C as an int, and C looks at its lower bits only: null. Apple's rules for ARM64 want it widened by the caller, and give it no more room on the stack than it needs, so there it goes as what it is. */
	String small(ClassDesc d) {
		return !target.mac() || !target.arm() ? null : switch (d.descriptorString()) { case "B" -> "i8 signext"; case "Z" -> "i8 zeroext"; case "S" -> "i16 signext"; case "C" -> "i16 zeroext"; default -> null; };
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
