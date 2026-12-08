package life.shizune.woodland.garden;

import life.shizune.woodland.registry.WoodlandSounds;
import life.shizune.woodland.state.Valley;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** The leaves of a chestnut tree somebody planted. The first crop is a good one; later ones are small and take their time. */
public final class BurrLeavesBlock extends Block {
	/** Nothing, a later crop, or the first one. */
	public static final IntegerProperty NUTS = IntegerProperty.create("nuts", 0, 2);
	private static final int[] CHESTNUTS = {0, 3, 10};
	private static final int SLOW = 40;

	public BurrLeavesBlock(final Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(NUTS, 0));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(NUTS);
	}

	@Override
	protected boolean isRandomlyTicking(final BlockState state) {
		return state.getValue(NUTS) == 0;
	}

	@Override
	protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (random.nextInt(SLOW) == 0) {
			level.setBlockAndUpdate(pos, state.setValue(NUTS, 1));
		}
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		int nuts = CHESTNUTS[state.getValue(NUTS)];
		if (nuts == 0) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer picker) {
			level.setBlockAndUpdate(pos, state.setValue(NUTS, 0));
			Valley.pay(picker, nuts);
			level.playSound(null, pos, WoodlandSounds.CHESTNUT, SoundSource.PLAYERS, 0.7F, 1.1F);
			picker.sendOverlayMessage(Component.translatable("message.woodland.burr.picked", nuts));
		}
		return InteractionResult.SUCCESS;
	}
}
