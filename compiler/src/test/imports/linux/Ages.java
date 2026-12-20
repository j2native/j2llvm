import j2n.*;

/** Functions of C that moved, or were no functions of its library at all, between glibc 2.17 and today. Takes a file of known size. The last two are C's own data, reached through an object file. */
public class Ages {
	@Import(name = "stat") static native int stat(Address file, Address answer);
	@Import(name = "lstat64") static native int lstat(Address file, Address answer);
	@Import(name = "fstat") static native int fstat(int file, Address answer);
	@Import(name = "fstatat") static native int fstatat(int folder, Address file, Address answer, int how);
	@Import(name = "mknod") static native int node(Address file, int mode, long device);
	@Import(name = "unlink") static native int unlink(Address file);
	@Import(name = "open") static native int open(Address file, int how);
	@Import(name = "dlopen") static native Address library(Address file, int how);
	@Import(name = "dlsym") static native Address function(Address library, Address name);
	@Import(name = "pthread_create") static native int start(Address thread, Address how, Work work, Address with);
	@Import(name = "pthread_join") static native int join(long thread, Address result);
	@Import(name = "pthread_atfork") static native int fork(Nothing before, Nothing after, Nothing inside);
	@Import(name = "malloc") static native Address room(long n);
	@Import(name = "variables") static native Address variables();
	@Import(name = "say") static native int say(Address text);
	static abstract class Work extends Function { abstract Address run(Address with); }
	static abstract class Nothing extends Function { abstract void run(); }
	static abstract class Real extends Function { abstract double of(double v); }

	static Address work(Address with) { with.putInt(with.getInt() * 2); return with; }
	static void nothing() { }
	static Address text(String s) { var p = room(s.length() + 1); for (int i = 0; i < s.length(); i++) p.add(i).putByte((byte) s.charAt(i)); p.add(s.length()).putByte((byte) 0); return p; }
	static Address none() { return Address.fromLong(0); }
	/** The size of a file lies at the same place on x64 and on ARM64. */
	static String size(int result, Address answer) { var r = result + ":" + answer.add(48).getLong(); answer.add(48).putLong(-1); return r; }

	public static void main(String[] args) {
		var file = text(args[0]); var answer = room(512); System.out.println(size(stat(file, answer), answer) + " " + size(lstat(file, answer), answer) + " " + size(fstat(open(file, 0), answer), answer) + " " + size(fstatat(-100, file, answer, 0), answer));
		var pipe = text(args[0] + ".pipe"); System.out.println(node(pipe, 0x1180, 0) + " " + size(stat(pipe, answer), answer) + " " + unlink(pipe));
		System.out.println(((Real) (Object) function(library(text("libm.so.6"), 2), text("sqrt"))).of(729));
		var number = room(4); number.putInt(21); var thread = room(8); var made = start(thread, none(), Function.get(Work.class, Ages.class, "work"), number); join(thread.getLong(), none()); System.out.println(made + " " + number.getInt() + " " + fork(Function.get(Nothing.class, Ages.class, "nothing"), Function.get(Nothing.class, Ages.class, "nothing"), Function.get(Nothing.class, Ages.class, "nothing")));
		var found = 0; for (var p = variables(); p.getAddress().toLong() != 0; p = p.add(8)) { var line = p.getAddress(); if (line.getByte() == 'J' && line.add(1).getByte() == '2' && line.add(2).getByte() == 'N' && line.add(3).getByte() == '=') found++; } System.out.println(found); say(text("C's own output\n"));
	}
}
