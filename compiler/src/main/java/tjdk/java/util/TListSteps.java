package tjdk.java.util;

import java.util.*;

/** The iterator of every list here, in both directions. */
final class TListSteps<E> implements ListIterator<E> {
	private final TAbstractList<E> list;
	private int at, last = -1, seen;
	TListSteps(TAbstractList<E> list, int at) { this.list = list; this.at = at; seen = list.modCount; }

	private void same() { if (list.modCount != seen) throw new ConcurrentModificationException(); }
	@Override public boolean hasNext() { return at != list.size(); }
	@Override public E next() { same(); if (at >= list.size()) throw new NoSuchElementException(); var e = list.get(at); last = at++; return e; }
	@Override public boolean hasPrevious() { return at != 0; }
	@Override public E previous() { same(); if (at <= 0) throw new NoSuchElementException(); last = --at; return list.get(at); }
	@Override public int nextIndex() { return at; }
	@Override public int previousIndex() { return at - 1; }
	@Override public void remove() { if (last < 0) throw new IllegalStateException(); same(); list.remove(last); at = last; last = -1; seen = list.modCount; }
	@Override public void set(E e) { if (last < 0) throw new IllegalStateException(); same(); list.set(last, e); }
	@Override public void add(E e) { same(); list.add(at++, e); last = -1; seen = list.modCount; }
}
