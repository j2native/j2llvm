package tjdk.java.util;

import java.util.*;

public final class TCollections {
	public static <T> List<T> emptyList() { return new TListView<>(new TFixedList<>(new Object[0])); }
	public static <T> List<T> singletonList(T one) { return unmodifiableList(Arrays.asList(one)); }
	public static <T> List<T> unmodifiableList(List<? extends T> l) { return new TListView<>(l); }
	/** There is one thread. */
	public static <T> List<T> synchronizedList(List<T> l) { return l; }
	public static <T> Comparator<T> reverseOrder() { return new TOrder<>(null, true); }
	public static <T> Comparator<T> reverseOrder(Comparator<T> by) { return new TOrder<>(by, true); }
	public static <T extends Comparable<? super T>> void sort(List<T> l) { l.sort(null); }
	public static <T> void sort(List<T> l, Comparator<? super T> by) { l.sort(by); }
	public static void swap(List<?> l, int i, int j) { exchange(l, i, j); }
	private static <T> void exchange(List<T> l, int i, int j) { l.set(i, l.set(j, l.get(i))); }
	public static void reverse(List<?> l) { for (int i = 0, j = l.size() - 1; i < j; i++, j--) exchange(l, i, j); }
	@SafeVarargs public static <T> boolean addAll(Collection<? super T> c, T... all) { var r = false; for (var e : all) r |= c.add(e); return r; }
	public static <T extends Object & Comparable<? super T>> T max(Collection<? extends T> c) { return max(c, new TOrder<T>(null, false)); }
	public static <T extends Object & Comparable<? super T>> T min(Collection<? extends T> c) { return max(c, new TOrder<T>(null, true)); }
	public static <T> T max(Collection<? extends T> c, Comparator<? super T> by) { var i = c.iterator(); T r = i.next(); while (i.hasNext()) { T e = i.next(); if (by.compare(e, r) > 0) r = e; } return r; }
	public static <T> T min(Collection<? extends T> c, Comparator<? super T> by) { return max(c, new TOrder<T>(by, true)); }
}
