import j2n.*;

/** A launcher for Java apps without a heap: it loads the JVM into its own process and calls main there. Arguments: libjvm.so, the class path, the class, and what main is given. */
class Launch {
	@Import(name = "dlopen") static native Address open(Address file, int how);
	@Import(name = "dlsym") static native Address find(Address library, Address name);
	@Import(name = "malloc") static native Address room(long n);
	@Import(name = "strlen") static native long length(Address text);
	@Import(name = "strchr") static native Address next(Address text, int c);
	static abstract class Create extends Function { abstract int call(Address vm, Address env, Address args); }
	static abstract class One extends Function { abstract Address call(Address env, Address a); }
	static abstract class Method extends Function { abstract Address call(Address env, Address c, Address name, Address type); }
	static abstract class Array extends Function { abstract Address call(Address env, int n, Address c, Address first); }
	static abstract class Put extends Function { abstract void call(Address env, Address array, int i, Address v); }
	static abstract class Run extends Function { abstract void call(Address env, Address c, Address method, Address args); }
	static abstract class Failed extends Function { abstract boolean call(Address env); }
	static abstract class End extends Function { abstract int call(Address vm); }

	static Address text(String s) { var p = room(s.length() + 1); for (int i = 0; i < s.length(); i++) p.add(i).putByte((byte) s.charAt(i)); p.add(s.length()).putByte((byte) 0); return p; }
	static Address joined(String a, Address b) { var n = (int) length(b); var p = room(a.length() + n + 1); for (int i = 0; i < a.length(); i++) p.add(i).putByte((byte) a.charAt(i)); Address.moveMemoryBlock(b, p.add(a.length()), n + 1); return p; }
	static Address jni(Address object, int i) { return object.getAddress().add(i * 8).getAddress(); }

	@Export(name = "launch") static int launch(int n, Address all) {
		var library = open(all.add(8).getAddress(), 2); if (library.toLong() == 0) return 100; var out = room(16); var options = room(16); options.putAddress(joined("-Djava.class.path=", all.add(16).getAddress())); options.add(8).putLong(0);
		var how = room(24); how.putInt(0x00150000); how.add(4).putInt(1); how.add(8).putAddress(options); how.add(16).putInt(0);
		if (((Create) (Object) find(library, text("JNI_CreateJavaVM"))).call(out, out.add(8), how) != 0) return 101; var vm = out.getAddress(); var env = out.add(8).getAddress();
		var name = all.add(24).getAddress(); for (var p = next(name, '.'); p.toLong() != 0; p = next(p, '.')) p.putByte((byte) '/');
		var main = ((One) (Object) jni(env, 6)).call(env, name); if (main.toLong() == 0) return 102; var method = ((Method) (Object) jni(env, 113)).call(env, main, text("main"), text("([Ljava/lang/String;)V"));
		var args = ((Array) (Object) jni(env, 172)).call(env, n - 4, ((One) (Object) jni(env, 6)).call(env, text("java/lang/String")), Address.fromLong(0));
		for (int i = 4; i < n; i++) ((Put) (Object) jni(env, 174)).call(env, args, i - 4, ((One) (Object) jni(env, 167)).call(env, all.add(i * 8).getAddress()));
		out.putAddress(args); ((Run) (Object) jni(env, 143)).call(env, main, method, out); var failed = ((Failed) (Object) jni(env, 228)).call(env); ((End) (Object) jni(vm, 3)).call(vm); return failed ? 1 : 0;
	}
}
