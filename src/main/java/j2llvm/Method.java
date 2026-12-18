package j2llvm;

import module java.base;
import java.lang.classfile.Attributes;

/** A method with a body, in the class that declares it. */
record Method(String owner, MethodModel model) {
	String name() { return model.methodName().stringValue(); }
	String sig() { return name() + model.methodType().stringValue(); }
	String key() { return owner + "." + sig(); }
	String symbol() { return "@\"" + key() + "\""; }
	MethodTypeDesc desc() { return model.methodTypeSymbol(); }
	boolean is(AccessFlag f) { return model.flags().has(f); }

	/** The name given by an annotation such as @Export(name = "x"), or null. */
	String named(String annotation) {
		return model.findAttribute(Attributes.runtimeVisibleAnnotations()).stream().flatMap(a -> a.annotations().stream())
			.filter(a -> a.className().equalsString("L" + annotation + ";")).flatMap(a -> a.elements().stream())
			.filter(e -> e.name().equalsString("name")).map(e -> ((AnnotationValue.OfString) e.value()).stringValue()).findFirst().orElse(null);
	}
}
