package j2llvm;

import module java.base;

/** What an object file still asks for, and the part of our own runtime that answers it. */
final class Support {
	static final Set<String> MEMORY = Set.of("memset", "memcpy", "memmove", "memcmp", "bcmp", "strlen", "wcslen"); static final String PROBE = "___chkstk_ms";

	/** The names an object file uses but does not define: from the symbol table of a Windows or a Linux object. */
	static Set<String> missing(byte[] object) {
		var b = ByteBuffer.wrap(object).order(ByteOrder.LITTLE_ENDIAN); var r = new TreeSet<String>();
		if (b.getInt(0) == 0x464C457F) {
			long at = b.getLong(40); int size = b.getShort(58), count = b.getShort(60);
			for (int i = 0; i < count; i++) {
				int s = (int) at + i * size;
				if (b.getInt(s + 4) != 2) continue;
				int from = (int) b.getLong(s + 24), end = from + (int) b.getLong(s + 32), names = (int) b.getLong((int) at + b.getInt(s + 40) * size + 24);
				for (int p = from + 24; p < end; p += 24) if (b.getShort(p + 6) == 0) r.add(text(b, names + b.getInt(p)));
			}
			return r;
		}
		if (b.getShort(0) != (short) 0x8664 && b.getShort(0) != (short) 0xAA64) return r; int from = b.getInt(8), count = b.getInt(12), names = from + count * 18;
		for (int i = 0; i < count; i++) {
			int p = from + i * 18;
			if (b.getShort(p + 12) == 0 && b.get(p + 16) == 2) r.add(b.getInt(p) == 0 ? text(b, names + b.getInt(p + 4)) : text(b.slice(p, 8), 0));
			i += b.get(p + 17);
		}
		return r;
	}
	/** Whether an object file has code that C runs before main, as a constructor of C++ is, and here nobody would run it. Linux itself runs what a library has in .init_array, and never what older compilers put into .ctors. */
	static boolean early(byte[] object, boolean library) {
		var b = ByteBuffer.wrap(object).order(ByteOrder.LITTLE_ENDIAN);
		if (b.getInt(0) == 0x464C457F) {
			int at = (int) b.getLong(40), size = b.getShort(58), texts = (int) b.getLong(at + b.getShort(62) * size + 24);
			for (int i = 0; i < b.getShort(60); i++) { var name = text(b, texts + b.getInt(at + i * size)); if (name.startsWith(".ctors") || !library && (name.startsWith(".init_array") || name.startsWith(".preinit_array"))) return true; }
			return false;
		}
		var names = b.getInt(8) + b.getInt(12) * 18;
		for (int i = 0; i < b.getShort(2); i++) { var name = text(b.slice(20 + b.getShort(16) + i * 40, 8), 0); if (name.startsWith("/")) name = text(b, names + Integer.parseInt(name.substring(1))); if (name.startsWith(".ctors") || name.startsWith(".CRT$X")) return true; }
		return false;
	}
	/** The libraries that a program for Windows asks for, from its import table. */
	static Set<String> libraries(byte[] exe) {
		var b = ByteBuffer.wrap(exe).order(ByteOrder.LITTLE_ENDIAN); var at = b.getInt(b.getInt(60) + 24 + 120); var r = new TreeSet<String>(); if (at == 0) return r;
		for (int p = place(b, at); b.getInt(p + 12) != 0; p += 20) r.add(text(b, place(b, b.getInt(p + 12))).toLowerCase(Locale.ROOT)); return r;
	}
	/** The names of what a library of Windows has for others, from its export table. */
	static List<String> exports(byte[] dll) {
		var b = ByteBuffer.wrap(dll).order(ByteOrder.LITTLE_ENDIAN); var at = b.getInt(b.getInt(60) + 24 + 112); if (at == 0) return List.of(); var table = place(b, at); var n = b.getInt(table + 24); if (n == 0) return List.of();
		var names = place(b, b.getInt(table + 32)); return IntStream.range(0, n).mapToObj(i -> text(b, place(b, b.getInt(names + i * 4)))).toList();
	}
	/** Where in a file of Windows that lies which a program finds at this address. */
	private static int place(ByteBuffer b, int at) {
		int pe = b.getInt(60), sections = pe + 24 + b.getShort(pe + 20), all = b.getShort(pe + 6);
		for (int i = 0; i < all; i++) { var s = sections + i * 40; if (at >= b.getInt(s + 12) && at < b.getInt(s + 12) + b.getInt(s + 16)) return at - b.getInt(s + 12) + b.getInt(s + 20); } throw new IllegalStateException("no section holds " + at);
	}
	private static String text(ByteBuffer b, int at) {
		var s = new StringBuilder(); for (int i = at; i < b.limit() && b.get(i) != 0; i++) s.append((char) b.get(i)); return s.toString();
	}

	/** Whether anything is asked of somebody else: on Linux a C function. */
	static boolean outside(Set<String> missing) { return missing.stream().anyMatch(n -> !MEMORY.contains(n) && !n.startsWith("j2n_") && !n.equals("_GLOBAL_OFFSET_TABLE_")); }
	/** The program text of these functions and of the start, or null when there is none. */
	static String text(Set<String> missing, Target target, String start) {
		var wanted = new TreeSet<>(missing);
		wanted.retainAll(MEMORY);
		var probe = missing.contains(PROBE) || missing.contains("__chkstk");
		if (wanted.isEmpty() && !probe && start.isEmpty()) return null;
		var ir = new StringBuilder();
		if (!wanted.isEmpty()) ir.append(new Compiler(List.of(own("Memory")), target, false, false, wanted).compile()); else ir.append("target triple = \"").append(target.triple).append("\"\n");
		if (probe) for (var l : target.arm() ? ARM64 : X64) ir.append("module asm \"").append(l).append("\"\n");
		return ir.append(start).toString();
	}
	private static byte[] own(String c) {
		try (var in = Support.class.getResourceAsStream("rt/" + c + ".class")) { return in.readAllBytes(); } catch (IOException e) { throw new UncheckedIOException(e); }
	}

	/** Windows gives a stack its memory one page at a time, so a method with a large frame touches every page on entry. The size is in rax, and stays there. */
	private static final List<String> X64 = List.of(".text", ".globl ___chkstk_ms", "___chkstk_ms:", "push %rcx", "push %rax", "cmp $0x1000, %rax", "lea 24(%rsp), %rcx", "jb 2f", "1: sub $0x1000, %rcx", "test %rcx, (%rcx)", "sub $0x1000, %rax", "cmp $0x1000, %rax", "ja 1b", "2: sub %rax, %rcx", "test %rcx, (%rcx)", "pop %rax", "pop %rcx", "ret");
	/** The same for ARM64, where the size comes in x15, counted in units of 16 bytes. */
	private static final List<String> ARM64 = List.of(".text", ".globl __chkstk", "__chkstk:", "lsl x16, x15, #4", "mov x17, sp", "1: sub x17, x17, #4096", "subs x16, x16, #4096", "ldr xzr, [x17]", "b.gt 1b", "ret");
}
