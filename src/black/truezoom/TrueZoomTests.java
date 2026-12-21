package black.truezoom;

import black.graft.ContentName;
import black.graft.Registered;
import black.graft.Setup;
import java.util.List;
import java.util.Objects;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * True Zoom's game tests, run in a real world by {@code gradle gameTest}, on Graft's loader. Each has its
 * test instance in {@code data/truezoom/test_instance/}.
 */
final class TrueZoomTests {
	private static final BlockPos SPOT = new BlockPos(0, 1, 0);

	private TrueZoomTests() {}

	static void declare(Setup setup, Registered<Block> block, Registered<BlockItem> blockItem, Registered<Item> snack, Registered<Item> thunderfury) {
		setup.gameTest(new ContentName("places_block"), helper -> {
			helper.setBlock(SPOT, block.get());
			helper.assertBlockPresent(block.get(), SPOT);
			helper.succeed();
		});

		// Breaking it drops it: its loot table, from True Zoom's data, was loaded.
		setup.gameTest(new ContentName("drops_itself"), helper -> {
			helper.setBlock(SPOT, block.get());
			helper.getLevel().destroyBlock(helper.absolutePos(SPOT), true);
			helper.succeedWhen(() -> helper.assertItemEntityPresent(blockItem.get(), SPOT, 2.0));
		});

		setup.gameTest(new ContentName("snack_is_food"), helper -> {
			ItemStack stack = new ItemStack(snack.get());
			FoodProperties food = stack.get(DataComponents.FOOD);
			helper.assertTrue(food != null, "the zoom snack has food properties");
			helper.assertValueEqual(1, Objects.requireNonNull(food).nutrition(), "the zoom snack's nutrition");
			helper.succeed();
		});

		// Thunderfury's lightning: it strikes the target and the nearest creatures, at most four of them, animals too.
		setup.gameTest(new ContentName("thunderfury_chains"), helper -> {
			helper.assertTrue(thunderfury.get() instanceof Thunderfury, "Thunderfury is a Thunderfury");
			Zombie target = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, SPOT);
			Zombie attacker = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, SPOT.east(3));
			for (int i = 0; i < Thunderfury.CHAINS + 1; i++) {
				helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, SPOT.north(i + 1));
			}
			Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, SPOT.south());

			List<LivingEntity> struck = Thunderfury.strike(helper.getLevel(), target, attacker);
			helper.assertValueEqual(1 + Thunderfury.CHAINS, struck.size(), "creatures struck");
			helper.assertTrue(!struck.contains(attacker), "the lightning spares whoever swung");
			helper.assertTrue(struck.contains(pig), "the lightning strikes animals too");
			for (LivingEntity e : struck) {
				helper.assertTrue(e.getHealth() < e.getMaxHealth(), "each creature struck is hurt");
			}
			helper.assertTrue(target.hasEffect(MobEffects.SLOWNESS), "the target is slowed");
			helper.succeed();
		});

		// Every hit spins up cyclones, with no cooldown: on the target and the four creatures nearest it. They lift the target and
		// strikes the rest. (Only the target's lift is checked: one a few blocks out can sit in a chunk the test server loads but doesn't tick.)
		setup.gameTest(new ContentName("thunderfury_cyclone"), helper -> {
			Zombie target = helper.spawn(EntityTypes.ZOMBIE, SPOT);
			Zombie attacker = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, SPOT.east(3));
			List<Zombie> around = List.of(helper.spawn(EntityTypes.ZOMBIE, SPOT.north(2)), helper.spawn(EntityTypes.ZOMBIE, SPOT.west(2)),
				helper.spawn(EntityTypes.ZOMBIE, SPOT.south(2)));
			Pig pig = helper.spawn(EntityTypes.PIG, SPOT.north(2).west(2));
			Zombie farther = helper.spawn(EntityTypes.ZOMBIE, SPOT.south(6));
			int before = Cyclone.count();
			List<LivingEntity> caught = Cyclone.spread(helper.getLevel(), target, attacker);
			Cyclone.spread(helper.getLevel(), target, attacker);
			helper.assertValueEqual(Cyclone.count(), before + 2 * Cyclone.MOST, "cyclones after two hits in the same tick");
			helper.assertTrue(caught.containsAll(around) && caught.contains(pig), "the four creatures nearest the target get cyclones");
			helper.assertTrue(!caught.contains(farther), "and no more: a hit makes five cyclones at most");
			helper.assertTrue(!caught.contains(attacker), "never whoever swung");
			double ground = target.getY();
			helper.succeedWhen(() -> {
				helper.assertTrue(target.getY() > ground + 1, "the cyclone lifts the target");
				for (Zombie z : around) {
					helper.assertTrue(z.getHealth() < z.getMaxHealth(), "the cyclone strikes the creatures around the target");
				}
			});
		});

		// A crew villager beside the target is spared by the lightning and the cyclones; an untagged one is not. The one struck is hit tagged or not.
		setup.gameTest(new ContentName("thunderfury_spares_crew"), helper -> {
			Zombie target = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, SPOT);
			Zombie attacker = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, SPOT.east(3));
			LivingEntity crew = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, SPOT.north());
			crew.addTag(Cyclone.SPARED_TAG_PREFIX + "00000000-0000-0000-0000-000000000001");
			LivingEntity stranger = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, SPOT.south());
			List<LivingEntity> caught = Cyclone.spread(helper.getLevel(), target, attacker);
			helper.assertTrue(!caught.contains(crew), "the cyclones spare a tagged villager");
			helper.assertTrue(caught.contains(stranger), "the cyclones go for an untagged one");
			List<LivingEntity> struck = Thunderfury.strike(helper.getLevel(), target, attacker);
			helper.assertTrue(!struck.contains(crew), "the lightning spares a tagged villager");
			helper.assertTrue(struck.contains(stranger), "the lightning strikes an untagged one");
			helper.assertTrue(crew.getHealth() == crew.getMaxHealth(), "the tagged villager is unhurt");
			helper.assertTrue(stranger.getHealth() < stranger.getMaxHealth(), "the untagged villager is hurt");
			target.addTag(Cyclone.SPARED_TAG_PREFIX + "00000000-0000-0000-0000-000000000001");
			helper.assertTrue(Cyclone.foe(target, attacker, target), "a tagged creature is still hit when it is the one struck");
			helper.succeed();
		});
	}
}
