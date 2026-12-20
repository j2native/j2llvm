package j2n;

import java.lang.annotation.*;

/** A static method that C can call, under this name. It takes and returns numbers and Address. */
@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.METHOD)
public @interface Export { String name(); }
