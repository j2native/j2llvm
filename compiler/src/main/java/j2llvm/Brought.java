package j2llvm;

import module java.base;

/**
 * Functions of C that are in none of its libraries on Linux: whoever builds a program puts them into it. Today that is atexit and its kin; up to glibc 2.32
 * it was stat as well, which the library knows only under another name and with a number for the form of its answer. The linker takes what is asked for.
 */
final class Brought {
	static String text(Target t) {
		var r = new StringBuilder("target triple = \"" + t.triple + "\"\n"); var form = "i32 " + (t.arm() ? 0 : 1) + ", ";
		for (var end : List.of("", "64")) {
			one(r, "stat" + end, "ptr %a, ptr %b", "__xstat" + end, form + "ptr %a, ptr %b"); one(r, "lstat" + end, "ptr %a, ptr %b", "__lxstat" + end, form + "ptr %a, ptr %b");
			one(r, "fstat" + end, "i32 %a, ptr %b", "__fxstat" + end, form + "i32 %a, ptr %b"); one(r, "fstatat" + end, "i32 %a, ptr %b, ptr %c, i32 %d", "__fxstatat" + end, form + "i32 %a, ptr %b, ptr %c, i32 %d");
		}
		one(r, "mknod", "ptr %a, i32 %b, i64 %c", "__xmknod", "i32 0, ptr %a, i32 %b, ptr %here"); one(r, "mknodat", "i32 %a, ptr %b, i32 %d, i64 %c", "__xmknodat", "i32 0, i32 %a, ptr %b, i32 %d, ptr %here");
		one(r, "atexit", "ptr %a", "__cxa_atexit", "ptr %a, ptr null, ptr null"); one(r, "at_quick_exit", "ptr %a", "__cxa_at_quick_exit", "ptr %a, ptr null"); one(r, "pthread_atfork", "ptr %a, ptr %b, ptr %c", "__register_atfork", "ptr %a, ptr %b, ptr %c, ptr null");
		return r.toString();
	}
	/** Each in a section of its own, and weak: one that the program has itself goes first. */
	private static void one(StringBuilder r, String name, String takes, String real, String gives) {
		r.append("declare i32 @").append(real).append("(").append(gives.replaceAll("(i32|i64|ptr) \\S+?(?=,|$)", "$1")).append(")\ndefine weak hidden i32 @").append(name).append("(").append(takes).append(") nounwind section \".text.").append(name).append("\" {\n");
		if (gives.contains("%here")) r.append("  %here = alloca i64\n  store i64 %c, ptr %here\n"); r.append("  %r = call i32 @").append(real).append("(").append(gives).append(")\n  ret i32 %r\n}\n");
	}
}
