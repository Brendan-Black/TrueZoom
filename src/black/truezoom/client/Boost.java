package black.truezoom.client;

/**
 * The boost: hold sprint and the speed climbs fast, tick by tick, up to a maximum; let go and it stops. Jumping during a
 * boost climbs the same way. No game types: the logic is tested on its own.
 */
final class Boost {
	/** The speed a boost starts at, in blocks per tick: a little above sprinting. */
	static final double START = 0.4;
	/** How much faster each tick of a boost is than the one before. */
	static final double GROWTH = 1.3;
	/** The speed a boosted jump starts at, in blocks per tick: a normal jump's. */
	static final double JUMP = 0.42;

	private final double maximum;
	private double speed;
	private double rising;

	/** @param maximum the top speed, in blocks per tick; at least {@link #START} */
	Boost(double maximum) {
		if (!(maximum >= START)) {
			throw new IllegalArgumentException("top speed " + maximum + " must be at least " + START + " blocks per tick");
		}
		this.maximum = maximum;
	}

	/** One game tick with sprint {@code held} or not; returns the speed to move at, or 0 when not boosting. */
	double tick(boolean held) {
		speed = !held ? 0 : speed == 0 ? START : Math.min(maximum, speed * GROWTH);
		return speed;
	}

	/**
	 * One game tick of the boosted jump: during a boost, a jump from the ground rises faster every tick, as the boost
	 * does, for as long as jump is held. Returns the speed to rise at, or 0 when not rising. Call after {@link #tick}.
	 *
	 * @param jumping  whether jump is held
	 * @param onGround whether the player stands on something: a boosted jump starts there, not in midair
	 */
	double rise(boolean jumping, boolean onGround) {
		if (!boosting() || !jumping) {
			rising = 0;
			return 0;
		}
		if (rising == 0 && !onGround) {
			return 0;
		}
		rising = rising == 0 ? JUMP : Math.min(maximum, rising * GROWTH);
		return rising;
	}

	/** Whether a boost is on: sprint is held. */
	boolean boosting() {
		return speed > 0;
	}
}
