package tjdk.java.util;

import java.util.*;

/** The values of a map. */
final class THashValues<K, V> extends TAbstractCollection<V> {
	private final THashMap<K, V> map;
	THashValues(THashMap<K, V> map) { this.map = map; }
	@Override public int size() { return map.size(); }
	@Override public void clear() { map.clear(); }
	@Override public Iterator<V> iterator() { return new THashSteps<K, V, V>(map) { @Override V part(THashNode<K, V> e) { return e.value; } }; }
	@Override public boolean contains(Object v) { return map.containsValue(v); }
}
