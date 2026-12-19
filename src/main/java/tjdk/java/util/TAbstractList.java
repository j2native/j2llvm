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
 *  From TeaVM's class library (org.teavm.classlib.java.util.TAbstractList). Changed for j2llvm's tjdk, 2026: the JDK's own interfaces, its messages, and shorter.
 */
package tjdk.java.util;

import java.util.*;

public abstract class TAbstractList<E> extends TAbstractCollection<E> implements List<E> {
	protected transient int modCount;
	protected TAbstractList() { }

	@Override public boolean add(E e) { add(size(), e); return true; }
	@Override public void add(int i, E e) { throw new UnsupportedOperationException(); }
	@Override public E set(int i, E e) { throw new UnsupportedOperationException(); }
	@Override public E remove(int i) { throw new UnsupportedOperationException(); }
	@Override public int indexOf(Object o) { for (int i = 0, n = size(); i < n; i++) if (Objects.equals(o, get(i))) return i; return -1; }
	@Override public int lastIndexOf(Object o) { for (int i = size() - 1; i >= 0; i--) if (Objects.equals(o, get(i))) return i; return -1; }
	@Override public void clear() { removeRange(0, size()); }
	@Override public boolean addAll(int at, Collection<? extends E> c) { place(at, size()); for (var e : c) add(at++, e); return !c.isEmpty(); }
	protected void removeRange(int from, int to) { for (int i = from; i < to; i++) remove(from); }

	static void inside(int i, int n) { if (i < 0 || i >= n) throw new IndexOutOfBoundsException("Index " + i + " out of bounds for length " + n); }
	static void place(int i, int n) { if (i < 0 || i > n) throw new IndexOutOfBoundsException("Index: " + i + ", Size: " + n); }

	@Override public Iterator<E> iterator() { return new TListSteps<>(this, 0); }
	@Override public ListIterator<E> listIterator() { return listIterator(0); }
	@Override public ListIterator<E> listIterator(int at) { if (at < 0 || at > size()) throw new IndexOutOfBoundsException("Index: " + at); return new TListSteps<>(this, at); }
	@Override public List<E> subList(int from, int to) {
		if (from < 0) throw new IndexOutOfBoundsException("fromIndex = " + from); if (to > size()) throw new IndexOutOfBoundsException("toIndex = " + to); if (from > to) throw new IllegalArgumentException("fromIndex(" + from + ") > toIndex(" + to + ")");
		return new TSubList<>(this, from, to - from);
	}

	@Override public boolean equals(Object o) {
		if (o == this) return true; if (!(o instanceof List<?> l)) return false; var a = iterator(); var b = l.iterator();
		while (a.hasNext() && b.hasNext()) if (!Objects.equals(a.next(), b.next())) return false; return !a.hasNext() && !b.hasNext();
	}
	@Override public int hashCode() { var h = 1; for (var e : this) h = 31 * h + Objects.hashCode(e); return h; }
}
