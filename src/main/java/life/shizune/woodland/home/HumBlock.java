package life.shizune.woodland.home;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 哼哼石. A small stone with a tune in it. All that are awake keep the same time, so any number of them set down together
 * hum one piece of music, each its own part.
 */
public final class HumBlock extends HomeBlock {
	public static final BooleanProperty AWAKE = BlockStateProperties.LIT;
	/** Ticks to a step; thirty-two steps and the piece begins again, four times with small differences. */
	private static final int STEP = 5;
	private static final int STEPS = 32;
	private static final double EARSHOT = 24.0;

	/** Who they are: what they sound like and what they hum. A letter is a note, a dot is a breath. */
	public enum Part {
		/** Under everything. */
		LOW(SoundEvents.NOTE_BLOCK_DIDGERIDOO, 0.5F, "h.....h.m.....m.j.....j.h...o.m.", "h.....h.m.....m.j...l...m......."),
		/** Keeps the beat like drops into a barrel. */
		ROUND(SoundEvents.NOTE_BLOCK_BASEDRUM, 0.35F, "h...o...h.h.o...h...o...h..ho...", "h...o...h.h.o...h...o...hh..o.o."),
		/** Has the tune. */
		TALL(SoundEvents.NOTE_BLOCK_FLUTE, 0.4F, "h...l.o...m.l...j...m.l.h.......", "o...t.q...o.m...l...j.l.h......."),
		/** Goes along under the tune. */
		SOFT(SoundEvents.NOTE_BLOCK_HARP, 0.4F, "h.l.o.l.m.q.t.q.j.m.q.m.h.l.o.l.", "h.l.o.t.m.q.t.q.j.m.q.v.o.l.h..."),
		/** Says the first word of every line. */
		CLEAR(SoundEvents.NOTE_BLOCK_BELL, 0.25F, "t.......v.......v...q...t.......", "t...o...v...q...v.....x.t......."),
		/** Comes in when nobody expects it. */
		SMALL(SoundEvents.NOTE_BLOCK_XYLOPHONE, 0.25F, "......t...o.......t.q.......o.t.", "..o.......t.q.o.......q...t.t.t.");

		private final Holder<SoundEvent> sound;
		private final float volume;
		private final String first;
		private final String second;

		Part(final Holder<SoundEvent> sound, final float volume, final String first, final String second) {
			this.sound = sound;
			this.volume = volume;
			this.first = first;
			this.second = second;
		}

		public String id() {
			return "hum_" + this.name().toLowerCase(Locale.ROOT);
		}

		/** How high it hums at a step of the piece, as a pitch; zero for a breath. */
		private float at(final long step) {
			String line = step / STEPS % 4 == 3 ? this.second : this.first;
			char note = line.charAt((int) (step % STEPS));
			// h is the home note, an octave over it is t
			return note == '.' ? 0.0F : (float) Math.pow(2.0, (note - 'h' - 5) / 12.0);
		}
	}

	private final Part part;

	public HumBlock(final Properties properties, final Part part) {
		super(properties, 10, 14);
		this.part = part;
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(AWAKE, true));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(AWAKE);
	}

	@Override
	protected void onPlace(final BlockState state, final Level level, final BlockPos pos, final BlockState before, final boolean moved) {
		if (state.getValue(AWAKE)) {
			level.scheduleTick(pos, this, 1);
		}
	}

	@Override
	protected void tick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (!state.getValue(AWAKE)) {
			return;
		}
		long now = level.getGameTime();
		int late = (int) (now % STEP);
		boolean heard = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, EARSHOT, false) != null;
		float pitch = late == 0 && heard ? this.part.at(now / STEP) : 0.0F;
		if (pitch > 0.0F) {
			level.playSound(null, pos, this.part.sound.value(), SoundSource.RECORDS, this.part.volume, pitch);
			level.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 0, pitch / 2.0, 0.0, 0.0, 1.0);
		}
		level.scheduleTick(pos, this, (heard ? STEP : STEP * 8) - late);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide()) {
			level.setBlockAndUpdate(pos, state.cycle(AWAKE));
			level.playSound(null, pos, SoundEvents.STONE_HIT, SoundSource.BLOCKS, 0.6F, state.getValue(AWAKE) ? 0.7F : 1.3F);
		}
		return InteractionResult.SUCCESS;
	}
}
