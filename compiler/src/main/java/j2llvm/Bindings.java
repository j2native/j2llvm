package j2llvm;

import module java.base;
import javax.lang.model.SourceVersion;
import java.lang.classfile.Attributes;

/** The Java side of a library: for every class with exported methods one more class, whose methods call the compiled ones. They have the same names and types, so a wrong call does not compile. */
final class Bindings {
	/**
	 * Stands for the exported functions, their types and which of them are critical: the library has a name made of it, and the bindings look for that name.
	 * The machine code of a critical function is no other, but a library from before the word was there may still call back into Java, which a critical call must not.
	 */
	static String mark(Map<String, Method> exports) { return Toolchain.sha(exports.entrySet().stream().map(e -> e.getKey() + e.getValue().desc().descriptorString() + (e.getValue().critical() ? " critical" : "")).sorted().collect(Collectors.joining("\n")).getBytes(StandardCharsets.UTF_8)).substring(0, 16); }

	/** What a library is called, from its file: shapes for shapes.dll and libshapes.so. */
	static String name(Path library) { var n = library.getFileName().toString(); var dot = n.indexOf('.', 1); n = dot < 0 ? n : n.substring(0, dot); return n.startsWith("lib") && n.length() > 3 ? n.substring(3) : n; }

	/** Writes the classes below this folder and gives their names. */
	static List<String> write(World w, Map<String, Method> exports, String library, Path folder) throws IOException {
		var all = new TreeMap<String, SequencedMap<String, Method>>(); exports.forEach((n, m) -> all.computeIfAbsent(m.owner(), _ -> new LinkedHashMap<>()).put(n, m)); var r = new ArrayList<String>();
		for (var c : all.entrySet()) {
			var at = c.getKey().lastIndexOf('/'); var pack = at < 0 ? "" : World.dotted(c.getKey().substring(0, at)); var name = c.getKey().substring(at + 1).replace('$', '_') + "Native";
			var file = folder.resolve(at < 0 ? "" : c.getKey().substring(0, at)).resolve(name + ".java"); Files.createDirectories(file.getParent()); r.add(pack.isEmpty() ? name : pack + "." + name);
			var text = text(w, c.getKey(), c.getValue(), library, mark(exports), pack, name); if (!Files.exists(file) || !Files.readString(file).equals(text)) Files.writeString(file, text);
		}
		return r;
	}
	private static String text(World w, String c, SequencedMap<String, Method> exports, String library, String mark, String pack, String name) {
		var s = new StringJoiner("\n", "", "\n"); if (!pack.isEmpty()) s.add("package " + pack + ";").add("");
		s.add("import java.lang.foreign.*;").add("import java.lang.invoke.MethodHandle;").add("import static java.lang.foreign.ValueLayout.*;").add("");
		s.add("/** The compiled methods of {@code " + World.dotted(c).replace('$', '.') + "}, in the library '" + library + "'. Written by j2llvm from the class file: do not edit. */").add("public final class " + name + " {");
		s.add("\tprivate static final j2n.Library LIBRARY = j2n.Library.of(\"" + library + "\", \"" + mark + "\", " + name + ".class);"); var constants = new HashSet<>(Set.of("LIBRARY"));
		exports.forEach((n, m) -> method(w, n, m, constants, s)); return s.add("").add("\tprivate " + name + "() { }").add("}").toString();
	}
	private static void method(World w, String export, Method m, Set<String> constants, StringJoiner s) {
		var d = m.desc(); var none = d.returnType().equals(ConstantDescs.CD_void); var layouts = d.parameterList().stream().map(Bindings::layout).collect(Collectors.joining(", "));
		var constant = export.replaceAll("\\W", "_").toUpperCase(Locale.ROOT); if (!SourceVersion.isName(constant)) constant = "F_" + constant; while (!constants.add(constant)) constant += "_";
		var names = names(m, constant); var params = IntStream.range(0, names.size()).mapToObj(i -> java(d.parameterType(i)) + " " + names.get(i)).collect(Collectors.joining(", "));
		s.add("").add("\tprivate static final MethodHandle " + constant + " = LIBRARY." + (m.critical() ? "critical" : "function") + "(\"" + export + "\", " + (none ? "FunctionDescriptor.ofVoid(" + layouts : "FunctionDescriptor.of(" + layout(d.returnType()) + (layouts.isEmpty() ? "" : ", " + layouts)) + "));");
		var line = m.model().code().stream().flatMap(b -> b.elementStream()).filter(LineNumber.class::isInstance).mapToInt(e -> ((LineNumber) e).line()).findFirst().orElse(0);
		s.add("\t/** {@code " + m.name() + "}, " + w.source(m.owner()) + ":" + line + (m.critical() ? ". A critical call: Java arrays may be passed, as MemorySegment.ofArray, and the garbage collector waits for it" : "") + " */").add("\tpublic static " + java(d.returnType()) + " " + m.name() + "(" + params + ") {");
		s.add("\t\ttry { " + (none ? "" : "return (" + java(d.returnType()) + ") ") + constant + ".invokeExact(" + String.join(", ", names) + "); } catch (Throwable t) { throw j2n.Library.failed(t); }").add("\t}");
	}
	/** The names of the parameters, as far as the class file has them. */
	private static List<String> names(Method m, String constant) {
		var n = m.desc().parameterCount(); var r = new ArrayList<String>(); var known = new HashMap<Integer, String>(); var given = m.model().findAttribute(Attributes.methodParameters()).map(a -> a.parameters()).orElse(List.of());
		m.model().code().flatMap(c -> c.findAttribute(Attributes.localVariableTable())).ifPresent(t -> t.localVariables().stream().filter(v -> v.startPc() == 0).forEach(v -> known.put(v.slot(), v.name().stringValue())));
		for (int i = 0, slot = 0; i < n; i++) {
			var name = i < given.size() && given.get(i).name().isPresent() ? given.get(i).name().get().stringValue() : known.getOrDefault(slot, "p" + i); slot += TypeKind.from(m.desc().parameterType(i)).slotSize();
			if (!SourceVersion.isIdentifier(name) || SourceVersion.isKeyword(name) || name.equals(constant)) name = "p" + i; while (r.contains(name)) name += "_"; r.add(name);
		}
		return r;
	}
	private static String layout(ClassDesc d) { return d.isPrimitive() ? "JAVA_" + d.displayName().toUpperCase(Locale.ROOT) : "ADDRESS"; }
	private static String java(ClassDesc d) { return d.isPrimitive() ? d.displayName() : "MemorySegment"; }
}
