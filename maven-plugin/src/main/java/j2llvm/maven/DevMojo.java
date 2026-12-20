package j2llvm.maven;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.stream.*;
import j2llvm.*;
import org.apache.maven.plugin.*;
import org.apache.maven.plugins.annotations.*;
import org.apache.maven.plugins.annotations.Mojo;

/** Stays, and builds the library or the program again a moment after one of its sources is saved. Stop it with q and Enter, or Ctrl+C. Its settings are those of the plugin, not of an execution. */
@Mojo(name = "dev", requiresDependencyResolution = ResolutionScope.COMPILE)
public final class DevMojo extends Settings {
	@Override public void execute() throws MojoExecutionException {
		var stop = new AtomicBoolean(); Thread.ofPlatform().daemon().name("j2llvm keys").start(() -> { try { for (int c; (c = System.in.read()) >= 0; ) if (c == 'q') { stop.set(true); return; } } catch (IOException e) { /* no keys then */ } });
		try {
			getLog().info("watching " + places().stream().map(Path::toString).collect(Collectors.joining(", ")) + "; stop with q and Enter");
			new Watch(places(), () -> used, () -> { try { all(); } catch (Exception e) { getLog().error(e); } }, stop::get).run();
		} catch (IOException e) { throw new MojoExecutionException("watching failed: " + e, e); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
	}
}
