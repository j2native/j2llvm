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
	public static void main(String[] args) { System.out.println(run()); }
}
