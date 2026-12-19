package tjdk.java.util;

import java.util.*;

/** The entries of a map, seen as a set. */
final class THashEntries<K, V> extends TAbstractSet<Map.Entry<K, V>> {
	private final THashMap<K, V> map;
	THashEntries(THashMap<K, V> map) { this.map = map; }
	@Override public int size() { return map.size(); }
	@Override public void clear() { map.clear(); }
	@Override public Iterator<Map.Entry<K, V>> iterator() { return new THashSteps<K, V, Map.Entry<K, V>>(map) { @Override Map.Entry<K, V> part(THashNode<K, V> e) { return e; } }; }
	@Override public boolean contains(Object o) { return o instanceof Map.Entry<?, ?> e && map.containsKey(e.getKey()) && Objects.equals(map.get(e.getKey()), e.getValue()); }
	@Override public boolean remove(Object o) { return contains(o) && map.take(((Map.Entry<?, ?>) o).getKey()) != null; }
}
