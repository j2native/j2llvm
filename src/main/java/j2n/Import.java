package j2n;

import java.lang.annotation.*;

/** A static native method that is the C function of this name. On the JVM, with {@link Loader}, module names the library it is in. */
@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.METHOD)
public @interface Import { String name(); String module() default ""; }
