package life.shizune.woodland.test;

/** Lets a run pick its test classes with {@code -Dwoodland.only=SimpleClassName[,Another]} (build.gradle: -PonlyTest). */
final class TestFilter {
	private TestFilter() {
	}

	static boolean skip(final Class<?> test) {
		String only = System.getProperty("woodland.only");
		return only != null && !only.isBlank() && !java.util.List.of(only.split(",")).contains(test.getSimpleName());
	}
}
