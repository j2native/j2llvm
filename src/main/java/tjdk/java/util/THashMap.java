/*
 *  Copyright 2014 Alexey Andreev.
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *       http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 *
 *  From TeaVM's class library (org.teavm.classlib.java.util.THashMap). Changed for j2llvm's tjdk, 2026: the JDK's own interfaces, and entries in the order in which the JDK has them.
 */
package tjdk.java.util;

import java.util.*;
import java.util.function.*;

public class THashMap<K, V> extends TAbstractMap<K, V> implements Cloneable, java.io.Serializable {
	private THashNode<K, V>[] rows;
	private int limit, n;
	private final float load;
	int changes;

	public THashMap() { load = 0.75f; }
	public THashMap(int room) { if (room < 0) throw new IllegalArgumentException("Illegal initial capacity: " + room); load = 0.75f; limit = power(room); }
	public THashMap(int room, float load) {
		if (room < 0) throw new IllegalArgumentException("Illegal initial capacity: " + room); if (load <= 0 || load != load) throw new IllegalArgumentException("Illegal load factor: " + load);
		this.load = load; limit = power(room);
	}
	public THashMap(Map<? extends K, ? extends V> m) { this(); putAll(m); }
	static int room(int size, float load) { return (int) Math.ceil(size / (double) load); }
	/** The number of rows decides the order, so a map grows for many entries at once as the JDK's does. */
	@Override public void putAll(Map<? extends K, ? extends V> m) {
		var more = m.size(); if (more == 0) return; if (rows != null) while (more > limit && rows.length < 1 << 30) grow(); else if (room(more, load) > limit) limit = power(room(more, load));
		for (var e : m.entrySet()) put(e.getKey(), e.getValue());
	}
	private static int power(int n) { return n <= 1 ? 1 : n >= 1 << 30 ? 1 << 30 : Integer.highestOneBit(n - 1) << 1; }

	private static int hash(Object k) { if (k == null) return 0; var h = k.hashCode(); return h ^ h >>> 16; }
	private THashNode<K, V> find(Object k) {
		if (rows == null) return null; var h = hash(k);
		for (var e = rows[h & rows.length - 1]; e != null; e = e.next) if (e.hash == h && (e.key == k || k != null && k.equals(e.key))) return e; return null;
	}
	/** Twice the rows. Within a row everyone keeps the order, as in the JDK. */
	@SuppressWarnings("unchecked") private void grow() {
		var old = rows; var size = old == null ? limit > 0 ? limit : 16 : old.length * 2; rows = new THashNode[size]; limit = (int) Math.min(size * load, Integer.MAX_VALUE);
		if (old == null) return;
		for (var row : old) { THashNode<K, V> low = null, high = null; for (var e = row; e != null; ) { var next = e.next; e.next = null; if ((e.hash & old.length) == 0) { if (low == null) rows[e.hash & size - 1] = e; else low.next = e; low = e; } else { if (high == null) rows[e.hash & size - 1] = e; else high.next = e; high = e; } e = next; } }
	}
	private THashNode<K, V> add(K k, V v) {
		if (rows == null) grow(); var h = hash(k); var i = h & rows.length - 1; var e = new THashNode<>(h, k, v);
		if (rows[i] == null) rows[i] = e; else { var last = rows[i]; while (last.next != null) last = last.next; last.next = e; }
		changes++; made(e); if (++n > limit) grow(); return e;
	}
	/** What computeIfAbsent, compute and merge do in the JDK: they grow before they look, and a new key goes to the front of its row. */
	private void early() { if (rows == null || n > limit) grow(); }
	private void front(K k, V v) { var h = hash(k); var i = h & rows.length - 1; var e = new THashNode<>(h, k, v); e.next = rows[i]; rows[i] = e; changes++; n++; made(e); }
	THashNode<K, V> take(Object k) {
		var e = find(k); if (e == null) return null; var i = e.hash & rows.length - 1;
		if (rows[i] == e) rows[i] = e.next; else { var before = rows[i]; while (before.next != e) before = before.next; before.next = e.next; }
		changes++; n--; gone(e); return e;
	}
	/** For a map that keeps an order of its own. */
	void made(THashNode<K, V> e) { }
	void gone(THashNode<K, V> e) { }
	void used(THashNode<K, V> e) { }
	THashNode<K, V> first() { return row(0); }
	THashNode<K, V> after(THashNode<K, V> e) { return e.next != null ? e.next : row((e.hash & rows.length - 1) + 1); }
	private THashNode<K, V> row(int i) { if (rows != null) for (; i < rows.length; i++) if (rows[i] != null) return rows[i]; return null; }

	@Override public int size() { return n; }
	@Override public V get(Object k) { var e = find(k); if (e == null) return null; used(e); return e.value; }
	@Override public V getOrDefault(Object k, V other) { var e = find(k); if (e == null) return other; used(e); return e.value; }
	@Override public boolean containsKey(Object k) { return find(k) != null; }
	@Override public boolean containsValue(Object v) { for (var e = first(); e != null; e = after(e)) if (Objects.equals(v, e.value)) return true; return false; }
	@Override public V put(K k, V v) { var e = find(k); if (e == null) { add(k, v); return null; } var old = e.value; e.value = v; used(e); return old; }
	@Override public V putIfAbsent(K k, V v) { var e = find(k); if (e == null) { add(k, v); return null; } var old = e.value; if (old == null) e.value = v; used(e); return old; }
	@Override public V remove(Object k) { var e = take(k); return e == null ? null : e.value; }
	@Override public void clear() { changes++; if (rows != null) Arrays.fill(rows, null); n = 0; emptied(); }
	void emptied() { }
	private void same(int seen) { if (changes != seen) throw new ConcurrentModificationException(); }
	@Override public V computeIfAbsent(K k, Function<? super K, ? extends V> make) {
		Objects.requireNonNull(make); early(); var e = find(k); if (e != null && e.value != null) { used(e); return e.value; } var seen = changes; V v = make.apply(k);
		same(seen); if (v == null) return null; if (e == null) front(k, v); else { e.value = v; used(e); } return v;
	}
	@Override public V computeIfPresent(K k, BiFunction<? super K, ? super V, ? extends V> change) {
		Objects.requireNonNull(change); var e = find(k); if (e == null || e.value == null) return null; var seen = changes; V v = change.apply(k, e.value); same(seen);
		if (v == null) take(k); else { e.value = v; used(e); } return v;
	}
	@Override public V compute(K k, BiFunction<? super K, ? super V, ? extends V> change) {
		Objects.requireNonNull(change); early(); var e = find(k); var seen = changes; V v = change.apply(k, e == null ? null : e.value); same(seen);
		if (e == null) { if (v != null) front(k, v); } else if (v == null) take(k); else { e.value = v; used(e); } return v;
	}
	@Override public V merge(K k, V v, BiFunction<? super V, ? super V, ? extends V> both) {
		Objects.requireNonNull(both); Objects.requireNonNull(v); early(); var e = find(k); if (e == null) { front(k, v); return v; }
		if (e.value != null) { var seen = changes; v = both.apply(e.value, v); same(seen); } if (v == null) take(k); else { e.value = v; used(e); } return v;
	}
	@Override public void forEach(BiConsumer<? super K, ? super V> action) { Objects.requireNonNull(action); var seen = changes; for (var e = first(); e != null; e = after(e)) action.accept(e.key, e.value); same(seen); }
	@Override public void replaceAll(BiFunction<? super K, ? super V, ? extends V> change) { Objects.requireNonNull(change); var seen = changes; for (var e = first(); e != null; e = after(e)) e.value = change.apply(e.key, e.value); same(seen); }

	@Override public Set<K> keySet() { return new THashKeys<>(this); }
	@Override public Collection<V> values() { return new THashValues<>(this); }
	@Override public Set<Map.Entry<K, V>> entrySet() { return new THashEntries<>(this); }
	@Override public Object clone() { return new THashMap<>(this); }
}
