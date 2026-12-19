package j2llvm;

import module java.base;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

/** tjdk's way to write a double and a float, on the JVM beside the JDK's. */
class DecimalsTest {
	@Test void same() throws Throwable {
		var c = Class.forName("tjdk.java.lang.TDecimals"); var l = MethodHandles.privateLookupIn(c, MethodHandles.lookup()); var r = new Random(7);
		var d = l.findStatic(c, "of", MethodType.methodType(String.class, double.class)); var f = l.findStatic(c, "of", MethodType.methodType(String.class, float.class));
		for (var v : Numbers.DOUBLES) assertEquals(Double.toString(v), (String) d.invokeExact(v)); for (var v : Numbers.FLOATS) assertEquals(Float.toString(v), (String) f.invokeExact(v));
		for (int e = -1074; e < 1024; e++) for (var v : new double[] { Math.scalb(1.0, e), Math.nextDown(Math.scalb(1.0, e)), Math.nextUp(Math.scalb(1.0, e)), -Math.scalb(1.7, e) }) assertEquals(Double.toString(v), (String) d.invokeExact(v));
		for (int i = 0; i < Integer.getInteger("decimals", 300_000); i++) {
			var v = switch (i & 3) { case 0 -> Double.longBitsToDouble(r.nextLong()); case 1 -> r.nextInt(1_000_000) / 1000.0; case 2 -> (double) r.nextLong(); default -> r.nextDouble() * 1e8; }; assertEquals(Double.toString(v), (String) d.invokeExact(v));
			var w = (i & 1) == 0 ? Float.intBitsToFloat(r.nextInt()) : r.nextInt(100_000) / 100f; assertEquals(Float.toString(w), (String) f.invokeExact(w));
		}
	}
}
