package j2n;

import java.lang.annotation.*;

/** A static method that C can call, under this name. It takes and returns numbers and Address. */
@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.METHOD)
public @interface Export {
	String name();
	/**
	 * For a function that is done in well under a millisecond and is called from the JVM very often, or with Java arrays. The bindings then call it without
	 * telling the JVM that the thread has left Java. That makes the call cheaper, and a Java array is passed as it is, with no copy: MemorySegment.ofArray(array).
	 * In return the garbage collector, and with it every thread that needs it, waits until the function is back. So it must not wait for anything, and it must
	 * not call back into Java, not even through a C function that it calls: that ends the JVM. A call through an address is refused for this reason.
	 * Whoever calls the function from C notices nothing.
	 */
	boolean critical() default false;
}
