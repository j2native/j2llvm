package tjdk.java.util;

import java.util.*;

/** The order of a comparator, or with none the one the objects have themselves; forwards or backwards. */
final class TOrder<T> implements Comparator<T> {
	private final Comparator<? super T> by;
	private final boolean back;
	TOrder(Comparator<? super T> by, boolean back) { this.by = by; this.back = back; }

	@Override @SuppressWarnings("unchecked") public int compare(T a, T b) { if (back) { var c = a; a = b; b = c; } return by != null ? by.compare(a, b) : ((Comparable<Object>) a).compareTo(b); }
	@Override public Comparator<T> reversed() { return new TOrder<>(by, !back); }
}
