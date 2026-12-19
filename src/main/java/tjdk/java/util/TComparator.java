package tjdk.java.util;

import java.util.*;

/** The methods of java.util.Comparator that need a class behind them; the others come from the JDK's own interface. */
public interface TComparator<T> {
	int compare(T a, T b);
	static <T extends Comparable<? super T>> Comparator<T> naturalOrder() { return new TOrder<>(null, false); }
	static <T extends Comparable<? super T>> Comparator<T> reverseOrder() { return new TOrder<>(null, true); }
	@SuppressWarnings("unchecked") default Comparator<T> reversed() { return new TOrder<>((Comparator<T>) (Object) this, true); }
}
