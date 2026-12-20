package tjdk.java.util;

import java.util.*;

/** What List.of gives: it cannot be changed, and holds no null. */
final class TFixedList<E> extends TAbstractList<E> implements RandomAccess {
	private final Object[] all;
	TFixedList(Object[] all) { for (var e : all) Objects.requireNonNull(e); this.all = all; }

	@Override public int size() { return all.length; }
	@Override @SuppressWarnings("unchecked") public E get(int i) { if (i < 0 || i >= all.length) throw new ArrayIndexOutOfBoundsException("Index " + i + " out of bounds for length " + all.length); return (E) all[i]; }
	@Override public int indexOf(Object o) { return super.indexOf(Objects.requireNonNull(o)); }
	@Override public int lastIndexOf(Object o) { return super.lastIndexOf(Objects.requireNonNull(o)); }
	@Override public boolean contains(Object o) { return indexOf(o) >= 0; }
	private static UnsupportedOperationException no() { return new UnsupportedOperationException(); }
	@Override public boolean add(E e) { throw no(); }
	@Override public boolean remove(Object o) { throw no(); }
	@Override public boolean addAll(Collection<? extends E> c) { throw no(); }
	@Override public boolean addAll(int i, Collection<? extends E> c) { throw no(); }
	@Override public boolean removeAll(Collection<?> c) { throw no(); }
	@Override public boolean retainAll(Collection<?> c) { throw no(); }
	@Override public void clear() { throw no(); }
	@Override public void sort(Comparator<? super E> by) { throw no(); }
	@Override public Object[] toArray() { return all.clone(); }
}
