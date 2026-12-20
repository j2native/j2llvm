package j2llvm;

import module java.base;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;

/** Programs that cannot keep their meaning without a heap, in src/test/refused. A comment on the line names the rule that must refuse it; every other line must pass. */
class RefusalsTest {
	static Stream<String> programs() throws IOException { return Files.list(Path.of("src/test/refused")).map(p -> p.getFileName().toString().replace(".java", "")).sorted(); }

	@ParameterizedTest @MethodSource("programs") void refused(String name) throws Exception { refused("refused", name, false); }
	@ParameterizedTest @ValueSource(strings = "Outside") void refusedWithAHeap(String name) throws Exception { refused("refused-heap", name, true); }

	private static void refused(String folder, String name, boolean heap) throws Exception {
		var source = Files.readString(Path.of("src/test", folder, name + ".java")); var wanted = new TreeSet<String>(); var lines = source.lines().toList(); var code = Pattern.compile("// ([A-Z]\\d-[a-z]+)");
		for (int i = 0; i < lines.size(); i++) { var m = code.matcher(lines.get(i)); if (m.find()) wanted.add(name + ".java:" + (i + 1) + " " + m.group(1)); }
		var classes = Twice.javac(Path.of("target", "refused", name).toAbsolutePath(), Map.of(name + ".java", source));
		var e = assertThrows(Refused.class, () -> new Compiler(Sources.read(List.of(classes), List.of(), null).classes(), Target.WINDOWS_X64, true, heap).compile());
		assertEquals(String.join("\n", wanted), e.all.stream().map(r -> r.where().replaceAll(" .*", "") + " " + r.code()).distinct().sorted().collect(Collectors.joining("\n")), () -> e.getMessage().lines().filter(l -> !l.startsWith("    ")).collect(Collectors.joining("\n")));
	}
}
