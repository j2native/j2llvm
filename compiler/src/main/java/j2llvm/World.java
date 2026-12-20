package j2llvm;

import module java.base;
import java.lang.classfile.Attributes;
import j2n.Names;

/** The closed world: the program's classes, and the few library classes it reaches, read on demand from the running JDK. */
final class World {
	static final String OBJECT = "java/lang/Object", RECORD = "java/lang/Record", ENUM = "java/lang/Enum", STRING = "java/lang/String", THROWABLE = "java/lang/Throwable", ADDRESS = "j2n/Address", FUNCTION = "j2n/Function", BUILDER = "java/lang/StringBuilder", CHARACTER = "java/lang/Character";
	static final Set<String> BOXES = Set.of("java/lang/Integer", "java/lang/Long", "java/lang/Float", "java/lang/Double", "java/lang/Short", "java/lang/Byte", "java/lang/Character", "java/lang/Boolean");

	final Map<String, ClassModel> classes = new TreeMap<>(); final Map<String, byte[]> bytes = new TreeMap<>();
	final Set<String> user = new TreeSet<>(), theirs = new HashSet<>();          // theirs: written with TeaVM's names for j2n
	final Set<String> ours = new HashSet<>();          // classes of tjdk
	private final Map<String, ClassModel> jdk = new HashMap<>();
	private final Map<String, Map<String, Method>> methods = new HashMap<>();
	final List<String> made = new ArrayList<>();          // every class an object is made of; the place in this list is the class number
	private final Map<String, Set<String>> supers = new HashMap<>();
	private final Map<String, Boolean> changing = new HashMap<>();

	final boolean heap;          // objects live on a heap, and a reference is a pointer to one

	World(List<byte[]> program, boolean heap) {
		this.heap = heap;
		for (var file : program) {
			var b = Names.ours(file); var m = ClassFile.of().parse(b); if (m.isModuleInfo() || m.thisClass().asInternalName().startsWith("j2n/")) continue;
			var c = add(b, m); user.add(c); if (b != file) theirs.add(c);
		}
	}

	String add(byte[] b) { return add(b, ClassFile.of().parse(b)); }
	private String add(byte[] b, ClassModel m) { var c = m.thisClass().asInternalName(); classes.put(c, m); bytes.put(c, b); return c; }

	/** The class that stands for a lambda, made the first time it is asked for. */
	String lambda(String owner, InvokeDynamicInstruction d, int line) {
		var c = Lambdas.nameOf(owner, d);
		if (!classes.containsKey(c)) {
			var b = Lambdas.build(owner, d, host(owner), source(owner), line); add(b, ClassFile.of().parse(b)); if (user.contains(owner)) user.add(c); if (theirs.contains(owner)) theirs.add(c);
		}
		return c;
	}
	/** The outermost class, whose private members all classes inside it may use. */
	String host(String c) { return get(c).findAttribute(Attributes.nestHost()).map(a -> a.nestHost().asInternalName()).orElse(c); }
	String source(String c) { return get(c).findAttribute(Attributes.sourceFile()).map(a -> a.sourceFile().stringValue()).orElse(dotted(c)); }

	ClassModel get(String c) {
		var m = classes.get(c); if (m != null || !(c.startsWith("java/") || c.startsWith("jdk/") || c.startsWith("j2llvm/rt/") || c.startsWith("j2n/"))) return m;
		var b = heap || c.equals(STRING) || c.equals(CHARACTER) ? tjdk(c) : file(c); if (b == null) b = heap ? file(c) : tjdk(c); if (b != null) classes.put(c, m = ClassFile.of().parse(b));
		return m;
	}
	private static final Pattern OURS = Pattern.compile("tjdk/java/((?:[a-z]+/)*)T([A-Z])");
	/** The class of our own library that stands for one of the JDK, under the JDK's name. */
	private byte[] tjdk(String c) {
		var at = c.lastIndexOf('/') + 1; var b = file("tjdk/" + c.substring(0, at) + "T" + c.substring(at)); if (b == null) return null;
		ours.add(c); return Names.renamed(b, s -> s.contains("tjdk/") ? OURS.matcher(s).replaceAll("java/$1$2") : s);
	}
	static String simpleOf(String dotted) { return dotted.substring(dotted.lastIndexOf('.') + 1); }
	/** Where the JVM finds a class. */
	String real(String c) { var d = dotted(c); if (!ours.contains(c)) return d; var at = d.lastIndexOf('.') + 1; return "tjdk." + d.substring(0, at) + "T" + d.substring(at); }
	boolean starts(String c) { var m = get(c); return m != null && m.methods().stream().anyMatch(x -> x.methodName().equalsString("<clinit>")); }
	/** A class's name as its source has it, "" when it has none. */
	String simple(String c) {
		var in = get(c).findAttribute(Attributes.innerClasses()).stream().flatMap(a -> a.classes().stream()).filter(i -> i.innerClass().asInternalName().equals(c)).findFirst().orElse(null);
		return in != null ? in.innerName().map(Utf8Entry::stringValue).orElse("") : ours.contains(c) || !c.contains("$$L") ? c.substring(c.lastIndexOf('/') + 1) : "";
	}
	private static byte[] file(String c) { try (var in = c.startsWith("java/") || c.startsWith("jdk/") ? ClassLoader.getPlatformClassLoader().getResourceAsStream(c + ".class") : World.class.getResourceAsStream("/" + c + ".class")) { return in == null ? null : in.readAllBytes(); } catch (IOException e) { throw new UncheckedIOException(e); } }

	void make(String c) { if (!made.contains(c)) made.add(c); }
	int id(String c) { return made.indexOf(c) + 1; }
	/** The classes in the order of their family, so that "is it a ..." is one comparison of two numbers where it can be. */
	void order() {
		var up = new HashMap<String, String>();
		for (var c : made) { var line = new StringBuilder(); for (var k = c; k != null; k = superOf(k)) line.insert(0, k + "\0"); up.put(c, line.toString()); }
		made.sort(Comparator.comparing(up::get));
	}
	boolean isInterface(String c) { var m = get(c); return m != null && m.flags().has(AccessFlag.INTERFACE); }
	boolean isEnum(String c) { return supers(c).contains(ENUM); }
	/** A class that says how to call a C function: a reference to it is the address of that function. */
	boolean function(String c) { return supers(c).contains(FUNCTION); }
	/** Java objects and C pointers have other rules for == and null; code that came with TeaVM's names keeps TeaVM's meaning. */
	boolean strict(String owner) { return !theirs.contains(owner); }
	/** The enum that a constant with a body of its own belongs to. */
	String enumOf(String c) { var up = superOf(c); return up == null || up.equals(ENUM) ? c : enumOf(up); }
	String superOf(String c) { if (c.equals(OBJECT)) return null; if (c.startsWith("[")) return OBJECT; var m = get(c); return m == null ? null : m.superclass().map(ClassEntry::asInternalName).orElse(null); }

	Set<String> supers(String c) {
		var known = supers.get(c); if (known != null) return known;
		var all = new LinkedHashSet<String>(); all.add(c);
		var m = c.equals(OBJECT) ? null : get(c);
		if (c.startsWith("[")) { all.addAll(List.of("java/lang/Cloneable", "java/io/Serializable")); var of = part(c); if (of != null) supers(of).forEach(k -> all.add("[" + desc(k).descriptorString())); }
		if (m != null) { m.superclass().ifPresent(s -> all.addAll(supers(s.asInternalName()))); for (var i : m.interfaces()) all.addAll(supers(i.asInternalName())); }
		all.add(OBJECT); supers.put(c, all); return all;
	}

	/** A class as the programmer knows it. */
	String title(String c) { return c.contains("$L") ? "the lambda at " + source(c) + ":" + line(c) : dotted(c); }
	private int line(String c) {
		return get(c).methods().getFirst().code().orElseThrow().elementStream().filter(LineNumber.class::isInstance).map(e -> ((LineNumber) e).line()).findFirst().orElse(0);
	}

	/** The method that runs for an object of class c: the class and its parents first, then the most specific default method. */
	Method resolve(String c, String sig) {
		for (var k = c; k != null; k = superOf(k)) { var m = own(k, sig); if (m != null && (m.model().code().isPresent() || m.is(AccessFlag.NATIVE))) return m; }
		Method best = null;
		for (var i : supers(c)) if (isInterface(i)) {
			var m = own(i, sig); if (m != null && m.model().code().isPresent() && (best == null || supers(i).contains(best.owner()))) best = m;
		}
		return best;
	}
	private Method own(String c, String sig) {
		var k = get(c);
		if (k == null) return null;
		var m0 = methods.computeIfAbsent(c, _ -> { var r = new HashMap<String, Method>(); for (var m : k.methods()) { var t = new Method(c, m); r.putIfAbsent(t.sig(), t); } return r; }).get(sig); if (m0 != null) return m0;
		if (!ours.contains(c) || !BOXES.contains(c) && !Compiler.PURE.contains(c) && !isInterface(c)) return null;          // a number class, an interface or Objects of tjdk holds only what differs from the JDK's
		for (var m : jdk.computeIfAbsent(c, x -> ClassFile.of().parse(file(x))).methods()) if (sig.equals(m.methodName().stringValue() + m.methodType().stringValue())) {
			var t = new Method(c, m); methods.get(c).put(sig, t); return t;
		}
		return null;
	}

	Kind kind(String c) {
		if (c == null) return Kind.NUMBER;
		if (c.equals("null")) return Kind.NULL; if (heap) return c.equals(ADDRESS) || function(c) ? Kind.POINTER : Kind.OBJECT;
		if (c.startsWith("[")) return Kind.TABLE;
		if (c.equals(ADDRESS) || function(c)) return Kind.POINTER;
		if (c.equals(STRING) || c.equals("java/lang/CharSequence")) return Kind.TEXT;
		return c.equals(BUILDER) || supers(c).contains(THROWABLE) ? Kind.THROWN : Kind.VALUE;
	}
	Kind kind(Ty t) { return kind(t.cls); }

	/** True for a class whose objects can change after they are made: such an object may never be copied. */
	boolean changing(String c) {
		if (kind(c) != Kind.VALUE || isInterface(c) || c.equals(OBJECT) || c.equals(RECORD) || isEnum(c) || BOXES.contains(c)) return false;
		var known = changing.get(c); if (known != null) return known;
		changing.put(c, false);
		var r = classes.keySet().stream().toList().stream().filter(k -> supers(k).contains(c) || supers(c).contains(k)).anyMatch(k -> fields(k).anyMatch(f -> !f.flags().has(AccessFlag.FINAL) || changing(name(f.fieldTypeSymbol()))));
		changing.put(c, r); return r;
	}
	Stream<FieldModel> fields(String c) { var m = get(c); return m == null ? Stream.empty() : m.fields().stream().filter(f -> !f.flags().has(AccessFlag.STATIC)); }

	/** The internal name of a class, the descriptor of an array, null for a number. */
	static String name(ClassDesc d) { var s = d.descriptorString(); return d.isPrimitive() ? null : d.isArray() ? s : s.substring(1, s.length() - 1); }
	/** The class of an array's elements, null for numbers. */
	static String part(String array) { return name(ClassDesc.ofDescriptor(array.substring(1))); }
	static String dotted(String c) { return c.replace('/', '.'); }
	static ClassDesc desc(String c) { return c.startsWith("[") ? ClassDesc.ofDescriptor(c) : ClassDesc.ofInternalName(c); }
}
