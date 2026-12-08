package life.shizune.woodland.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import life.shizune.woodland.guest.Brewing;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.registry.WoodlandItems;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;

/** Making tea: choose a leaf, hold to pour, and lift the leaves out when it looks right. */
public final class BrewScreen extends Screen {
	private static final int W = 250;
	private static final int H = 124;
	/** The side of one drawn dot. */
	private static final int DOT = 4;
	private static final float POUR = 0.022F;
	private static final int LONG = 140;
	private static final int[] TEAS = {0xFF7F9A48, 0xFFC9657A, 0xFFC99A4A, 0xFF8FB9C4};
	private static final int WATER = 0xFFBFD9D2;

	private int leaf = -1;
	private float water;
	private boolean pouring;
	private boolean poured;
	private int steeping;

	public BrewScreen() {
		super(Component.translatable("screen.woodland.brew"));
	}

	private int left() {
		return (this.width - W) / 2;
	}

	private int top() {
		return this.height - H - 30;
	}

	@Override
	protected void init() {
		if (this.leaf >= 0) {
			return;
		}
		for (int i = 0; i < Brewing.LEAVES; i++) {
			int which = i;
			this.addRenderableWidget(new Panel.Row(this.left() + 12, this.top() + 40 + i * 20, W - 24, new ItemStack(WoodlandItems.TEAS.get(i)),
				Component.translatable("brew.woodland.leaf." + i), Component.empty(), () -> this.choose(which)));
		}
	}

	/** A leaf goes into the pot. */
	public void choose(final int which) {
		this.leaf = which;
		this.rebuildWidgets();
	}

	/** The kettle is tipped, or set upright again. */
	public void pour(final boolean on) {
		if (this.leaf < 0) {
			return;
		}
		if (this.poured) {
			if (on) {
				this.lift();
			}
			return;
		}
		if (this.pouring && !on) {
			this.poured = true;
		}
		this.pouring = on;
	}

	private void lift() {
		int patience = this.steeping < LONG / 3 ? 0 : this.steeping < LONG * 2 / 3 ? 1 : 2;
		int full = this.water < 0.4F ? 0 : this.water < 0.8F ? 1 : 2;
		ClientPlayNetworking.send(new Ask("brewed", "kettle", 1 + this.leaf * 9 + full * 3 + patience));
		this.onClose();
	}

	@Override
	public void tick() {
		if (this.pouring) {
			this.water = Math.min(1.0F, this.water + POUR);
			if (this.minecraft.level.getGameTime() % 5 == 0) {
				this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.POINTED_DRIPSTONE_DRIP_WATER_INTO_CAULDRON, 0.8F + this.water * 0.7F, 0.8F));
			}
			if (this.water >= 1.0F) {
				this.pouring = false;
				this.poured = true;
			}
		} else if (this.poured && ++this.steeping >= LONG) {
			this.lift();
		}
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		this.pour(true);
		return true;
	}

	@Override
	public boolean mouseReleased(final MouseButtonEvent event) {
		this.pour(false);
		return super.mouseReleased(event);
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (this.leaf >= 0 && event.key() == InputConstants.KEY_SPACE) {
			if (!this.pouring) {
				this.pour(true);
			}
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean keyReleased(final KeyEvent event) {
		if (event.key() == InputConstants.KEY_SPACE) {
			this.pour(false);
		}
		return super.keyReleased(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		int x = this.left();
		int y = this.top();
		Panel.draw(g, x, y, W, H);
		g.text(this.font, this.title, x + 14, y + 9, Panel.AMBER, false);
		g.text(this.font, Component.translatable("screen.woodland.brew." + (this.leaf < 0 ? "leaf" : this.poured ? "wait" : "pour")), x + 14, y + 23, Panel.SOFT, false);
		if (this.leaf >= 0) {
			this.cup(g, x + W / 2 - 13 * DOT, y + 58);
		}
	}

	/** A wide cup with a handle, what is in it, and the steam over it. */
	private void cup(final GuiGraphicsExtractor g, final int x, final int y) {
		int clay = 0xFF9A6A4A;
		int rim = 0xFFD9B48A;
		int tall = 13;
		int tea = ARGB.srgbLerp(0.15F + 0.85F * this.steeping / LONG, WATER, TEAS[this.leaf]);
		int full = Math.round(this.water * (tall - 2));
		for (int row = 0; row < tall; row++) {
			int in = row < tall - 4 ? 0 : row - (tall - 5);
			dots(g, x, y, in, row, 20 - in, row + 1, row < 1 ? rim : clay);
			if (row < tall - 2 && row > 0) {
				dots(g, x, y, in + 1, row, 19 - in, row + 1, tall - 2 - row <= full ? row == tall - 2 - full ? ARGB.srgbLerp(0.3F, tea, 0xFFFFFFFF) : tea : 0xFF3A2A24);
			}
		}
		dots(g, x, y, 20, 2, 24, 3, clay);
		dots(g, x, y, 23, 3, 24, 7, clay);
		dots(g, x, y, 20, 7, 24, 8, clay);
		long time = System.currentTimeMillis() / 220;
		if (this.poured) {
			for (int i = 0; i < 3; i++) {
				for (int up = 0; up < 3; up++) {
					int sway = (int) (time + up + i * 2) % 4 < 2 ? 0 : 1;
					dots(g, x, y, 5 + i * 5 + sway, -2 - up, 6 + i * 5 + sway, -1 - up, ARGB.color(150 - up * 34, 0xEDE6D0));
				}
			}
		}
		if (this.pouring) {
			dots(g, x, y, 9, -4, 10, tall - 2 - full, WATER);
		}
	}

	private static void dots(final GuiGraphicsExtractor g, final int x, final int y, final int left, final int top, final int right, final int bottom, final int ink) {
		g.fill(x + left * DOT, y + top * DOT, x + right * DOT, y + bottom * DOT, ink);
	}
}
