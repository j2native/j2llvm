package tjdk.java.util;

import java.util.*;

/** The methods of java.util.List that make a list; the others come from the JDK's own interface. */
public interface TList<E> extends SequencedCollection<E> {
	private static <E> List<E> fixed(Object... all) { return new TFixedList<>(all); }
	@SuppressWarnings("unchecked") static <E> List<E> copyOf(Collection<? extends E> c) { return c instanceof TFixedList<? extends E> l ? (List<E>) l : new TFixedList<>(c.toArray()); }
	static <E> List<E> of() { return fixed(); }
	@SafeVarargs static <E> List<E> of(E... all) { return fixed(all.clone()); }
	static <E> List<E> of(E e1) { return fixed((Object) e1); }
	static <E> List<E> of(E e1, E e2) { return fixed(e1, e2); }
	static <E> List<E> of(E e1, E e2, E e3) { return fixed(e1, e2, e3); }
	static <E> List<E> of(E e1, E e2, E e3, E e4) { return fixed(e1, e2, e3, e4); }
	static <E> List<E> of(E e1, E e2, E e3, E e4, E e5) { return fixed(e1, e2, e3, e4, e5); }
	static <E> List<E> of(E e1, E e2, E e3, E e4, E e5, E e6) { return fixed(e1, e2, e3, e4, e5, e6); }
	static <E> List<E> of(E e1, E e2, E e3, E e4, E e5, E e6, E e7) { return fixed(e1, e2, e3, e4, e5, e6, e7); }
	static <E> List<E> of(E e1, E e2, E e3, E e4, E e5, E e6, E e7, E e8) { return fixed(e1, e2, e3, e4, e5, e6, e7, e8); }
	static <E> List<E> of(E e1, E e2, E e3, E e4, E e5, E e6, E e7, E e8, E e9) { return fixed(e1, e2, e3, e4, e5, e6, e7, e8, e9); }
	static <E> List<E> of(E e1, E e2, E e3, E e4, E e5, E e6, E e7, E e8, E e9, E e10) { return fixed(e1, e2, e3, e4, e5, e6, e7, e8, e9, e10); }
}
