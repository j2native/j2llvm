import java.lang.foreign.*;
import made.here.*;

/** What a program on the JVM does with them. */
public class Use {
	public static String run() {
		try (var arena = Arena.ofConfined()) {
			var p = arena.allocate(16, 8); SumsNative.put(p, 23); var s = new StringBuilder(); s.append(p.get(ValueLayout.JAVA_INT, 0)).append(' ').append(SumsNative.all(true, (byte) -1, '\uffff', (short) -2, -3, -4L, 1.5f, 2.5, p));
			s.append(' ').append(SumsNative.flip(false)).append(SumsNative.flip(true)).append(' ').append(SumsNative.next((byte) 127)).append(' ').append((int) SumsNative.next('\uffff')).append(' ').append(SumsNative.next((short) 32767)).append(' ').append(SumsNative.next(1));
			return s.append(' ').append(SumsNative.half(3f)).append(' ').append(SumsNative.library(1L << 40)).append(' ').append(SumsNative.after(p, 5).address() - p.address()).append(' ').append(Sums_InnerNative.nothing()).toString();
		}
	}
	/** Java arrays as they are: only a critical method takes them. They move while the collector works, and the calls have to follow. */
	static String arrays() {
		var a = new int[] { 1, 2, 3, 4 }; var whole = MemorySegment.ofArray(a); SumsNative.doubled(whole.asSlice(4), 2); var s = new StringBuilder().append(java.util.Arrays.toString(a)).append(SumsNative.sum(whole, 4));
		try { SumsNative.put(whole, 1); s.append(" taken"); } catch (IllegalArgumentException e) { s.append(" refused"); }
		var kept = new Object[50]; var wrong = 0; for (int i = 0; i < 30_000; i++) { var x = new int[100]; x[99] = i; x[0] = 1; kept[i % 50] = new byte[20_000]; var m = MemorySegment.ofArray(x); SumsNative.doubled(m, 100); if (SumsNative.sum(m, 100) != 2L * i + 2 || x[99] != 2 * i) wrong++; } return s.append(" wrong ").append(wrong).toString();
	}
	public static void main(String[] args) { System.out.println(run() + " " + arrays()); }
}
