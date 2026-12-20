package j2llvm;

import module java.base;

/** Builds again whenever something changes that the result was made from, in a JVM that stays: from the third time on that takes a fraction of a second. */
public final class Watch {
	private final List<Path> places; private final Supplier<Set<Path>> used; private final Runnable build; private final BooleanSupplier stop;
	private Map<Path, String> seen; private final Set<Path> folders = new HashSet<>();

	/** The places of sources or class files to look at, the sources the last build used, what builds them, and when to stop. 'build' has to say itself what goes wrong. */
	public Watch(List<Path> places, Supplier<Set<Path>> used, Runnable build, BooleanSupplier stop) { this.places = places.stream().map(p -> p.toAbsolutePath().normalize()).toList(); this.used = used; this.build = build; this.stop = stop; }

	public void run() throws IOException, InterruptedException {
		try (var service = FileSystems.getDefault().newWatchService()) {
			seen = look(); build.run(); var last = System.nanoTime(); var quiet = false;
			while (!stop.getAsBoolean()) {
				register(service); var key = service.poll(1, TimeUnit.SECONDS); for (; key != null; key = service.poll()) { key.pollEvents(); key.reset(); }          // without an event it is looked at anyway: not every file system has them
				var now = look(); if (now.equals(seen)) { if (!quiet && System.nanoTime() - last > 120_000_000_000L) { quiet = true; System.gc(); } continue; }
				for (var again = now; ; now = again) { Thread.sleep(12); again = look(); if (again.equals(now)) break; }          // until whoever writes is done
				var changed = new TreeSet<Path>(); for (var f : now.entrySet()) if (!f.getValue().equals(seen.get(f.getKey()))) changed.add(f.getKey()); for (var f : seen.keySet()) if (!now.containsKey(f)) changed.add(f);
				seen = now; if (changed.stream().anyMatch(this::matters)) { build.run(); last = System.nanoTime(); quiet = false; }
			}
		}
	}
	/** In a folder of sources only some belong to the library. The others may be changed, the classes that call it among them. */
	private boolean matters(Path f) {
		if (!f.toString().endsWith(".java") || used.get().isEmpty() || used.get().contains(f)) return true; try { return Files.exists(f) && Sources.exports(f); } catch (IOException e) { return true; }
	}
	private Map<Path, String> look() throws IOException {
		var r = new HashMap<Path, String>();
		for (var p : places) if (Files.exists(p)) Files.walkFileTree(p, new SimpleFileVisitor<>() {
			@Override public FileVisitResult visitFile(Path f, BasicFileAttributes a) { var n = f.toString(); if (n.endsWith(".java") || n.endsWith(".class") || n.endsWith(".jar")) r.put(f, a.lastModifiedTime().toMillis() + " " + a.size()); return FileVisitResult.CONTINUE; }
			@Override public FileVisitResult visitFileFailed(Path f, IOException e) { return FileVisitResult.CONTINUE; }          // gone in between
		});
		return r;
	}
	private void register(WatchService service) throws IOException {
		var all = new LinkedHashSet<Path>(); for (var p : places) if (Files.isDirectory(p)) try (var below = Files.walk(p)) { below.filter(Files::isDirectory).forEach(all::add); } else if (p.getParent() != null) all.add(p.getParent());
		folders.retainAll(all); for (var f : all) if (folders.add(f)) f.register(service, StandardWatchEventKinds.ENTRY_CREATE, StandardWatchEventKinds.ENTRY_MODIFY, StandardWatchEventKinds.ENTRY_DELETE);
	}
}
