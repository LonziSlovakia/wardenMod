package sk.kormos.wardenway.gametest;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Runs only the tests that were asked for, so a change doesn't re-run everything:
 *   gradlew runClientGameTest -Ptests=wisp,colossus
 * Names are test classes (V12FeaturesTest, SculkRealmTest, VisualShowcaseTest) or sections of V12FeaturesTest
 * (the method names in its runTest, e.g. wisp, v13, bookPages). No -Ptests = everything.
 */
final class TestFilter {
	private static final Set<String> NAMES = Arrays.stream(System.getProperty("wardenheart.tests", "").split(","))
			.map(name -> name.trim().toLowerCase(Locale.ROOT)).filter(name -> !name.isEmpty()).collect(Collectors.toSet());

	private TestFilter() {
	}

	// True when nothing was picked (run all) or when any of the names was picked.
	// Only when named on purpose (-Ptests=perf): never part of a full run.
	static boolean asked(final String name) {
		return NAMES.contains(name.toLowerCase(Locale.ROOT));
	}

	static boolean on(final String... names) {
		return NAMES.isEmpty() || Arrays.stream(names).anyMatch(name -> NAMES.contains(name.toLowerCase(Locale.ROOT)));
	}
}
