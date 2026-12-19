package tjdk.java.util;

import java.util.*;

/** A list that can only be read through this view. */
final class TListView<E> extends TAbstractList<E> {
	private final List<? extends E> all;
	TListView(List<? extends E> all) { this.all = Objects.requireNonNull(all); }

	@Override public int size() { return all.size(); }
	@Override public E get(int i) { return all.get(i); }
	private static UnsupportedOperationException no() { return new UnsupportedOperationException(); }
	@Override public boolean remove(Object o) { throw no(); }
	@Override public boolean addAll(Collection<? extends E> c) { throw no(); }
	@Override public boolean addAll(int i, Collection<? extends E> c) { throw no(); }
	@Override public boolean removeAll(Collection<?> c) { throw no(); }
	@Override public boolean retainAll(Collection<?> c) { throw no(); }
	@Override public void clear() { throw no(); }
	@Override public void sort(Comparator<? super E> by) { throw no(); }
}
