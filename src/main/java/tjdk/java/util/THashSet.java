package tjdk.java.util;

import java.util.*;

/** The keys of a hash map. */
public class THashSet<E> extends TAbstractSet<E> implements Cloneable, java.io.Serializable {
	private static final Object HERE = new Object();
	private final THashMap<E, Object> map;

	public THashSet() { this(new THashMap<>()); }
	public THashSet(int room) { this(new THashMap<>(room)); }
	public THashSet(int room, float load) { this(new THashMap<>(room, load)); }
	public THashSet(Collection<? extends E> c) { this(new THashMap<>(THashMap.room(Math.max(c.size(), 12), .75f))); addAll(c); }
	THashSet(THashMap<E, Object> map) { this.map = map; }

	@Override public int size() { return map.size(); }
	@Override public boolean contains(Object o) { return map.containsKey(o); }
	@Override public boolean add(E e) { return map.put(e, HERE) == null; }
	@Override public boolean remove(Object o) { return map.remove(o) != null; }
	@Override public void clear() { map.clear(); }
	@Override public Iterator<E> iterator() { return map.keySet().iterator(); }
	@Override public Object clone() { return new THashSet<>(this); }
}
