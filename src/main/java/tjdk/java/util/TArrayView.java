package tjdk.java.util;

import java.util.*;

/** What Arrays.asList gives: an array, seen as a list of a fixed length. */
final class TArrayView<E> extends TAbstractList<E> implements RandomAccess {
	private final E[] all;
	TArrayView(E[] all) { this.all = Objects.requireNonNull(all); }
	@Override public int size() { return all.length; }
	@Override public E get(int i) { return all[i]; }
	@Override public E set(int i, E e) { var old = all[i]; all[i] = e; return old; }
}
