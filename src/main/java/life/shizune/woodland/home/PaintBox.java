package life.shizune.woodland.home;

import life.shizune.woodland.Woodland;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.Keepsafe;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The paint box: held to a flower it takes up the colour and leaves the flower be, and held to furniture it gives it back. */
public final class PaintBox {
	/** The furniture that has something on it to paint. */
	private static final TagKey<Block> PAINTABLE = TagKey.create(Registries.BLOCK, Woodland.id("paintable"));

	private PaintBox() {
	}

	public static void init() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (!player.getItemInHand(hand).is(WoodlandItems.PAINT_BOX) || player.isSpectator()) {
				return InteractionResult.PASS;
			}
			BlockState state = level.getBlockState(hit.getBlockPos());
			Paint colour = Paint.of(state);
			boolean wild = colour == null && state.is(BlockTags.FLOWERS);
			if (colour == null && !wild && !state.is(PAINTABLE)) {
				return InteractionResult.PASS;
			}
			if (player instanceof ServerPlayer painter) {
				if (colour != null) {
					dip(painter, colour);
				} else if (wild) {
					say(painter, "wild");
				} else {
					paint(painter, hit.getBlockPos(), state);
				}
			}
			return InteractionResult.SUCCESS;
		});
	}

	private static void say(final ServerPlayer player, final String line, final Object... with) {
		player.sendSystemMessage(Component.translatable("message.woodland.paint." + line, with), true);
	}

	private static Component name(final Paint colour) {
		return Component.translatable("paint.woodland." + colour.id());
	}

	private static void dip(final ServerPlayer player, final Paint colour) {
		if (Valley.of(player).has(Paint.KNOWN + colour.id())) {
			say(player, "known", name(colour));
			return;
		}
		Valley.change(player, l -> l.with(Paint.KNOWN + colour.id()));
		player.level().playSound(null, player.blockPosition(), SoundEvents.BRUSH_GENERIC, SoundSource.PLAYERS, 0.7F, 1.3F);
		say(player, "dipped", name(colour));
	}

	private static void paint(final ServerPlayer player, final BlockPos pos, final BlockState state) {
		ServerLevel level = player.level();
		Ledger person = Valley.of(player);
		if (!Keepsafe.mayTake(level, pos, player)) {
			say(player, "others");
			return;
		}
		if (person.many(Paint.KNOWN) == 0) {
			say(player, "empty");
			return;
		}
		Paint next = state.getValue(HomeBlock.PAINT).next(person, player.isSecondaryUseActive());
		level.setBlockAndUpdate(pos, state.setValue(HomeBlock.PAINT, next));
		level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 0.6F, 0.9F + level.getRandom().nextFloat() * 0.3F);
		Valley.change(player, l -> l.with("painted", 1));
		say(player, next == Paint.PLAIN ? "plain" : "painted", name(next));
	}
}
