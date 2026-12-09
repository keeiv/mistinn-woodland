package life.shizune.woodland.draw;

import java.util.List;
import life.shizune.woodland.guest.Story;
import life.shizune.woodland.home.HomeBlock;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.registry.WoodlandBlocks;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Valley;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** 畫架: touched, it lets one draw; with a drawn cloth in hand, that drawing is put up to copy or go on with. */
public final class EaselBlock extends HomeBlock {
	private static final double ARM = 7.0;

	public EaselBlock(final Properties properties) {
		super(properties, 12, 22);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (player instanceof ServerPlayer visitor) {
			Drawing held = visitor.getMainHandItem().get(Drawing.TYPE);
			Show.to(visitor, Show.EASEL, held == null ? "" : held.cells() + held.title(), List.of());
		}
		return InteractionResult.SUCCESS;
	}

	/** A drawing is finished: as many cloths are painted as were asked for and can be paid for. */
	public static void drawn(final ServerPlayer player, final String about, final int many) {
		int cells = Drawing.SIDE * Drawing.SIDE;
		if (about.length() < cells || about.length() > cells + Drawing.LONGEST || !Drawing.whole(about.substring(0, cells))
			|| player.level().getBlockStates(player.getBoundingBox().inflate(ARM)).noneMatch(s -> s.getBlock() instanceof EaselBlock)) {
			return;
		}
		int cloths = player.hasInfiniteMaterials() ? many : Math.min(many, player.getInventory().countItem(WoodlandItems.CLOTH));
		if (cloths == 0) {
			player.sendSystemMessage(Component.translatable("message.woodland.cloth"), true);
			return;
		}
		if (!player.hasInfiniteMaterials()) {
			player.getInventory().clearOrCountMatchingItems(s -> s.is(WoodlandItems.CLOTH), false, cloths, player.inventoryMenu.getCraftSlots());
		}
		ItemStack cloth = new ItemStack(WoodlandBlocks.DRAWN_CLOTH, cloths);
		cloth.set(Drawing.TYPE, new Drawing(about.substring(0, cells), StringUtil.filterText(about.substring(cells)).strip()));
		Story.give(player, cloth);
		Valley.change(player, l -> l.with("drawn", l.count("drawn") + cloths));
		player.level().playSound(null, player.blockPosition(), SoundEvents.BRUSH_GENERIC, SoundSource.PLAYERS, 0.7F, 1.0F);
	}
}
