package tjdk.java.util;

import java.util.*;

/** A part of a list, seen as a list: changes go through. */
final class TSubList<E> extends TAbstractList<E> {
	private final TAbstractList<E> all;
	private final int from;
	private int n;
	TSubList(TAbstractList<E> all, int from, int n) { this.all = all; this.from = from; this.n = n; modCount = all.modCount; }

	private void same() { if (all.modCount != modCount) throw new ConcurrentModificationException(); }
	@Override public int size() { same(); return n; }
	@Override public E get(int i) { inside(i, n); same(); return all.get(from + i); }
	@Override public E set(int i, E e) { inside(i, n); same(); return all.set(from + i, e); }
	@Override public void add(int i, E e) { place(i, n); same(); all.add(from + i, e); modCount = all.modCount; n++; }
	@Override public E remove(int i) { inside(i, n); same(); var e = all.remove(from + i); modCount = all.modCount; n--; return e; }
	@Override protected void removeRange(int a, int b) { same(); all.removeRange(from + a, from + b); modCount = all.modCount; n -= b - a; }
}
