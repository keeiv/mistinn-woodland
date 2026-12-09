package life.shizune.woodland.registry;

import java.util.function.Function;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.block.BoundaryBlock;
import life.shizune.woodland.block.DeskBlock;
import life.shizune.woodland.block.LandingBlock;
import life.shizune.woodland.block.MailboxBlock;
import life.shizune.woodland.block.VerdigrisBellBlock;
import life.shizune.woodland.block.WorkbenchBlock;
import life.shizune.woodland.draw.ClothBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** The mod's blocks: the bell, the desk, the workbench and so on, which belong to the valley. What people keep at home is {@link Furniture}. */
public final class WoodlandBlocks {
	/** 銅綠鐘: the bell under the bent tree. */
	public static final Block VERDIGRIS_BELL = register("verdigris_bell", VerdigrisBellBlock::new, fixed(SoundType.COPPER));
	/** 記名桌: the desk in the House of Names, where a word is written down and comes back. */
	public static final Block NAME_DESK = register("name_desk", DeskBlock::new, fixed(SoundType.WOOD));
	/** 年輪的工作檯: where things are made, out of the pouch, as many at a time as there is wood for. */
	public static final Block WORKBENCH = register("workbench", WorkbenchBlock::new, fixed(SoundType.WOOD));
	/** 界石: the stones along the valley's rim. */
	public static final Block BOUNDARY_STONE = register("boundary_stone", BoundaryBlock::new, fixed(SoundType.STONE));
	/** 信箱: before the cottage. */
	public static final Block MAILBOX = register("mailbox", MailboxBlock::new, fixed(SoundType.WOOD));

	/** 筏鈴: on every raft. */
	public static final Block LANDING_BELL = register("landing_bell", LandingBlock::new, fixed(SoundType.COPPER));

	/** 繪布. */
	public static final Block DRAWN_CLOTH = register("drawn_cloth", ClothBlock::new, BlockBehaviour.Properties.of().strength(0.2F).sound(SoundType.WOOL).noOcclusion());

	private WoodlandBlocks() {
	}

	public static void init() {
		Furniture.init();
		Plants.init();
		Wallpapers.init();
	}

	private static BlockBehaviour.Properties fixed(final SoundType sound) {
		return BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F).sound(sound).noOcclusion();
	}

	static Block register(final String name, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Woodland.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}
}
