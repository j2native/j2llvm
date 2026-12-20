package j2llvm.maven;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.stream.*;
import j2llvm.*;
import j2n.*;
import org.apache.maven.plugin.*;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.project.MavenProject;

/** What both goals are told, and one build made from it. */
abstract class Settings extends AbstractMojo {
	@Parameter(defaultValue = "${project}", readonly = true) MavenProject project;
	/** What the library or the program is called: shapes gives shapes.dll, libshapes.so, libshapes.dylib or shapes.exe. */
	@Parameter(property = "j2llvm.name", defaultValue = "${project.artifactId}") String name;
	/** The class whose main(String[]) the program starts with. Without it, and without entry, the result is a library of all methods marked @Export. */
	@Parameter(property = "j2llvm.main") String main;
	/** The exported method a program without a heap starts at. */
	@Parameter(property = "j2llvm.entry") String entry;
	/** The systems to build for, whatever system this is: windows-x64, windows-arm64, linux-x64, linux-arm64, macos-x64, macos-arm64. Default: this one. */
	@Parameter(property = "j2llvm.targets") List<String> targets;
	/** How hard LLVM optimises for speed, 0 to 3, or for size, s or z. */
	@Parameter(property = "j2llvm.level", defaultValue = "2") String level;
	/** The processor to compile for, in LLVM's words: x86-64-v3, or native. Default: any processor of the system. */
	@Parameter(property = "j2llvm.cpu") String cpu;
	/** Objects live on a heap that only grows. A program with a main class always has one. */
	@Parameter(property = "j2llvm.heap", defaultValue = "false") boolean heap;
	/** Say what happened when an exception ends the program. */
	@Parameter(property = "j2llvm.messages", defaultValue = "true") boolean messages;
	/** Libraries that @Import methods come from, where @Import itself names none: files, or names of those that are part of this Windows, such as ucrtbase. */
	@Parameter List<File> link;
	/** The folders with the sources. Default: those of the project. */
	@Parameter List<File> sources;
	/** Where a library goes, in a folder for each system, such as windows-x64. Default: native in the project's classes, so that it is in the jar and the JVM finds it. */
	@Parameter(defaultValue = "${project.build.outputDirectory}/native") File librariesDirectory;
	/** Where a program goes. With more than one system each gets the system's name at its end. */
	@Parameter(defaultValue = "${project.build.directory}") File programsDirectory;
	/** Write the classes through which the JVM calls a library, and compile them with the project. */
	@Parameter(property = "j2llvm.bindings", defaultValue = "true") boolean bindings;
	@Parameter(defaultValue = "${project.build.directory}/generated-sources/j2llvm") File bindingsDirectory;
	@Parameter(property = "j2llvm.skip", defaultValue = "false") boolean skip;

	boolean program() { return main != null || entry != null; }
	List<Target> systems() throws MojoExecutionException {
		if (targets == null || targets.isEmpty()) return List.of(Target.host()); var r = new ArrayList<Target>();
		for (var t : targets) try { r.add(Target.of(t)); } catch (IllegalArgumentException e) { throw new MojoExecutionException(e.getMessage()); }
		return r;
	}

	List<Path> places() { return (sources != null && !sources.isEmpty() ? sources.stream().map(File::toPath) : project.getCompileSourceRoots().stream().map(Path::of)).filter(Files::isDirectory).toList(); }
	Path result(Target t, boolean several) {
		if (!program()) return librariesDirectory.toPath().resolve(t.title()).resolve(Names.library(name, t.system()));
		return programsDirectory.toPath().resolve(name + (several ? "-" + t.title() : "") + (t.system().equals("windows") ? ".exe" : ""));
	}
	Build build(Target t) throws Exception {
		if (!List.of("0", "1", "2", "3", "s", "z").contains(level)) throw new MojoExecutionException("level is 0, 1, 2, 3, s or z, not " + level);
		var b = new Build(); b.target = t; b.main = main; b.entry = entry; b.level = level; b.cpu = cpu; b.heap = heap; b.messages = messages; if (link != null) b.libraries = link.stream().map(f -> !f.exists() && project.getBasedir().equals(f.getParentFile()) ? Path.of(f.getName()) : f.toPath()).toList(); if (bindings && !program()) b.bindings = bindingsDirectory.toPath();
		b.classpath = project.getCompileClasspathElements().stream().map(Path::of).filter(p -> Files.exists(p) && !p.equals(Path.of(project.getBuild().getOutputDirectory()))).toList(); b.log = new PrintStream(OutputStream.nullOutputStream()) { @Override public void println(String s) { getLog().info(s); } }; return b;
	}
	/** Builds for every system, and says what could not be. */
	boolean all() throws Exception {
		var systems = systems(); var places = places();
		for (var t : systems) { var out = result(t, systems.size() > 1); var b = build(t); try { b.run(places, out); } catch (Refused | Sources.Wrong e) { for (var l : e.getMessage().lines().toList()) getLog().error(l); return false; } catch (IllegalArgumentException | IOException e) { getLog().error(e.getMessage()); return false; } used = b.used; getLog().info(shown(out) + ", " + Files.size(out) + " bytes, in " + b.took); }
		return true;
	}
	Set<Path> used = Set.of();
	private String shown(Path p) { var home = project.getBasedir().toPath().toAbsolutePath(); return p.startsWith(home) ? home.relativize(p).toString().replace('\\', '/') : p.toString(); }
}
