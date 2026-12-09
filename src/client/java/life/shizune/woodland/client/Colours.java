package life.shizune.woodland.client;

import java.util.List;
import life.shizune.woodland.time.Season;
import life.shizune.woodland.time.Turning;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** What the seasons do to grass and leaves. In autumn every tree has a colour of its own. */
public final class Colours {
	private static final int[] GRASS = {0xB4D36E, 0x6DB653, 0xD0AA52, 0xB9C2B4};
	private static final float[] GRASS_BY = {0.5F, 0.5F, 0.6F, 0.6F};
	private static final int[] LEAVES = {0xACD566, 0x58A84A, 0xDD8A3A, 0x8E9B86};
	private static final float[] LEAVES_BY = {0.5F, 0.45F, 0.6F, 0.5F};
	/** From still green to red, for the trees in autumn. */
	private static final int[] AUTUMN = {0xC2C653, 0xFFD64E, 0xFFBE40, 0xFF9A3C, 0xF2703C, 0xD9543F};
	/** How wide a patch of one colour is, about a crown. */
	private static final double CROWN = 7.0;
	private static final int PINE = 0xFF619961;
	private static final int BIRCH = 0xFF80A755;
	/** A cherry crown through the year; in autumn it turns like any other. */
	private static final int[] CHERRY = {0xFFFFBED7, 0xFF93C566, 0xFFFFA84C, 0xFFD3C6C0};

	private Colours() {
	}

	static void init() {
		BlockColorRegistry.register(List.of(leaves(0xFF48B518, true, 1.0F)), Blocks.OAK_LEAVES, Blocks.DARK_OAK_LEAVES);
		BlockColorRegistry.register(List.of(leaves(BIRCH, false, 0.9F)), Blocks.BIRCH_LEAVES);
		BlockColorRegistry.register(List.of(new BlockTintSource() {
			@Override
			public int color(final BlockState state) {
				return CHERRY[0];
			}

			@Override
			public int colorInWorld(final BlockState state, final BlockAndTintGetter level, final BlockPos pos) {
				return cherry(pos);
			}
		}), Blocks.CHERRY_LEAVES);
		BlockColorRegistry.register(List.of(leaves(PINE, false, 0.0F)), Blocks.SPRUCE_LEAVES);
	}

	public static int grass(final int colour, final double x, final double z) {
		Season season = Turning.now();
		if (season == null) {
			return colour;
		}
		float by = GRASS_BY[season.ordinal()];
		if (season == Season.AUTUMN) {
			by += 0.18F * (float) Math.sin(x * 0.21 + Math.sin(z * 0.13) * 2.0);
		}
		return ARGB.linearLerp(by, colour, 0xFF000000 | GRASS[season.ordinal()]);
	}

	public static int leaves(final int colour) {
		Season season = Turning.now();
		return season == null ? colour : ARGB.linearLerp(LEAVES_BY[season.ordinal()], colour, 0xFF000000 | LEAVES[season.ordinal()]);
	}

	/** The colour a crown standing here has in autumn. */
	public static int autumn(final BlockPos pos) {
		double x = pos.getX() / CROWN;
		double z = pos.getZ() / CROWN;
		int left = Mth.floor(x);
		int back = Mth.floor(z);
		float across = Mth.smoothstep((float) (x - left));
		float along = Mth.smoothstep((float) (z - back));
		float at = Mth.lerp(along, Mth.lerp(across, dice(left, back), dice(left + 1, back)), Mth.lerp(across, dice(left, back + 1), dice(left + 1, back + 1)));
		float place = Mth.clamp((at - 0.5F) * 1.5F + 0.5F, 0.0F, 0.999F) * (AUTUMN.length - 1);
		int first = (int) place;
		return ARGB.linearLerp(place - first, 0xFF000000 | AUTUMN[first], 0xFF000000 | AUTUMN[first + 1]);
	}

	/** The colour a cherry standing here has now. */
	public static int cherry(final BlockPos pos) {
		Season season = Turning.now();
		int colour = CHERRY[season == null ? 0 : season.ordinal()];
		return season == Season.AUTUMN ? ARGB.linearLerp(0.6F, colour, autumn(pos)) : colour;
	}

	private static float dice(final int x, final int z) {
		return (Mth.getSeed(x, 5, z) >> 16 & 1023L) / 1023.0F;
	}

	/** A tree's leaves: as the game has them, and in autumn, as far as the tree turns at all, in the crown's own colour. */
	private static BlockTintSource leaves(final int plain, final boolean land, final float turns) {
		return new BlockTintSource() {
			@Override
			public int color(final BlockState state) {
				return plain;
			}

			@Override
			public int colorInWorld(final BlockState state, final BlockAndTintGetter level, final BlockPos pos) {
				Season season = Turning.now();
				int colour = land ? BiomeColors.getAverageFoliageColor(level, pos) : plain;
				if (season == Season.AUTUMN && turns > 0.0F) {
					return ARGB.linearLerp(turns, colour, autumn(pos));
				}
				if (!land && turns > 0.0F && season != null && season != Season.WINTER) {
					return leaves(colour);
				}
				// the pines stay what they are, only a little greyer under snow
				return land || season == null ? colour : season == Season.WINTER ? ARGB.linearLerp(0.35F, colour, 0xFF8E9B86) : colour;
			}
		};
	}
}
