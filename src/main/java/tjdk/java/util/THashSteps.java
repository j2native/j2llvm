package tjdk.java.util;

import java.util.*;

/** Walks over the entries of a hash map; the three views take what they need of each. */
abstract class THashSteps<K, V, T> implements Iterator<T> {
	private final THashMap<K, V> map;
	private THashNode<K, V> next, last;
	private int seen;
	THashSteps(THashMap<K, V> map) { this.map = map; next = map.first(); seen = map.changes; }

	abstract T part(THashNode<K, V> e);
	@Override public boolean hasNext() { return next != null; }
	@Override public T next() { if (map.changes != seen) throw new ConcurrentModificationException(); if (next == null) throw new NoSuchElementException(); last = next; next = map.after(last); return part(last); }
	@Override public void remove() { if (last == null) throw new IllegalStateException(); if (map.changes != seen) throw new ConcurrentModificationException(); map.take(last.key); last = null; seen = map.changes; }
}
