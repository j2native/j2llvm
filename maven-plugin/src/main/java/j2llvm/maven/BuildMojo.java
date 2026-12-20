package j2llvm.maven;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.stream.*;
import org.apache.maven.plugin.*;
import org.apache.maven.plugins.annotations.*;
import org.apache.maven.plugins.annotations.Mojo;

/**
 * Builds a native library from the methods marked @Export in the project's sources, and the classes through which the JVM calls it; or, with a main
 * class, a native program. It runs before the project is compiled, so classes of the same project can call the library.
 */
@Mojo(name = "build", defaultPhase = LifecyclePhase.GENERATE_SOURCES, requiresDependencyResolution = ResolutionScope.COMPILE, threadSafe = true)
public final class BuildMojo extends Settings {
	@Override public void execute() throws MojoExecutionException, MojoFailureException {
		if (skip) { getLog().info("skipped"); return; }
		try { if (!all()) throw new MojoFailureException("j2llvm wrote nothing, see above"); } catch (MojoExecutionException | MojoFailureException e) { throw e; } catch (Exception e) { throw new MojoExecutionException("j2llvm itself failed: " + e, e); }
		if (bindings && !program()) project.addCompileSourceRoot(bindingsDirectory.getPath());
	}
}
