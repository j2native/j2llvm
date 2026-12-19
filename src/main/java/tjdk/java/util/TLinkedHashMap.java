package tjdk.java.util;

import java.util.*;

/** A hash map that gives its entries in the order in which the keys came. */
public class TLinkedHashMap<K, V> extends THashMap<K, V> {
	private THashNode<K, V> first, last;
	private boolean byUse;

	public TLinkedHashMap() { }
	public TLinkedHashMap(int room) { super(room); }
	public TLinkedHashMap(int room, float load) { super(room, load); }
	public TLinkedHashMap(int room, float load, boolean byUse) { super(room, load); this.byUse = byUse; }
	public TLinkedHashMap(Map<? extends K, ? extends V> m) { putAll(m); }

	protected boolean removeEldestEntry(Map.Entry<K, V> e) { return false; }
	private void link(THashNode<K, V> e) { e.before = last; e.after = null; if (last == null) first = e; else last.after = e; last = e; }
	@Override void made(THashNode<K, V> e) { link(e); }
	@Override void gone(THashNode<K, V> e) { if (e.before == null) first = e.after; else e.before.after = e.after; if (e.after == null) last = e.before; else e.after.before = e.before; }
	@Override void used(THashNode<K, V> e) { if (!byUse || e == last) return; changes++; gone(e); link(e); }
	@Override void emptied() { first = last = null; }
	@Override THashNode<K, V> first() { return first; }
	@Override THashNode<K, V> after(THashNode<K, V> e) { return e.after; }
	@Override public V put(K k, V v) { var n = size(); var old = super.put(k, v); if (size() > n && removeEldestEntry(first)) take(first.key); return old; }
	@Override public Object clone() { return new TLinkedHashMap<>(this); }
}
