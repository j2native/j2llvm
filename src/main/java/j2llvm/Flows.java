package j2llvm;

import module java.base;

/**
 * Which classes really reach each field, parameter, result and meeting point. The program is translated again and again until no set grows;
 * so a field of type Object or of an interface needs room only for what is put into it, and a call through it only those targets.
 */
final class Flows {
	private final Map<String, Set<String>> sets = new HashMap<>(), readers = new HashMap<>();
	/** The methods that asked for something that has grown since, and the one that asks now. */
	final Set<String> stale = new LinkedHashSet<>(); String reader;
	int version;

	Set<String> get(String place) { if (reader != null) readers.computeIfAbsent(place, _ -> new HashSet<>()).add(reader); return sets.getOrDefault(place, Set.of()); }
	void add(String place, Set<String> more) {
		var now = sets.getOrDefault(place, Set.of()); if (now.containsAll(more)) return;
		var all = new TreeSet<>(now); all.addAll(more); sets.put(place, Collections.unmodifiableSet(all)); version++; stale.addAll(readers.getOrDefault(place, Set.of()));
	}
}
