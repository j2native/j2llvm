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
 *  From TeaVM's class library (org.teavm.classlib.java.util.TAbstractCollection). Changed for j2llvm's tjdk, 2026: the JDK's own interfaces, and shorter.
 */
package tjdk.java.util;

import java.util.*;

public abstract class TAbstractCollection<E> implements Collection<E> {
	protected TAbstractCollection() { }

	@Override public boolean isEmpty() { return size() == 0; }
	@Override public boolean contains(Object o) { for (var e : this) if (Objects.equals(o, e)) return true; return false; }
	@Override public Object[] toArray() { return toArray(new Object[size()]); }
	@Override @SuppressWarnings("unchecked") public <T> T[] toArray(T[] a) {
		var n = size(); if (a.length < n) a = j2llvm.rt.Here.like(a, n); var i = 0; for (var e : this) a[i++] = (T) e; if (i < a.length) a[i] = null; return a;
	}
	@Override public boolean add(E e) { throw new UnsupportedOperationException(); }
	@Override public boolean remove(Object o) { for (var i = iterator(); i.hasNext(); ) if (Objects.equals(o, i.next())) { i.remove(); return true; } return false; }
	@Override public boolean containsAll(Collection<?> c) { for (var e : c) if (!contains(e)) return false; return true; }
	@Override public boolean addAll(Collection<? extends E> c) { var r = false; for (var e : c) r |= add(e); return r; }
	@Override public boolean removeAll(Collection<?> c) { return keep(c, false); }
	@Override public boolean retainAll(Collection<?> c) { return keep(c, true); }
	private boolean keep(Collection<?> c, boolean inside) { Objects.requireNonNull(c); var r = false; for (var i = iterator(); i.hasNext(); ) if (c.contains(i.next()) != inside) { i.remove(); r = true; } return r; }
	@Override public void clear() { for (var i = iterator(); i.hasNext(); ) { i.next(); i.remove(); } }
	@Override public String toString() {
		var i = iterator(); if (!i.hasNext()) return "[]"; var s = new StringBuilder().append('[');
		while (true) { var e = i.next(); s.append(e == this ? "(this Collection)" : String.valueOf(e)); if (!i.hasNext()) return s.append(']').toString(); s.append(", "); }
	}
}
