package black.truezoom.client;

import static black.truezoom.Check.eq;
import static black.truezoom.Check.fails;
import static black.truezoom.Check.ok;
import static black.truezoom.Check.tempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import black.graft.config.Config;

public final class BoostTest {
	private BoostTest() {}

	public static void run() throws IOException {
		Boost boost = new Boost(3.0);
		eq(0.0, boost.tick(false), "no sprint, no boost");
		ok(!boost.boosting(), "and the boost is off");
		eq(Boost.START, boost.tick(true), "holding sprint starts the boost at once");
		ok(boost.boosting(), "and the boost is on");
		eq(Boost.START * Boost.GROWTH, boost.tick(true), "each tick held, it's faster");
		double speed = 0;
		for (int i = 0; i < 20; i++) {
			speed = boost.tick(true);
		}
		eq(3.0, speed, "until it reaches the top speed");
		eq(0.0, boost.tick(false), "letting go stops it");
		ok(!boost.boosting(), "and the boost is off");
		eq(Boost.START, boost.tick(true), "holding sprint again starts over from the start");

		Boost jump = new Boost(3.0);
		eq(0.0, jump.rise(true, true), "no boost, no boosted jump");
		jump.tick(true);
		eq(Boost.JUMP, jump.rise(true, true), "jumping from the ground during a boost starts at a normal jump's speed");
		jump.tick(true);
		eq(Boost.JUMP * Boost.GROWTH, jump.rise(true, false), "and climbs faster every tick, off the ground now");
		double up = 0;
		for (int i = 0; i < 20; i++) {
			jump.tick(true);
			up = jump.rise(true, false);
		}
		eq(3.0, up, "up to the top speed");
		jump.tick(true);
		eq(0.0, jump.rise(false, false), "letting go of jump stops the climb");
		jump.tick(true);
		eq(0.0, jump.rise(true, false), "and jump in midair doesn't start it again");
		jump.tick(false);
		eq(0.0, jump.rise(true, true), "nor does jumping once the boost is over");

		fails(IllegalArgumentException.class, () -> new Boost(0.1), "a top speed below the start");
		fails(IllegalArgumentException.class, () -> new Boost(Double.NaN), "NaN isn't a speed");

		Path file = tempDir("settings").resolve("truezoom-client.properties");
		Config defaults = Config.load(BoostSettings.SPEC, file, "True Zoom client settings");
		eq(60.0, defaults.get(BoostSettings.BOOST_SPEED), "a top speed of 60 blocks a second by default");
		ok(Files.readString(file).contains("boost_top_speed=60.0"), "the settings file is written for players to edit");
	}
}
