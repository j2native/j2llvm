package j2llvm.rt;

import j2n.Address;

/** Text to the output or the error stream, in UTF-8. */
public final class Print {
	private static final int SIZE = 1024;
	private static Address room;

	public static void text(boolean error, String s) {
		if (room.toLong() == 0) room = Heap.take(SIZE); var n = 0;
		for (int i = 0; i < s.length(); i++) { if (n > SIZE - 4) { Sys.write(error, room, n); n = 0; } var c = Utf8.code(s, i); if (c > 0xFFFF) i++; n += Utf8.put(room.add(n), c); }
		Sys.write(error, room, n);
	}
}
