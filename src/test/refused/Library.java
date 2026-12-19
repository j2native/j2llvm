import java.util.*;
import org.teavm.interop.*;

class Library {
	@Export(name = "a") static int list(int n) { var l = new ArrayList<Integer>(); l.add(n); return l.size(); } // H2-library
	@Export(name = "b") static int lists(int n) { return List.of(n, 2).size(); } // H2-library
	@Export(name = "c") static int print(int n) { System.out.println(n); return n; } // H2-library
	@Export(name = "d") static long time(int n) { return System.nanoTime(); } // H2-library
	@Export(name = "e") static double sine(double n) { return Math.sin(n); } // H2-library
	@Export(name = "f") static int parsed(int n) { return Optional.of(n).get(); } // H2-library
}
