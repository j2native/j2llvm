import module java.base;

/**
 * java MacNames.java <zig>/lib/libc/darwin/libSystem.tbd > ../src/main/resources/j2llvm/libsystem.txt
 * Which functions and data C's library has on macOS: read from Apple's own list, which zig keeps for the same purpose. A line for the names that both
 * processors have, and one for what only one of them has. The list says nothing about versions: a function that came after macOS 11 is found while linking too.
 */
class MacNames {
	static final Map<String, String> PROCESSORS = Map.of("x86_64-macos", "macos-x64", "arm64-macos", "macos-arm64", "arm64e-macos", "macos-arm64");
	/** Parts that only Apple's own programs use; no header tells of them. */
	static final Set<String> PRIVATE = Set.of("corecrypto", "system_configuration", "system_containermanager", "system_coreservices", "system_darwindirectory", "system_eligibility", "system_featureflags", "system_networkextension", "system_secinit", "system_symptoms", "system_trial");

	public static void main(String[] a) throws IOException {
		var names = new TreeMap<String, Set<String>>(); var part = Pattern.compile("install-name:\\s*'/usr/lib/(?:system/)?lib([^.']+)"); var list = Pattern.compile("- targets:\\s*\\[([^]]*)]\\s*((?:[a-z-]+:\\s*\\[[^]]*]\\s*)+)"); var kind = Pattern.compile("([a-z-]+):\\s*\\[([^]]*)]");
		for (var document : Files.readString(Path.of(a[0])).split("(?m)^--- ")) {
			var called = part.matcher(document); if (!called.find() || PRIVATE.contains(called.group(1))) continue; var lists = list.matcher(document);
			while (lists.find()) { var on = words(lists.group(1)).map(PROCESSORS::get).filter(Objects::nonNull).toList(); var kinds = kind.matcher(lists.group(2)); while (kinds.find()) if (kinds.group(1).endsWith("symbols")) words(kinds.group(2)).filter(s -> s.startsWith("_")).forEach(s -> names.computeIfAbsent(s.substring(1), _ -> new TreeSet<>()).addAll(on)); }
		}
		for (var on : List.of(Set.of("macos-arm64", "macos-x64"), Set.of("macos-arm64"), Set.of("macos-x64"))) System.out.print((on.size() == 2 ? "macos" : on.iterator().next()) + " " + names.entrySet().stream().filter(e -> e.getValue().equals(on)).map(Map.Entry::getKey).collect(Collectors.joining(" ")) + "\n");
	}
	static Stream<String> words(String s) { return Arrays.stream(s.split(",")).map(w -> w.strip().replace("'", "")).filter(w -> !w.isEmpty()); }
}
