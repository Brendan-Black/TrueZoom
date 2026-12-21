package black.truezoom;

import black.graft.ContentName;
import black.graft.Mod;
import black.graft.Registered;
import black.graft.Setup;
import black.graft.VanillaTab;
import black.graft.event.ServerStopping;
import black.graft.event.ServerTick;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

/**
 * True Zoom on both sides: a block, a snack and a sword, which a server needs to know about too. The zoom itself is client-only,
 * in {@link black.truezoom.client.TrueZoomClient}.
 */
public final class TrueZoom implements Mod {
	@Override
	public void initialize(Setup setup) {
		Registered<Block> block = setup.block(new ContentName("zoom_block"), properties -> new Block(properties
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BANJO)
			.sound(SoundType.ANVIL)
			.strength(1f)));
		Registered<BlockItem> blockItem = setup.blockItem(block);

		Registered<Item> snack = setup.item(new ContentName("zoom_food"), properties -> new Item(properties
			.food(new FoodProperties.Builder().alwaysEdible().nutrition(1).saturationModifier(2f).build())));

		// As fast as the original: 1.9 swings a second (vanilla swords make 1.6).
		Registered<Item> thunderfury = setup.item(new ContentName("thunderfury"), properties -> new Thunderfury(properties
			.sword(ToolMaterial.NETHERITE, 3f, -2.1f)
			.rarity(Rarity.EPIC)
			.fireResistant()));

		setup.addToTab(VanillaTab.BUILDING_BLOCKS, blockItem);
		setup.addToTab(VanillaTab.FOOD_AND_DRINKS, snack);
		setup.addToTab(VanillaTab.COMBAT, thunderfury);
		setup.events().listen(ServerTick.class, Guard.<ServerTick>listener("server tick", _ -> Cyclone.tickAll()));
		setup.events().listen(ServerStopping.class, Guard.<ServerStopping>listener("server stopping", _ -> Cyclone.clear()));

		TrueZoomTests.declare(setup, block, blockItem, snack, thunderfury);
	}
}
