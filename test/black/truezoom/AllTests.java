package black.truezoom;

import black.truezoom.client.BoostTest;

/** Runs every test group; exits non-zero if any check failed. */
public final class AllTests {
	private AllTests() {}

	public static void main(String[] args) {
		Check.group("boost (double tap, speeding up, jumping, top speed, settings)", BoostTest::run);
		System.exit(Check.summary());
	}
}
