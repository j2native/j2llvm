package j2llvm;

import module java.base;
import j2llvm.rt.*;

/**
 * How a program on Linux begins and ends. The system jumps to _start with the command line and the environment on the stack. A program that calls no
 * C function is complete in itself and asks the kernel for everything. One that does is started by C, so that C's own library is ready before, and
 * writes out what it still holds afterwards.
 */
final class Start {
	static final String STACK = "j2n_stack", EXIT = "j2n_exit", BEGIN = "j2n_begin", WITH_C = "j2n_with_c";

	private static final String WRONG = "_set_invalid_parameter_handler";
	/**
	 * What C's own start-up code says to its library on Windows before anything else. This is a program with a console: without it C does not tell the system
	 * when it sends the output elsewhere. And a wrong argument, such as a file number that is closed, gives an error back, as in every program of mingw:
	 * without it the library ends the process. The old msvcrt.dll does so by itself and has no such function.
	 */
	static Map<String, String> told(Set<String> libraries) {
		var r = new TreeMap<String, String>(); if (libraries.contains("msvcrt.dll")) r.put("__set_app_type", "msvcrt.dll");
		var today = libraries.contains("ucrtbase.dll") ? "ucrtbase.dll" : libraries.stream().anyMatch(l -> l.startsWith("api-ms-win-crt-")) ? "api-ms-win-crt-runtime-l1-1-0.dll" : null; if (today != null) for (var f : List.of("_set_app_type", WRONG)) r.put(f, today); return r;
	}
	static String withC(Target t, String begin, Set<String> functions) {
		var r = new StringBuilder("target triple = \"" + t.triple + "\"\ndeclare i32 @\"" + begin + "\"()\ndefine internal void @j2n_wrong(ptr %what, ptr %function, ptr %file, i32 %line, i64 %none) nounwind {\n  ret void\n}\n"); var calls = new StringBuilder();
		for (var f : functions) { r.append("declare dllimport ").append(f.equals(WRONG) ? "ptr @" + f + "(ptr)\n" : "void @" + f + "(i32)\n"); calls.append(f.equals(WRONG) ? "  %before = call ptr @" + f + "(ptr @j2n_wrong)\n" : "  call void @" + f + "(i32 1)\n"); }
		return r + "define i32 @" + WITH_C + "() nounwind {\n" + calls + "  %r = call i32 @\"" + begin + "\"()\n  ret i32 %r\n}\n";
	}

	/** A call to the kernel, in LLVM's text: the number as an i32, then six numbers. */
	static String kernel(Target t, String... a) {
		var rest = IntStream.range(1, 7).mapToObj(i -> "i64 " + a[i]).collect(Collectors.joining(", "));
		return t.arm() ? "call i64 asm sideeffect \"svc #0\", \"={x0},{w8},{x0},{x1},{x2},{x3},{x4},{x5},~{memory},~{cc}\"(i32 " + a[0] + ", " + rest + ")"
			: "call i64 asm sideeffect \"syscall\", \"={rax},{eax},{rdi},{rsi},{rdx},{r10},{r8},{r9},~{rcx},~{r11},~{memory},~{dirflag},~{fpsr},~{flags}\"(i32 " + a[0] + ", " + rest + ")";
	}

	/** What an object file asks for, and the beginning of a program. */
	static String text(Set<String> missing, Target t, Doors.Entry entry, boolean c) {
		var r = new StringBuilder();
		if (entry != null || missing.contains(EXIT)) r.append(end(t, entry != null && c)); if (entry == null) return r.toString();
		for (var l : t.arm() ? ARM64 : X64) r.append("module asm \"").append(l).append("\"\n");
		var type = (entry.gives() ? "i32" : "void") + " @\"" + entry.name() + "\"("; var run = "call " + type + (entry.takes() ? "i32 %n, ptr %all" : "") + ")\n"; run = entry.gives() ? "  %code = " + run : "  " + run + "  %code = add i32 0, 0\n";
		r.append("@").append(STACK).append(" = hidden global ptr null\ndeclare ").append(type).append(entry.takes() ? "i32, ptr" : "").append(")\n");
		if (c) r.append("declare void @exit(i32)\ndeclare i32 @__libc_start_main(ptr, i32, ptr, ptr, ptr, ptr, ptr)\ndefine internal i32 @j2n_main(i32 %n, ptr %all, ptr %environment) nounwind {\n").append(run).append("  ret i32 %code\n}\n");
		r.append("define hidden void @").append(BEGIN).append("(ptr %stack, ptr %end) nounwind noreturn {\n  store ptr %stack, ptr @").append(STACK).append("\n  %n = load i32, ptr %stack\n  %all = getelementptr i8, ptr %stack, i64 8\n");
		return r.append(c ? "  %r = call i32 @__libc_start_main(ptr @j2n_main, i32 %n, ptr %all, ptr null, ptr null, ptr %end, ptr %stack)\n" : run + "  call void @" + EXIT + "(i32 %code)\n").append("  unreachable\n}\n").toString();
	}
	/** A program text for an object file: the end of the process is in it, and not beside it. */
	static String inside(String text, Target t) { return text.replace("declare hidden void @" + EXIT + "(i32)\n", end(t, false).replace("define hidden", "define internal")); }
	/** The end of a program, or of the process that a library is in. */
	private static String end(Target t, boolean c) {
		var number = String.valueOf(t.arm() ? CallsArm64.__NR_exit_group : CallsX64.__NR_exit_group);
		return "define hidden void @" + EXIT + "(i32 %code) nounwind noreturn {\n" + (c ? "  call void @exit(i32 %code)\n" : "  %n = sext i32 %code to i64\n  %r = " + kernel(t, number, "%n", "0", "0", "0", "0", "0") + "\n") + "  unreachable\n}\n";
	}
	private static final List<String>
		X64 = List.of(".text", ".globl _start", ".type _start,@function", "_start:", "xor %ebp, %ebp", "mov %rsp, %rdi", "mov %rdx, %rsi", "and $-16, %rsp", "call " + BEGIN, "ud2"),
		ARM64 = List.of(".text", ".globl _start", ".type _start,%function", "_start:", "mov x29, #0", "mov x30, #0", "mov x1, x0", "mov x0, sp", "bl " + BEGIN, "brk #1");
}
