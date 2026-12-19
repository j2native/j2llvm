package org.teavm.interop;

/** The parent of every class that says how a C function is called. */
public abstract class Function {
	public static <T extends Function> T get(Class<T> type, Class<?> owner, String method) { throw new UnsupportedOperationException(); }
}
