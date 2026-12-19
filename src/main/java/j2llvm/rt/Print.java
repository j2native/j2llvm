package j2llvm.rt;

import j2n.Address;

/** Text to the output or the error stream, in UTF-8. */
public final class Print {
	private static final int SIZE = 1024;
	private static Address room;

	public static void text(boolean error, String s) {
		if (room.toLong() == 0) room = Heap.take(SIZE); var n = 0;
		for (int i = 0; i < s.length(); i++) {
			int c = s.charAt(i); if (n > SIZE - 4) { Sys.write(error, room, n); n = 0; }
			if (c < 0x80) { room.add(n++).putByte((byte) c); continue; } if (c < 0x800) { n = last(n, 0xC0 | c >> 6, c); continue; }
			if (Character.isHighSurrogate((char) c) && i + 1 < s.length() && Character.isLowSurrogate(s.charAt(i + 1))) { c = Character.toCodePoint((char) c, s.charAt(++i)); room.add(n++).putByte((byte) (0xF0 | c >> 18)); n = last(n, 0x80 | c >> 12 & 63, 0); n--; }
			else { if (Character.isSurrogate((char) c)) c = '?'; if (c == '?') { room.add(n++).putByte((byte) c); continue; } room.add(n++).putByte((byte) (0xE0 | c >> 12)); }
			n = last(n, 0x80 | c >> 6 & 63, c);
		}
		Sys.write(error, room, n);
	}
	private static int last(int n, int a, int c) { room.add(n).putByte((byte) a); room.add(n + 1).putByte((byte) (0x80 | c & 63)); return n + 2; }
}
