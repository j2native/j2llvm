package tjdk.java.util;

import java.util.*;

final class THashNode<K, V> implements Map.Entry<K, V> {
	final int hash;
	final K key;
	V value;
	THashNode<K, V> next, before, after;          // the last two for a map that keeps the order in which its keys came
	THashNode(int hash, K key, V value) { this.hash = hash; this.key = key; this.value = value; }

	@Override public K getKey() { return key; }
	@Override public V getValue() { return value; }
	@Override public V setValue(V v) { var old = value; value = v; return old; }
	@Override public boolean equals(Object o) { return o == this || o instanceof Map.Entry<?, ?> e && Objects.equals(key, e.getKey()) && Objects.equals(value, e.getValue()); }
	@Override public int hashCode() { return Objects.hashCode(key) ^ Objects.hashCode(value); }
	@Override public String toString() { return key + "=" + value; }
}
