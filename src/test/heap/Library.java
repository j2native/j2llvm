import j2n.*;
import java.util.*;
import java.util.function.*;

/** Strings that are made while the program runs, numbers as text, and the collections of tjdk. */
class Library {
	static final String[] WORDS = { "", "a", "abc", "Hello, World", "a,b,,c,,", "  padded\t ", "stra\u00dfe \u0130 \u03a3\u03a3 \ufb03", "x.y.z", "\ud801\udc00\ud801\udc28!", "-42", "007", "0x1F", "2147483648", "ABCABC", "ab" };
	static String word(int i) { return WORDS[(i & 0x7FFFFFFF) % WORDS.length]; }
	static int tried(Supplier<Object> s) { try { return String.valueOf(s.get()).hashCode(); } catch (RuntimeException e) { return e.toString().hashCode(); } }

	@Export(name = "cut") static int cut(int i, int a, int b) { var s = word(i); a %= 14; b %= 14; int x = a, y = b; return tried(() -> s.substring(x, y)) * 31 + tried(() -> s.substring(x)) * 7 + tried(() -> s.charAt(x)) + s.strip().hashCode() + s.trim().length() + s.stripLeading().length() * 3 + s.stripTrailing().length() * 5; }
	@Export(name = "changed") static int changed(int i, int k) { var s = word(i); var t = word(k); return (s.concat(t) + "|" + s.replace('a', 'z') + "|" + s.replace(t, "<>") + "|" + s.toUpperCase() + "|" + s.toLowerCase() + "|" + t.repeat(k & 3) + "|" + new String(s.toCharArray()) + "|" + String.join("+", s, t, "end")).hashCode(); }
	@Export(name = "split") static int split(int i) { var s = word(i); return (Arrays.toString(s.split(",")) + Arrays.toString(s.split("\\.")) + Arrays.toString(s.split("b")) + Arrays.toString(s.split(",", 2)) + Arrays.toString(s.split(",", -1)) + Arrays.toString(s.split("")) + Arrays.toString(s.split(", "))).hashCode(); }
	@Export(name = "numbers") static int numbers(int a, long b) { return (a + "," + b + "," + Integer.toHexString(a) + Long.toHexString(b) + Integer.toBinaryString(a) + Integer.toOctalString(a) + Integer.toString(a, 7) + Long.toString(b, 36) + (char) a + (a > 0) + (byte) a + (short) a).hashCode(); }
	@Export(name = "parsed") static int parsed(int i, int r) { var s = word(i); var x = 2 + (r & 31); return tried(() -> Integer.parseInt(s)) + tried(() -> Long.parseLong(s)) * 3 + tried(() -> Integer.parseInt(s, x)) * 5 + tried(() -> Integer.valueOf(s.substring(1))) * 7 + tried(() -> Integer.parseInt(null)) * 11; }
	@Export(name = "built") static int built(int a, int b, int c) {
		var s = new StringBuilder("start"); s.append(a).append('x').append((String) null).append(2L).append(true).append(new char[] { 'p', 'q' }).append((Object) "o").append("abcdef", 1, 3); s.insert(b & 7, "IN").insert(0, c); s.deleteCharAt(b & 3).delete(2, 5).reverse().setCharAt(1, '#'); s.replace(1, 4, "longer text"); var n = s.length(); s.setLength(n - (c & 7)); s.setLength(s.length() + 2); s.appendCodePoint(0x1F600).reverse();
		return s.toString().hashCode() * 31 + s.indexOf("x") + s.lastIndexOf("t") + tried(() -> s.charAt(b)) + tried(() -> s.insert(99, "no")) + s.length();
	}
	@Export(name = "lists") static int lists(int a, int b) {
		var l = new ArrayList<Integer>(); for (int i = 0; i < 20; i++) l.add(a * i ^ b); l.add(3, 77); l.remove(5); l.remove((Integer) 77); l.set(0, b); l.addAll(List.of(1, 2, 3)); l.addAll(2, Arrays.asList(8, 9)); var s = l.subList(2, 9); s.set(0, -1); s.remove(1); s.add(6); l.removeIf(v -> (v & 3) == 1); var text = l.toString() + s0(l) + l.indexOf(6) + l.lastIndexOf(3) + l.contains(b) + l.equals(new ArrayList<>(l)) + l.hashCode();
		l.sort(null); text += l; l.sort(Comparator.comparing((Integer v) -> v & 15).thenComparing(Comparator.reverseOrder())); text += l; Collections.reverse(l); text += l.getFirst() + "," + l.getLast() + Collections.max(l) + Collections.min(l); for (var i = l.listIterator(); i.hasNext(); ) { var v = i.next(); if ((v & 1) == 0) i.remove(); else if (v > 0) i.set(-v); else i.add(0); }
		return (text + l + tried(() -> l.get(b)) + tried(() -> l.remove(b | 64)) + tried(() -> List.of(1).add(2)) + tried(() -> List.of(1, null)) + tried(() -> { for (var v : l) l.add(v); return l; }) + tried(() -> new ArrayList<>().iterator().next()) + tried(() -> new ArrayList<Integer>().getFirst()) + Arrays.toString(l.toArray()) + l.toArray(new Integer[0]).length).hashCode();
	}
	private static String s0(List<Integer> l) { var r = 0; for (var v : l) r = r * 31 + v; return "/" + r; }
	@Export(name = "maps") static int maps(int a, int b) {
		var m = new HashMap<String, Integer>(); for (int i = 0; i < 60; i++) m.put("k" + (a * i + b) % 40, i); for (int i = 0; i < 20; i++) m.merge("k" + i, 1, Integer::sum); m.remove("k3"); m.computeIfAbsent("new" + a, String::length); m.computeIfPresent("k5", (k, v) -> v > 50 ? null : v + 1); m.putIfAbsent("k6", -1); m.put(null, 5); m.compute("k7", (k, v) -> v == null ? 1 : null);
		var h = 0; for (var e : m.entrySet()) h = h * 31 + e.hashCode(); for (var k : m.keySet()) h = h * 31 + (k == null ? 0 : k.hashCode()); for (var v : m.values()) h = h * 31 + v; m.values().removeIf(v -> v % 3 == 0); m.entrySet().iterator().next().setValue(99);
		return (m.toString() + h + m.size() + m.get("k1") + m.getOrDefault("none", 7) + m.containsKey(null) + m.containsValue(99) + m.equals(new HashMap<>(m)) + new HashMap<>(m) + tried(() -> { for (var k : m.keySet()) m.remove(k); return m; })).hashCode();
	}
	@Export(name = "changed_inside") static int inside(int a) { var m = new HashMap<Integer, Integer>(); for (int i = 0; i < 5; i++) m.put(i * a, i); return tried(() -> { m.forEach((k, v) -> m.remove(a)); return m; }) + tried(() -> m.computeIfAbsent(a + 99, k -> m.put(k + 1, 1))) * 3 + tried(() -> m.merge(0, 1, (x, y) -> { m.put(a + 98, 2); return x + y; })) * 5 + tried(() -> { m.replaceAll((k, v) -> v + 1); return m; }) * 7; }
	@Export(name = "ordered") static int ordered(int a) { var m = new LinkedHashMap<Integer, String>(); for (int i = 0; i < 30; i++) m.put(a * i & 31, "v" + i); m.remove(a & 31); m.put(a & 31, "back"); var s = new LinkedHashSet<>(m.values()); var t = new HashSet<>(Arrays.asList(a, a + 1, a, 3, 5, a * 7)); var u = new HashSet<>(t); u.retainAll(List.of(3, 5)); return (m + "" + s + t + t.equals(new HashSet<>(t)) + u).hashCode(); }
	@Export(name = "nothing_is_one_object") static int nothing(int i) { var s = word(i); return (s.substring(s.length()) == "" ? 1 : 0) + (new StringBuilder().toString() == "" ? 2 : 0) + ("  ".strip() == "" ? 4 : 0) + (s.repeat(0) == "" ? 8 : 0) + (new String("") == "" ? 16 : 0) + (s.substring(0) == s ? 32 : 0) + (s.replace("zz", "") == s ? 64 : 0) + ((s + "") == s ? 128 : 0) + (s.toLowerCase() == s ? 256 : 0); }
	@Export(name = "inside") static int inside(int i, int n) { return tried(() -> Objects.checkIndex(i, n)) + tried(() -> Objects.requireNonNullElse(null, "else")) * 3 + tried(() -> Objects.hash(i, "x", null)) * 5 + tried(() -> { Objects.requireNonNull(null, "why"); return 1; }) * 7; }
	@Export(name = "system") static boolean system(int n) { long a = System.nanoTime(), b = System.currentTimeMillis(); for (int i = 0; i < 1000; i++) a = Math.min(a, System.nanoTime()); return System.nanoTime() >= a && b > 1_700_000_000_000L && b < 4_000_000_000_000L && System.getenv("no such variable") == null && System.getenv("PATH").length() > 3; }
	@Export(name = "bool_and_double_keys") static int keys(int a, double d) { var m = new HashMap<Object, Object>(); m.put(a, 1); m.put((long) a, 2); m.put(d, 3); m.put(a > 0, 4); m.put('c', 5); m.put("s", 6); return m.size() * 31 + (m.get(d) == null ? 1 : 2) + (int) m.get((long) a) + (int) m.get(a > 0) * 100; }

}
