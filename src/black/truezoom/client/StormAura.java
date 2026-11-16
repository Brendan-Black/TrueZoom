package black.truezoom.client;

import black.truezoom.Thunderfury;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * The storm around Thunderfury while it's held: lightning crackling along the blade, and wind swirling up around it. Every
 * client draws it for every player it sees holding the sword, so it costs the server nothing.
 */
final class StormAura {
	/** Where the grip sits, from the player's feet: up, to the right, and forward, in blocks. */
	private static final double HAND_UP = 0.75;
	private static final double HAND_RIGHT = 0.4;
	private static final double HAND_FORWARD = 0.2;
	/** How the enlarged blade runs from the grip: forward and up, in blocks. */
	private static final double BLADE_FORWARD = 0.9;
	private static final double BLADE_UP = 1.4;
	private static final int SPARKS = 2;
	private static final int WISPS = 3;
	/** How far the wind swirls from the blade, in blocks, and how fast it turns, in radians per tick. */
	private static final double SWIRL_RADIUS = 0.45;
	private static final double SWIRL_SPEED = 0.5;
	private static final double SWIRL_DRIFT = 0.04;
	private static final int GUST_EVERY = 15;
	private static final double DEGREES = Math.PI / 180;
	private static final double TURN = 2 * Math.PI;

	private StormAura() {}

	/** One client tick: draws the storm around everyone holding Thunderfury. */
	static void tick(Minecraft client) {
		ClientLevel level = client.level;
		if (level == null || client.isPaused()) {
			return;
		}
		long time = level.getGameTime();
		for (AbstractClientPlayer player : level.players()) {
			if (Thunderfury.held(player) && !player.isInvisible()) {
				draw(level, player, time);
			}
		}
	}

	private static void draw(ClientLevel level, AbstractClientPlayer player, long time) {
		double yaw = player.yBodyRot * DEGREES;
		Vec3 forward = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
		Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
		Vec3 grip = player.position().add(0, HAND_UP, 0).add(right.scale(HAND_RIGHT)).add(forward.scale(HAND_FORWARD));
		Vec3 blade = forward.scale(BLADE_FORWARD).add(0, BLADE_UP, 0);
		RandomSource random = player.getRandom();

		for (int i = 0; i < SPARKS; i++) {
			Vec3 at = grip.add(blade.scale(random.nextDouble()));
			level.addParticle(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, random.nextGaussian() * 0.05,
				random.nextGaussian() * 0.05, random.nextGaussian() * 0.05);
		}

		// Wisps of wind circle the blade, each at its own height, and drift up as they go.
		Vec3 axis = blade.normalize();
		Vec3 across = axis.cross(new Vec3(0, 1, 0)).normalize();
		Vec3 around = axis.cross(across);
		for (int i = 0; i < WISPS; i++) {
			double along = (i + 0.5) / WISPS;
			double angle = time * SWIRL_SPEED + i * TURN / WISPS;
			Vec3 offset = across.scale(Math.cos(angle) * SWIRL_RADIUS).add(around.scale(Math.sin(angle) * SWIRL_RADIUS));
			Vec3 at = grip.add(blade.scale(along)).add(offset);
			Vec3 spin = across.scale(-Math.sin(angle)).add(around.scale(Math.cos(angle))).scale(SWIRL_DRIFT);
			level.addParticle(ParticleTypes.WHITE_SMOKE, at.x, at.y, at.z, spin.x, spin.y + SWIRL_DRIFT, spin.z);
		}

		if (time % GUST_EVERY == 0) {
			Vec3 tip = grip.add(blade);
			level.addParticle(ParticleTypes.SMALL_GUST, tip.x, tip.y, tip.z, 0, 0, 0);
		}
	}
}
