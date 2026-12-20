package j2llvm;

import module java.base;
import j2n.Names;
import java.lang.classfile.Attributes;

/** C functions that take any number of arguments, as printf(format, ...) does. What stands in the place of the dots travels another way than what stands before them, on Apple's ARM64 always and on Windows when it is a double. */
final class Dots {
	/** How many parameters stand before the dots, or -1 for a function without any. */
	static int before(Method m) {
		var name = m.named(Compiler.IMPORT); if (name == null) return -1; var module = Objects.requireNonNullElse(m.named(Compiler.IMPORT, "module"), ""); var all = m.desc().parameterCount();
		var said = m.model().findAttribute(Attributes.runtimeVisibleAnnotations()).stream().flatMap(a -> a.annotations().stream()).filter(a -> a.className().equalsString("L" + Compiler.IMPORT + ";")).flatMap(a -> a.elements().stream()).filter(e -> e.name().equalsString("variadic")).mapToInt(e -> ((AnnotationValue.OfInt) e.value()).intValue()).findFirst().orElse(-1);
		if (said > all) throw new Refusal(Rule.UNSUPPORTED, "variadic = " + said + " for " + World.dotted(m.owner()) + "." + m.name() + ", which has " + all + " parameters"); if (said >= 0) return said; var known = Names.dots(name, module); return known > all ? -1 : known;
	}
}
