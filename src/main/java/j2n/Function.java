package j2n;

/**
 * The parent of every class that says how a C function is called: an abstract class with one abstract method over numbers and Address.
 * A reference to such a class is the address of a C function: {@code ((AddFn) (Object) address).call(1, 2)} calls it.
 * On the JVM this needs {@link Loader}.
 */
public abstract class Function {
	long at;

	/** A static Java method as a C function, for C code that calls back. */
	public static <T extends Function> T get(Class<T> type, Class<?> owner, String method) { return Bind.back(type, owner, method); }
}
