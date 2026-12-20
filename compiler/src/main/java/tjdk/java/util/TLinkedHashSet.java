package tjdk.java.util;

import java.util.*;

/** A hash set that gives its elements in the order in which they came. */
public class TLinkedHashSet<E> extends THashSet<E> {
	public TLinkedHashSet() { super(new TLinkedHashMap<>()); }
	public TLinkedHashSet(int room) { super(new TLinkedHashMap<>(room)); }
	public TLinkedHashSet(Collection<? extends E> c) { this(); addAll(c); }
	@Override public Object clone() { return new TLinkedHashSet<>(this); }
}
