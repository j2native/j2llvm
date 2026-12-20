package j2n;

import java.lang.annotation.*;

/** A static native method that is the C function of this name, in the library that module names. */
@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.METHOD)
public @interface Import {
	String name();
	String module() default "";
	/**
	 * For a function that takes any number of arguments, as C writes with three dots: how many stand before the dots. It is 1 for {@code f(format, ...)}.
	 * For those of C's own library, such as printf, open and ioctl, this is known and need not be said.
	 */
	int variadic() default -1;
}
