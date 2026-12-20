package j2llvm.maven;

import module java.base;
import static org.junit.jupiter.api.Assertions.*;
import org.apache.maven.model.*;
import org.apache.maven.plugin.*;
import org.apache.maven.plugin.logging.*;
import org.apache.maven.project.MavenProject;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import j2llvm.Target;

/** Both goals on a project of two classes: one with an exported method, and one that calls it through the bindings, which are not there yet. */
class GoalsTest {
	static final String KERNEL = "package demo; import j2n.*; class Kernel { @Export(name = \"twice\") static int twice(int n) { return n * 2; } }", APP = "package demo; public class App { public static void main(String[] a) { System.out.println(KernelNative.twice(21)); } }";
	@TempDir Path folder; final List<String> said = new CopyOnWriteArrayList<>();

	private <T extends Settings> T goal(T m) throws Exception {
		write("demo/Kernel.java", KERNEL); write("demo/App.java", APP); var p = new MavenProject(); var b = new org.apache.maven.model.Build(); b.setDirectory(folder.resolve("target").toString()); b.setOutputDirectory(folder.resolve("target/classes").toString()); p.setBuild(b); p.setFile(folder.resolve("pom.xml").toFile()); p.setArtifacts(Set.of()); p.addCompileSourceRoot(folder.resolve("src").toString());
		m.project = p; m.name = "demo"; m.level = "2"; m.messages = true; m.bindings = true; m.librariesDirectory = folder.resolve("target/classes/native").toFile(); m.programsDirectory = folder.resolve("target").toFile(); m.bindingsDirectory = folder.resolve("target/generated").toFile();
		m.setLog(new SystemStreamLog() { @Override public void info(CharSequence s) { said.add(s.toString()); } @Override public void error(CharSequence s) { said.add("ERROR " + s); } }); return m;
	}
	private void write(String file, String text) throws IOException { var f = folder.resolve("src").resolve(file); Files.createDirectories(f.getParent()); Files.writeString(f, text); }
	private static String here(String name) { return Target.host().title() + "/" + j2n.Names.library(name, j2n.Names.system()); }

	@Test void library() throws Exception {
		var m = goal(new BuildMojo()); m.execute(); assertTrue(Files.exists(folder.resolve("target/classes/native").resolve(here("demo")))); assertTrue(Files.readString(folder.resolve("target/generated/demo/KernelNative.java")).contains("public static int twice(int n)"));
		assertEquals(List.of(folder.resolve("src").toString(), folder.resolve("target/generated").toString()), m.project.getCompileSourceRoots()); assertEquals(1, said.size()); assertTrue(said.getFirst().startsWith("target/classes/native/" + here("demo") + ", "), said.getFirst());
		m.execute();          // the bindings are a source folder now, and are not taken for the program's own
	}
	@Test void critical() throws Exception {
		var m = goal(new BuildMojo()); write("demo/Kernel.java", KERNEL.replace("\"twice\"", "\"twice\", critical = true")); m.execute(); assertTrue(Files.readString(folder.resolve("target/generated/demo/KernelNative.java")).contains("TWICE = LIBRARY.critical(\"twice\""));
	}
	@Test void everySystem() throws Exception {
		var m = goal(new BuildMojo()); m.targets = List.of("windows-x64", "WINDOWS_ARM64", "linux-x64", " linux-arm64 ", "macos-x64", "macos-arm64"); m.bindings = false; m.execute(); for (var f : List.of("windows-x64/demo.dll", "windows-arm64/demo.dll", "linux-x64/libdemo.so", "linux-arm64/libdemo.so", "macos-x64/libdemo.dylib", "macos-arm64/libdemo.dylib")) assertTrue(Files.exists(folder.resolve("target/classes/native").resolve(f)), f);
		assertEquals(1, m.project.getCompileSourceRoots().size()); assertFalse(Files.exists(folder.resolve("target/generated"))); m.targets = List.of("beos"); assertTrue(assertThrows(MojoExecutionException.class, m::execute).getMessage().contains("there are windows-x64, linux-x64, windows-arm64, linux-arm64, macos-x64, macos-arm64"));
	}
	@Test void program() throws Exception {
		write("demo/Tool.java", "package demo; public class Tool { public static void main(String[] a) { System.out.println(\"tool \" + a.length); } }"); var m = goal(new BuildMojo()); m.main = "demo.Tool"; m.execute(); var exe = folder.resolve("target").resolve(Target.host().title().startsWith("windows") ? "demo.exe" : "demo");
		var p = new ProcessBuilder(exe.toString(), "x").start(); assertEquals("tool 1", new String(p.getInputStream().readAllBytes()).strip()); assertEquals(1, m.project.getCompileSourceRoots().size());
		m.targets = List.of("windows-x64", "linux-x64"); m.execute(); assertTrue(Files.exists(folder.resolve("target/demo-windows-x64.exe")) && Files.exists(folder.resolve("target/demo-linux-x64")));
	}
	@Test void refused() throws Exception {
		var m = goal(new BuildMojo()); write("demo/Kernel.java", KERNEL.replace("n * 2", "new int[n].length")); assertThrows(MojoFailureException.class, m::execute); assertTrue(said.getFirst().startsWith("ERROR Kernel.java:1: [H1-array]"), said.toString()); assertFalse(Files.exists(folder.resolve("target/classes/native")));
		said.clear(); write("demo/Kernel.java", KERNEL.replace("n * 2", "wrong")); assertThrows(MojoFailureException.class, m::execute); assertTrue(said.getFirst().contains("cannot find symbol"), said.toString()); m.skip = true; said.clear(); m.execute(); assertEquals(List.of("skipped"), said);
	}
	@Test @Timeout(60) void dev() throws Exception {
		var in = System.in; try (var keys = new PipedOutputStream()) {
			System.setIn(new PipedInputStream(keys)); var m = goal(new DevMojo()); var t = Thread.ofPlatform().start(() -> { try { m.execute(); } catch (MojoExecutionException e) { said.add(e.toString()); } });
			until(2); write("demo/Kernel.java", KERNEL.replace("n * 2", "n + n + 0")); until(3); write("demo/App.java", APP + "// changed"); Thread.sleep(1500); assertEquals(3, said.size(), said.toString()); write("demo/Kernel.java", KERNEL.replace("n * 2", "wrong")); until(4); write("demo/Kernel.java", KERNEL); var all = said.size(); while (said.size() == all || !said.getLast().contains(" bytes, in ")) Thread.sleep(20);
			keys.write('q'); keys.flush(); t.join(); assertTrue(said.getFirst().startsWith("watching "));
		} finally { System.setIn(in); }
	}
	private void until(int lines) throws InterruptedException { while (said.size() < lines) Thread.sleep(20); }
}
