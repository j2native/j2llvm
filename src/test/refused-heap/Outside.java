import j2n.*;
import java.util.*;
import java.util.function.*;

/** With a heap, what is still refused: library code that tjdk does not have, and addresses taken for objects. */
class Outside {
	static Object any;
	@Export(name = "a") static int stream(int n) { return List.of(n, 2).stream().mapToInt(x -> x).sum(); } // H5-tjdk
	@Export(name = "b") static int format(int n) { return String.format("%d", n).length(); } // H5-tjdk
	@Export(name = "c") static int tree(int n) { return new TreeMap<Integer, Integer>().size(); } // H5-tjdk
	@Export(name = "d") static long time(int n) { return new Random(n).nextLong(); } // H5-tjdk
	@Export(name = "e") static int box(Address a) { any = a; return 1; } // N3-address
	@Export(name = "f") static int listed(Address a) { var l = new ArrayList<Address>(); l.add(a); return l.size(); } // N3-address
	@Export(name = "g") static int thread(int n) { new Thread(() -> { }).start(); return n; } // H5-tjdk
	@Export(name = "h") static int fine(int n) { var l = new ArrayList<Integer>(); l.add(n); return l.size(); }
	@Export(name = "i") static double sine(double n) { return Math.sin(n); } // H5-tjdk
}
