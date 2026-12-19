package tjdk.java.util;

import java.util.*;

/** The keys of a map, seen as a set. */
final class THashKeys<K, V> extends TAbstractSet<K> {
	private final THashMap<K, V> map;
	THashKeys(THashMap<K, V> map) { this.map = map; }
	@Override public int size() { return map.size(); }
	@Override public void clear() { map.clear(); }
	@Override public Iterator<K> iterator() { return new THashSteps<K, V, K>(map) { @Override K part(THashNode<K, V> e) { return e.key; } }; }
	@Override public boolean contains(Object k) { return map.containsKey(k); }
	@Override public boolean remove(Object k) { return map.take(k) != null; }
}
