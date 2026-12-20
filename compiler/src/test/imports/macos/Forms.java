import j2n.*;

/** Functions that macOS has twice: an old form under the plain name, and under another the one that C's headers mean. Takes a folder, and a file of known size in it. */
public class Forms {
	@Import(name = "stat") static native int stat(Address file, Address answer);
	@Import(name = "lstat", module = "c") static native int lstat(Address file, Address answer);
	@Import(name = "fstat") static native int fstat(int file, Address answer);
	@Import(name = "fstatat") static native int fstatat(int folder, Address file, Address answer, int how);
	@Import(name = "open") static native int open(Address file, int how);
	@Import(name = "open") static native int make(Address file, int how, int rights);
	@Import(name = "realpath") static native Address real(Address file, Address answer);
	@Import(name = "opendir") static native Address folder(Address name);
	@Import(name = "readdir") static native Address next(Address folder);
	@Import(name = "strcmp") static native int compare(Address a, Address b);
	@Import(name = "malloc") static native Address room(long n);

	static Address text(String s) { var p = room(s.length() + 1); for (int i = 0; i < s.length(); i++) p.add(i).putByte((byte) s.charAt(i)); p.add(s.length()).putByte((byte) 0); return p; }
	static String size(int result, Address answer) { var r = result + ":" + answer.add(96).getLong(); answer.add(96).putLong(-1); return r; }

	public static void main(String[] args) {
		var file = text(args[0] + "/" + args[1]); var answer = room(512); System.out.println(size(stat(file, answer), answer) + " " + size(lstat(file, answer), answer) + " " + size(fstat(open(file, 0), answer), answer) + " " + size(fstatat(-2, file, answer, 0), answer));
		System.out.println(real(text(args[0] + "/../none"), Address.fromLong(0)).toLong() + " " + (real(file, Address.fromLong(0)).toLong() != 0));
		var found = 0; var name = text(args[1]); var all = folder(text(args[0])); for (var e = next(all); e.toLong() != 0; e = next(all)) if (compare(e.add(21), name) == 0) found++; System.out.println(found);
		System.out.println(fstat(make(text(args[0] + "/new"), 0x201, 0640), answer) + ":" + (answer.add(4).getShort() & 0777));
	}
}
