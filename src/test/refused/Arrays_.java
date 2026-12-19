import org.teavm.interop.*;

class Arrays_ {
	static final int[] TABLE = { 1, 2, 3 };
	static int sum(int... v) { var r = 0; for (var x : v) r += x; return r; }
	@Export(name = "a") static int made(int n) { var a = new int[n]; return a.length; } // H1-array
	@Export(name = "b") static int written(int n) { TABLE[0] = n; return TABLE[0]; } // H1-array
	@Export(name = "c") static int varargs(int n) { return sum(n, 2, 3); } // H1-array
	@Export(name = "d") static int grid(int n) { return new long[n][3].length; } // H1-array
	@Export(name = "e") static int objects(int n) { var a = new Object[] { 1 }; return a.length; } // H1-array
	@Export(name = "f") static int copied(int n) { return TABLE.clone().length; } // H1-array
	record Holder(Object o) { }
	@Export(name = "g") static boolean asObject(int n) { return new Holder(TABLE).o() instanceof Holder; } // H1-array
}
