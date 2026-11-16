package black.truezoom;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Thunderfury, Blessed Blade of the Windseeker: a fast sword. Every hit spins up a {@link Cyclone}, and some call down chain
 * lightning, which strikes the target and the nearest monsters around it and slows the target.
 */
public final class Thunderfury extends Item {
	/** The chance that a hit also calls down the lightning. */
	static final float CHANCE = 0.2f;
	/** What the lightning does to each creature it strikes, in half-hearts. */
	static final float DAMAGE = 6f;
	/** How many monsters near the target the lightning jumps to. */
	static final int CHAINS = 4;
	/** How far from the target the lightning reaches, in blocks. */
	static final double REACH = 8;
	/** How long the target is slowed, in ticks: 12 seconds. */
	static final int SLOW_TICKS = 12 * 20;

	/** Whether {@code entity} holds Thunderfury, in either hand. */
	public static boolean held(LivingEntity entity) {
		return entity.getMainHandItem().getItem() instanceof Thunderfury || entity.getOffhandItem().getItem() instanceof Thunderfury;
	}

	Thunderfury(Properties properties) {
		super(properties);
	}

	@Override
	public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		super.postHurtEnemy(stack, target, attacker);
		if (target.level() instanceof ServerLevel level) {
			Cyclone.start(level, target, attacker); // every hit, with no cooldown
			if (attacker.getRandom().nextFloat() < CHANCE) {
				strike(level, target, attacker);
			}
		}
	}

	/**
	 * Calls down the lightning: on {@code target} and on up to {@link #CHAINS} monsters near it, nearest first.
	 *
	 * @return every creature struck, the target first
	 */
	static List<LivingEntity> strike(ServerLevel level, LivingEntity target, LivingEntity attacker) {
		List<LivingEntity> struck = new ArrayList<>();
		struck.add(target);
		level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(REACH),
			e -> e != target && e != attacker && e.isAlive() && e instanceof Enemy)
			.stream()
			.sorted(Comparator.comparingDouble(e -> e.distanceToSqr(target)))
			.limit(CHAINS)
			.forEach(struck::add);

		for (LivingEntity e : struck) {
			LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
			if (bolt != null) {
				bolt.setVisualOnly(true); // the light and thunder; the damage is below, and sets nothing on fire
				bolt.snapTo(e.position());
				level.addFreshEntity(bolt);
			}
			e.setInvulnerableTime(0); // the target was just hit by the sword, which would otherwise shield it
			e.hurtServer(level, level.damageSources().indirectMagic(attacker, attacker), DAMAGE);
		}
		target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SLOW_TICKS, 0), attacker);
		return struck;
	}
}
