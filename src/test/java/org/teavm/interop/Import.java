package org.teavm.interop;

import java.lang.annotation.*;

@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.METHOD)
public @interface Import { String name(); String module() default ""; }
