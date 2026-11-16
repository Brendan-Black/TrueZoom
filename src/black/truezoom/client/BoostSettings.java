package black.truezoom.client;

import black.graft.config.ConfigSpec;
import black.graft.config.Setting;

/** True Zoom's client settings, in {@code config/truezoom-client.properties}. */
final class BoostSettings {
	static final Setting.Decimal BOOST_SPEED = new Setting.Decimal("boost_top_speed", 60.0, 10.0, 100.0,
		"The top speed of the boost (double-tap the boost key and hold), forward and up, in blocks per second. Sprinting is about 5.6.");
	static final ConfigSpec SPEC = ConfigSpec.of(BOOST_SPEED);

	private BoostSettings() {}
}
