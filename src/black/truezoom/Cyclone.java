package black.truezoom;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Thunderfury's cyclone, which every hit spins up, with no cooldown: a towering funnel of wind and lightning that drifts
 * after the creature struck, catches the monsters around it, whirls them round and holds them in the air, then dies away
 * and drops them. Particles the server sends, so everyone nearby sees it, from far off.
 */
final class Cyclone {
	/** How long a cyclone lasts, in ticks: four seconds. */
	static final int TICKS = 80;
	/** How tall the funnel is, in blocks. */
	static final double HEIGHT = 7;
	/** How far from its centre it catches creatures, in blocks. */
	static final double REACH = 4.5;
	/** How high it holds what it catches, in blocks above where it touched down. */
	static final double HOVER = 1.8;
	private static final int GROW_TICKS = 8;
	private static final int FADE_TICKS = 20;
	private static final int ARMS = 4;
	private static final int STEPS = 24;
	/** The funnel's radius at the ground, in blocks, and how much it widens per block up. */
	private static final double FOOT = 0.5;
	private static final double FLARE = 0.45;
	/** How fast the funnel turns, in radians per tick, and how much each arm twists per block up. */
	private static final double SPIN = 0.55;
	private static final double TWIST = 0.9;
	/** How it moves what it catches: round, in toward its ring, and up toward the hover height; in blocks per tick. */
	private static final double WHIRL = 0.35;
	private static final double PULL = 0.12;
	private static final double RING = 1.0;
	private static final double LIFT = 0.25;
	private static final double MAX_RISE = 0.3;
	private static final double MAX_DROP = 0.15;
	/** How fast it drifts after its target, in blocks per tick. */
	private static final double DRIFT = 0.12;
	private static final int WHIRL_SOUND_EVERY = 20;
	private static final double TURN = 2 * Math.PI;
	private static final List<Cyclone> SPINNING = new ArrayList<>();

	private final ServerLevel level;
	private final LivingEntity target;
	private final LivingEntity attacker;
	private Vec3 centre;
	private int age;

	private Cyclone(ServerLevel level, LivingEntity target, LivingEntity attacker) {
		this.level = level;
		this.target = target;
		this.attacker = attacker;
		this.centre = target.position();
	}

	/** Spins up a new cyclone where {@code target} stands, with a burst of wind, however many are already spinning. */
	static void start(ServerLevel level, LivingEntity target, LivingEntity attacker) {
		Vec3 at = target.position();
		level.sendParticles(ParticleTypes.GUST_EMITTER_LARGE, true, true, at.x, at.y + 1, at.z, 1, 0, 0, 0, 0);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.BREEZE_WIND_CHARGE_BURST, SoundSource.PLAYERS, 1.2f, 0.6f);
		SPINNING.add(new Cyclone(level, target, attacker));
	}

	/** How many cyclones are spinning. */
	static int count() {
		return SPINNING.size();
	}

	/** One server tick: every cyclone spins once more, and the spent ones are gone. On the server thread only. */
	static void tickAll() {
		SPINNING.removeIf(c -> !c.tick());
	}

	/** Forgets every cyclone, as the server stops. */
	static void clear() {
		SPINNING.clear();
	}

	/** One tick of this cyclone; returns false once it's done. */
	private boolean tick() {
		if (age >= TICKS) {
			return false;
		}
		age++;
		if (target.isAlive() && target.level() == level) { // it wanders after its target, along the ground
			Vec3 toward = new Vec3(target.getX() - centre.x, 0, target.getZ() - centre.z);
			double distance = toward.length();
			if (distance > DRIFT) {
				centre = centre.add(toward.scale(DRIFT / distance));
			}
		}
		double strength = Math.min(1, Math.min((double) age / GROW_TICKS, (double) (TICKS - age) / FADE_TICKS));
		draw(strength);
		whirl();
		if (age % WHIRL_SOUND_EVERY == 0) {
			level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.BREEZE_WHIRL, SoundSource.PLAYERS, 1.0f, 0.5f);
		}
		return true;
	}

	/** The funnel: twisting arms of cloud shot through with sparks, a ring of dust where it touches down. */
	private void draw(double strength) {
		double height = HEIGHT * (0.3 + 0.7 * strength);
		for (int arm = 0; arm < ARMS; arm++) {
			for (int step = 0; step < STEPS; step++) {
				double up = height * step / STEPS;
				double radius = (FOOT + FLARE * up) * (0.4 + 0.6 * strength);
				double angle = age * SPIN + arm * TURN / ARMS + up * TWIST;
				SimpleParticleType kind = step % 5 == 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.CLOUD;
				send(kind, centre.x + Math.cos(angle) * radius, centre.y + up, centre.z + Math.sin(angle) * radius, 0);
			}
		}
		for (int i = 0; i < ARMS * 2; i++) { // the skirt of dust and wind at its foot
			double angle = -age * SPIN * 1.5 + i * TURN / (ARMS * 2);
			double radius = 1.4 * strength + 0.4;
			send(ParticleTypes.WHITE_SMOKE, centre.x + Math.cos(angle) * radius, centre.y + 0.15,
				centre.z + Math.sin(angle) * radius, 0.02);
		}
		if (age % 6 == 0) {
			send(ParticleTypes.SMALL_GUST, centre.x, centre.y + height * 0.5, centre.z, 0);
		}
	}

	/** Moves every monster in reach (and the creature struck, monster or not) round, in, and up. Never a player. */
	private void whirl() {
		AABB reach = new AABB(centre.x - REACH, centre.y - 1, centre.z - REACH, centre.x + REACH, centre.y + HEIGHT,
			centre.z + REACH);
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, reach,
			e -> e.isAlive() && e != attacker && !(e instanceof Player) && (e instanceof Enemy || e == target))) {
			double dx = e.getX() - centre.x, dz = e.getZ() - centre.z;
			double r = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
			if (r > REACH) {
				continue;
			}
			double round = WHIRL, in = PULL * (r - RING);
			double vx = -dz / r * round - dx / r * in;
			double vz = dx / r * round - dz / r * in;
			double vy = Math.clamp((centre.y + HOVER - e.getY()) * LIFT, -MAX_DROP, MAX_RISE);
			e.setDeltaMovement(vx, vy, vz);
			e.resetFallDistance(); // the cyclone sets them down; it isn't a fall
		}
	}

	private void send(SimpleParticleType kind, double x, double y, double z, double speed) {
		level.sendParticles(kind, true, true, x, y, z, 1, 0, 0, 0, speed);
	}
}
