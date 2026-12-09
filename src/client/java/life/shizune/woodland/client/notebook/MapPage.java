package life.shizune.woodland.client.notebook;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.guest.Caller;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Rounds;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.Blueprint;
import life.shizune.woodland.world.Hall;
import life.shizune.woodland.world.Isles;
import life.shizune.woodland.world.Places;
import life.shizune.woodland.world.ValleyShape;
import life.shizune.woodland.world.Zone;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * The valley drawn in ink: where it ends, what lies in it, where the fog still stands, and who is where at this hour.
 * The land is the same in every world, so the picture is made once from its shape and kept.
 */
final class MapPage extends Page {
	private static final Identifier LAND = Woodland.id("map/valley");
	/** Two pixels of the picture to one of the screen. */
	private static final int PIXELS = 2 * WIDE;
	private static final double BLOCKS = 216.0;
	private static final double WEST = 16.0 - BLOCKS / 2.0;
	private static final double NORTH = 1.0 - BLOCKS / 2.0;
	/** How far past the rim the hatched slopes are drawn. */
	private static final double SLOPES = 11.0;
	private static final int[] GROUND = {0xFFB9B97E, 0xFFADBB86, 0xFFC6C07A, 0xFF94A678, 0xFFCFB88C, 0xFFA3A878};

	private static boolean drawn;

	private static int land(final int px, final int py) {
		int x = Mth.floor(WEST + px * BLOCKS / PIXELS);
		int z = Mth.floor(NORTH + py * BLOCKS / PIXELS);
		double out = Zone.outside(x, z, Zone.values().length);
		if (out > 0.0) {
			// the rim is one firm line; outside it, strokes running away from the valley
			boolean stroke = (px + py) % 6 < 2 && out < SLOPES - 2.0 * ((px * 7 + py * 3) % 4);
			return out < 1.7 ? 0xFF5A3A26 : stroke ? 0xFF9C8360 : 0;
		}
		int ground = ValleyShape.ground(x, z);
		int water = ValleyShape.surface(x, z);
		if (water > ground) {
			boolean bank = ValleyShape.ground(x - 1, z) >= water || ValleyShape.ground(x, z - 1) >= water;
			return bank ? 0xFF4E7076 : 0xFF86A6A0;
		}
		int colour = GROUND[Zone.at(x, z).ordinal()];
		return ValleyShape.ground(x - 1, z - 1) > ground ? 0xFF000000 | (colour >> 1 & 0x7F7F7F) + (colour >> 2 & 0x3F3F3F) + (colour >> 3 & 0x1F1F1F) : colour;
	}

	private static void draw(final Minecraft mc) {
		NativeImage image = new NativeImage(PIXELS, PIXELS, true);
		for (int py = 0; py < PIXELS; py++) {
			for (int px = 0; px < PIXELS; px++) {
				image.setPixel(px, py, land(px, py));
			}
		}
		for (Map.Entry<BlockPos, BlockState> built : Blueprint.VALLEY.blocks().entrySet()) {
			BlockPos pos = built.getKey();
			int px = (int) ((pos.getX() - WEST) * PIXELS / BLOCKS);
			int py = (int) ((pos.getZ() - NORTH) * PIXELS / BLOCKS);
			int ink = ink(built.getValue(), pos.getY() - ValleyShape.ground(pos.getX(), pos.getZ()));
			if (ink != 0 && px >= 0 && py >= 0 && px < PIXELS && py < PIXELS) {
				image.setPixel(px, py, ink);
			}
		}
		mc.getTextureManager().register(LAND, new DynamicTexture(() -> "the valley's map", image));
		drawn = true;
	}

	/** What a built block looks like from above: a trodden way, a tree, a roof, or nothing worth ink. */
	private static int ink(final BlockState state, final int up) {
		if (state.is(Blocks.DIRT_PATH)) {
			return 0xFFE4D2A0;
		}
		if (state.is(Blocks.OAK_LEAVES) || state.is(Blocks.BIRCH_LEAVES)) {
			return 0xFF7E9462;
		}
		boolean roof = state.is(Blocks.SPRUCE_STAIRS) || state.is(Blocks.DARK_OAK_STAIRS) || state.is(Blocks.DARK_OAK_SLAB) || state.is(Blocks.DARK_OAK_PLANKS)
			|| state.is(Blocks.SPRUCE_SLAB) || state.is(Blocks.WOOL.brown()) || state.is(Blocks.WOOL.white());
		return roof && up > 3 ? 0xFF8A4A2C : 0;
	}

	private static int mapX(final double x) {
		return (int) ((x - WEST) * WIDE / BLOCKS);
	}

	private static int mapZ(final double z) {
		return (int) ((z - NORTH) * WIDE / BLOCKS);
	}

	@Override
	void draw(final GuiGraphicsExtractor g, final int x, final int y, final int mouseX, final int mouseY) {
		Minecraft mc = Minecraft.getInstance();
		if (!drawn) {
			draw(mc);
		}
		Ledger valley = Valley.of(mc.level);
		int parts = Valley.parts(valley);
		int top = y + 16;
		g.blit(RenderPipelines.GUI_TEXTURED, LAND, x, top, 0.0F, 0.0F, WIDE, WIDE, PIXELS, PIXELS, PIXELS, PIXELS);
		for (int i = parts; i < Zone.values().length; i++) {
			veil(g, x, top, Zone.values()[i], parts);
		}
		double bx = WEST + (mouseX - x) * BLOCKS / WIDE;
		double bz = NORTH + (mouseY - top) * BLOCKS / WIDE;
		Zone over = Zone.outside(bx, bz, parts) < 0.0 ? Zone.at(bx, bz) : null;
		heading(g, Component.translatable(over == null ? "screen.woodland.map.title" : "place.woodland." + over.getSerializedName()), x, y);
		List<GuestKind> near = valley.has(Valley.RUNG) ? people(g, x, top, valley, mouseX, mouseY) : List.of();
		if (Hall.stage(valley) > 0) {
			int px = x + mapX(Hall.INSIDE.getX() - 2);
			int py = top + mapZ(Hall.INSIDE.getZ() - 3);
			g.fill(px - 5, py - 5, px + 5, py + 5, 0xFF8A4A2C);
			g.fill(px - 2, py - 2, px + 2, py + 2, 0xFFF0E0B8);
		}
		if (Caller.here(valley) != null) {
			int px = x + mapX(Places.FIRE.getX() + 8);
			int py = top + mapZ(Places.FIRE.getZ());
			g.fill(px - 2, py - 2, px + 2, py + 2, INK);
			g.fill(px - 1, py - 1, px + 1, py + 1, 0xFF8FC7D8);
		}
		for (Caller caller : Caller.values()) {
			if (caller.settled(valley)) {
				BlockPos at = caller.place(Almanac.hour(mc.level));
				int px = x + mapX(at.getX());
				int py = top + mapZ(at.getZ());
				g.fill(px - 2, py - 2, px + 2, py + 2, INK);
				g.fill(px - 1, py - 1, px + 1, py + 1, 0xFF8FC7D8);
			}
		}
		traveller(g, mc, x, top);
		list(g, x + RIGHT, y, valley, parts, over, near);
	}

	/** The fog that still lies over a part of the valley. */
	private static void veil(final GuiGraphicsExtractor g, final int x, final int top, final Zone zone, final int parts) {
		for (int dx = -zone.radius; dx <= zone.radius; dx += 13) {
			for (int dz = -zone.radius; dz <= zone.radius; dz += 11) {
				double bx = zone.x + dx + dz % 7;
				double bz = zone.z + dz;
				if (zone.outside(bx, bz) < 2.0 && Zone.outside(bx, bz, parts) > 4.0) {
					g.blit(RenderPipelines.GUI_TEXTURED, tex("veil"), x + mapX(bx) - 12, top + mapZ(bz) - 8, 0.0F, 0.0F, 24, 16, 48, 32, 48, 32, 0xD0FFFFFF);
				}
			}
		}
	}

	/** Dots for everybody who lives here; returns those under the pointer. */
	private static List<GuestKind> people(final GuiGraphicsExtractor g, final int x, final int top, final Ledger valley, final int mouseX, final int mouseY) {
		List<GuestKind> near = new ArrayList<>();
		for (GuestKind kind : GuestKind.values()) {
			if (kind.here(valley)) {
				BlockPos at = Rounds.target(kind, Minecraft.getInstance().level);
				int px = x + mapX(at.getX());
				int py = top + mapZ(at.getZ());
				g.fill(px - 2, py - 2, px + 2, py + 2, INK);
				g.fill(px - 1, py - 1, px + 1, py + 1, 0xFFF2C46C);
				if (Math.abs(mouseX - px) < 4 && Math.abs(mouseY - py) < 4) {
					near.add(kind);
				}
			}
		}
		return near;
	}

	/** Whoever holds the book, as an arrow pointing where they look. */
	private static void traveller(final GuiGraphicsExtractor g, final Minecraft mc, final int x, final int top) {
		if (Isles.here(mc.level)) {
			return;
		}
		g.pose().pushMatrix();
		g.pose().translate(x + Math.clamp(mapX(mc.player.getX()), 0, WIDE - 1), top + Math.clamp(mapZ(mc.player.getZ()), 0, WIDE - 1));
		g.pose().rotate((mc.player.getYRot() + 180.0F) * Mth.DEG_TO_RAD);
		for (int i = 0; i < 6; i++) {
			g.fill(-i / 2 - 1, i - 4, i / 2 + 1, i - 3, 0xFFB03020);
		}
		g.pose().popMatrix();
	}

	/** Every part of the valley, and who is there now. */
	private static void list(final GuiGraphicsExtractor g, final int x, final int y, final Ledger valley, final int parts, final @Nullable Zone over, final List<GuestKind> near) {
		int row = heading(g, Component.translatable("screen.woodland.map.who"), x, y) + 1;
		for (Zone zone : Zone.values()) {
			boolean open = zone.ordinal() < parts;
			g.text(font(), open ? Component.translatable("place.woodland." + zone.getSerializedName()) : Component.literal("……"), x, row,
				!open ? FAINT : zone == over ? RUST : INK, false);
			row += 10;
			int column = x + 6;
			for (GuestKind kind : GuestKind.values()) {
				BlockPos at = Rounds.target(kind, Minecraft.getInstance().level);
				if (valley.has(Valley.RUNG) && kind.here(valley) && Zone.at(at.getX(), at.getZ()) == zone) {
					Component name = Component.translatable("guest.woodland." + kind.id());
					if (column > x + 6 && column + font().width(name) > x + WIDE) {
						column = x + 6;
						row += 10;
					}
					g.text(font(), name, column, row, near.contains(kind) ? RUST : SOFT, false);
					column += font().width(name) + 7;
				}
			}
			for (Caller kind : Caller.values()) {
				BlockPos at = kind.place(Almanac.hour(Minecraft.getInstance().level));
				if (kind.settled(valley) && Zone.at(at.getX(), at.getZ()) == zone) {
					Component name = Component.translatable("guest.woodland." + kind.id());
					if (column > x + 6 && column + font().width(name) > x + WIDE) {
						column = x + 6;
						row += 10;
					}
					g.text(font(), name, column, row, SOFT, false);
					column += font().width(name) + 7;
				}
			}
			Caller caller = Caller.here(valley);
			if (zone == Zone.CLEARING && caller != null) {
				row += column > x + 6 ? 10 : 0;
				g.text(font(), Component.translatable("screen.woodland.map.caller", Component.translatable("guest.woodland." + caller.id())), x + 6, row, SOFT, false);
				column = x + 7;
			}
			row += column > x + 6 ? 14 : 4;
		}
	}
}
