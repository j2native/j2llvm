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
 *  From TeaVM's class library (org.teavm.classlib.java.util.TArrayList). Changed for j2llvm's tjdk, 2026: the JDK's own interfaces, its messages and its way to grow.
 */
package tjdk.java.util;

import java.util.*;
import java.util.function.*;

public class TArrayList<E> extends TAbstractList<E> implements RandomAccess, Cloneable, java.io.Serializable {
	private Object[] all;
	private int size;

	public TArrayList() { this(10); }
	public TArrayList(int room) { if (room < 0) throw new IllegalArgumentException("Illegal Capacity: " + room); all = new Object[room]; }
	public TArrayList(Collection<? extends E> c) { this(c.size()); addAll(c); modCount = 0; }

	private void fit(int n) { if (n > all.length) { var more = new Object[Math.max(n, Math.max(10, all.length + (all.length >> 1)))]; System.arraycopy(all, 0, more, 0, size); all = more; } }
	public void ensureCapacity(int n) { modCount++; fit(n); }
	public void trimToSize() { modCount++; all = Arrays.copyOf(all, size); }

	@Override public int size() { return size; }
	@Override public boolean isEmpty() { return size == 0; }
	@Override @SuppressWarnings("unchecked") public E get(int i) { inside(i, size); return (E) all[i]; }
	@Override public E set(int i, E e) { var old = get(i); all[i] = e; return old; }
	@Override public boolean add(E e) { modCount++; fit(size + 1); all[size++] = e; return true; }
	@Override public void add(int i, E e) { place(i, size); modCount++; fit(size + 1); System.arraycopy(all, i, all, i + 1, size - i); all[i] = e; size++; }
	@Override public E remove(int i) { var old = get(i); modCount++; System.arraycopy(all, i + 1, all, i, --size - i); all[size] = null; return old; }
	@Override public boolean remove(Object o) { var i = indexOf(o); if (i < 0) return false; remove(i); return true; }
	@Override public void clear() { modCount++; Arrays.fill(all, 0, size, null); size = 0; }
	@Override public boolean addAll(Collection<? extends E> c) { return addAll(size, c); }
	@Override public boolean addAll(int at, Collection<? extends E> c) {
		place(at, size); var more = c.toArray(); modCount++; if (more.length == 0) return false;
		fit(size + more.length); System.arraycopy(all, at, all, at + more.length, size - at); System.arraycopy(more, 0, all, at, more.length); size += more.length; return true;
	}
	@Override protected void removeRange(int from, int to) { if (from > to) throw new IndexOutOfBoundsException("From Index: " + from + " > To Index: " + to); modCount++; System.arraycopy(all, to, all, from, size - to); var n = size - (to - from); Arrays.fill(all, n, size, null); size = n; }
	@Override public Object[] toArray() { return Arrays.copyOf(all, size); }
	@Override public Object clone() { return new TArrayList<>(this); }

	@Override public E getFirst() { if (size == 0) throw new NoSuchElementException(); return get(0); }
	@Override public E getLast() { if (size == 0) throw new NoSuchElementException(); return get(size - 1); }
	@Override public E removeFirst() { if (size == 0) throw new NoSuchElementException(); return remove(0); }
	@Override public E removeLast() { if (size == 0) throw new NoSuchElementException(); return remove(size - 1); }
	@Override public void addFirst(E e) { add(0, e); }
	@Override public void addLast(E e) { add(e); }

	@Override public void forEach(Consumer<? super E> action) { Objects.requireNonNull(action); var seen = modCount; for (int i = 0; modCount == seen && i < size; i++) action.accept(get(i)); if (modCount != seen) throw new ConcurrentModificationException(); }
	@Override public void replaceAll(UnaryOperator<E> change) { Objects.requireNonNull(change); var seen = modCount; for (int i = 0; modCount == seen && i < size; i++) all[i] = change.apply(get(i)); if (modCount != seen) throw new ConcurrentModificationException(); }
	@Override public boolean removeIf(Predicate<? super E> gone) {
		Objects.requireNonNull(gone); var seen = modCount; var out = new boolean[size]; var any = false;
		for (int i = 0; modCount == seen && i < size; i++) any |= out[i] = gone.test(get(i)); if (modCount != seen) throw new ConcurrentModificationException();
		if (!any) return false; var n = 0; for (int i = 0; i < size; i++) if (!out[i]) all[n++] = all[i]; Arrays.fill(all, n, size, null); size = n; modCount++; return true;
	}
	@Override @SuppressWarnings("unchecked") public void sort(Comparator<? super E> by) { var seen = modCount; Arrays.sort((E[]) all, 0, size, by); if (modCount != seen) throw new ConcurrentModificationException(); modCount++; }
}
