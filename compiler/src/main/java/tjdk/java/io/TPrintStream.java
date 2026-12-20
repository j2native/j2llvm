package tjdk.java.io;

import j2llvm.rt.*;

/** The two streams a program starts with, in UTF-8 and without a buffer. */
public final class TPrintStream {
	private final boolean error;
	public TPrintStream(boolean error) { this.error = error; }

	public void print(String s) { Print.text(error, s == null ? "null" : s); }
	public void print(Object o) { print(String.valueOf(o)); }
	public void print(int v) { print(String.valueOf(v)); }
	public void print(long v) { print(String.valueOf(v)); }
	public void print(double v) { print(String.valueOf(v)); }
	public void print(float v) { print(String.valueOf(v)); }
	public void print(char v) { print(String.valueOf(v)); }
	public void print(boolean v) { print(String.valueOf(v)); }
	public void print(char[] v) { print(new String(v)); }
	public void println() { print(Sys.line()); }
	public void println(String s) { print(s + Sys.line()); }
	public void println(Object o) { println(String.valueOf(o)); }
	public void println(int v) { println(String.valueOf(v)); }
	public void println(long v) { println(String.valueOf(v)); }
	public void println(double v) { println(String.valueOf(v)); }
	public void println(float v) { println(String.valueOf(v)); }
	public void println(char v) { println(String.valueOf(v)); }
	public void println(boolean v) { println(String.valueOf(v)); }
	public void println(char[] v) { println(new String(v)); }
	public void flush() { }
}
