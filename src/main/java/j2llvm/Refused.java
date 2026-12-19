package j2llvm;

import module java.base;

/** The program was not compiled. Carries every refusal found, not only the first. */
public final class Refused extends RuntimeException {
	public final List<Refusal> all;

	Refused(List<Refusal> all) {
		super(all.stream().map(Refusal::toString).distinct().collect(Collectors.joining("\n")));
		this.all = List.copyOf(all.stream().collect(Collectors.toMap(Refusal::toString, r -> r, (a, b) -> a, LinkedHashMap::new)).values());
	}
}
