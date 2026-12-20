package j2llvm;

import module java.base;
import java.lang.classfile.Attributes;

/** A method with a body, in the class that declares it. */
final class Method {
	private final String owner, name, sig, key; private final MethodModel model; private final MethodTypeDesc desc;

	Method(String owner, MethodModel model) {
		this.owner = owner; this.model = model; name = model.methodName().stringValue(); sig = name + model.methodType().stringValue(); key = owner + "." + sig; desc = model.methodTypeSymbol();
	}
	String owner() { return owner; }
	MethodModel model() { return model; }
	String name() { return name; }
	String sig() { return sig; }
	String key() { return key; }
	String symbol() { return "@\"" + key + "\""; }
	MethodTypeDesc desc() { return desc; }
	boolean is(AccessFlag f) { return model.flags().has(f); }

	/** The name given by an annotation such as @Export(name = "x"), or null. */
	String named(String annotation) { return named(annotation, "name"); }
	String named(String annotation, String key) { return said(annotation, key) instanceof AnnotationValue.OfString s ? s.stringValue() : null; }
	/** Whether it is marked @Export(critical = true). A class file that does not mention it, as one with TeaVM's annotation, says no. */
	boolean critical() { return said(Doors.EXPORT, "critical") instanceof AnnotationValue.OfBoolean b && b.booleanValue(); }
	private AnnotationValue said(String annotation, String key) {
		return model.findAttribute(Attributes.runtimeVisibleAnnotations()).stream().flatMap(a -> a.annotations().stream())
			.filter(a -> a.className().equalsString("L" + annotation + ";")).flatMap(a -> a.elements().stream())
			.filter(e -> e.name().equalsString(key)).map(AnnotationElement::value).findFirst().orElse(null);
	}
}
