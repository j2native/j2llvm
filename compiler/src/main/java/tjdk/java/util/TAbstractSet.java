package tjdk.java.util;

import java.util.*;

public abstract class TAbstractSet<E> extends TAbstractCollection<E> implements Set<E> {
	protected TAbstractSet() { }
	@Override public boolean equals(Object o) { return o == this || o instanceof Set<?> s && s.size() == size() && containsAll(s); }
	@Override public int hashCode() { var h = 0; for (var e : this) h += Objects.hashCode(e); return h; }
}
