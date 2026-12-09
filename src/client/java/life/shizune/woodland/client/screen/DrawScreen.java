package life.shizune.woodland.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import life.shizune.woodland.client.render.Drawings;
import life.shizune.woodland.draw.Drawing;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.registry.WoodlandItems;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * The easel. Left draws, right fills, the middle button takes up a colour; a mirror draws the other side along. The
 * three by three beside it shows how cloths will meet. What is on the easel stays there until the game is closed.
 */
public final class DrawScreen extends Screen {
	private static final int S = Drawing.SIDE;
	private static final int CELL = 10;
	private static final int BOARD = S * CELL;
	private static final int W = BOARD + 148;
	private static final int H = BOARD + 46;
	private static final int UNDOS = 60;
	private static final String PAINTS = "0123456789abcdef";

	private static char[] board = Drawing.BLANK.cells().toCharArray();
	private static String called = "";

	private final Deque<char[]> before = new ArrayDeque<>();
	private EditBox name;
	private char paint = '4';
	private int mirror;
	private boolean drawing;
	private int lastX = -1;
	private int lastY = -1;

	public DrawScreen(final String about) {
		super(Component.translatable("screen.woodland.draw"));
		if (about.length() >= S * S) {
			board = about.substring(0, S * S).toCharArray();
			called = about.substring(S * S);
		}
	}

	private int left() {
		return (this.width - W) / 2;
	}

	private int top() {
		return (this.height - H) / 2;
	}

	@Override
	protected void init() {
		int x = this.left() + BOARD + 24;
		int y = this.top() + 28;
		this.name = new EditBox(this.font, this.left() + 12, this.top() + BOARD + 24, BOARD, 16, Component.translatable("screen.woodland.draw.name"));
		this.name.setMaxLength(Drawing.LONGEST);
		this.name.setHint(Component.translatable("screen.woodland.draw.name"));
		this.name.setValue(called);
		this.name.setResponder(words -> called = words);
		this.addRenderableWidget(this.name);
		this.addRenderableWidget(new Panel.Row(x + 50, y + 42, 62, ItemStack.EMPTY, Component.translatable("screen.woodland.draw.undo"), Component.empty(), this::undo));
		this.addRenderableWidget(new Panel.Row(x + 50, y + 62, 62, ItemStack.EMPTY, Component.translatable("screen.woodland.draw.clear"), Component.empty(), () -> {
			this.keep();
			Arrays.fill(board, this.paint);
		}));
		this.addRenderableWidget(new Panel.Row(x, y + 96, 112, ItemStack.EMPTY, Component.translatable("screen.woodland.draw.mirror"),
			Component.translatable("screen.woodland.draw.mirror." + this.mirror), () -> {
			this.mirror = (this.mirror + 1) % 4;
			this.rebuildWidgets();
		}));
		int cloths = this.minecraft.player.getInventory().countItem(WoodlandItems.CLOTH);
		ItemStack cloth = new ItemStack(WoodlandItems.CLOTH);
		this.addRenderableWidget(new Panel.Row(x, y + 118, 112, cloth, Component.translatable("screen.woodland.draw.one"), Component.literal("1/" + cloths), () -> this.done(1)));
		this.addRenderableWidget(new Panel.Row(x, y + 137, 112, cloth, Component.translatable("screen.woodland.draw.many"), Component.literal("9/" + cloths), () -> this.done(9)));
	}

	private void done(final int many) {
		ClientPlayNetworking.send(new Ask("draw", new String(board) + called, many));
		this.onClose();
	}

	private void keep() {
		this.before.push(board.clone());
		if (this.before.size() > UNDOS) {
			this.before.removeLast();
		}
	}

	private void undo() {
		if (!this.before.isEmpty()) {
			board = this.before.pop();
		}
	}

	private int cellX(final double x) {
		return Mth.floor((x - this.left() - 12) / CELL);
	}

	private int cellY(final double y) {
		return Mth.floor((y - this.top() - 20) / CELL);
	}

	private static boolean on(final int x, final int y) {
		return x >= 0 && y >= 0 && x < S && y < S;
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		int x = this.cellX(event.x());
		int y = this.cellY(event.y());
		if (on(x, y)) {
			this.setFocused(null);
			if (event.button() == InputConstants.MOUSE_BUTTON_MIDDLE) {
				this.paint = board[y * S + x];
			} else if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
				this.keep();
				this.fill(x, y);
			} else {
				this.keep();
				this.drawing = true;
				this.lastX = x;
				this.lastY = y;
				this.dab(x, y);
			}
			return true;
		}
		int px = Mth.floor((event.x() - this.left() - BOARD - 24) / 14);
		int py = Mth.floor((event.y() - this.top() - 20) / 14);
		if (px >= 0 && px < 8 && py >= 0 && py < 2) {
			this.paint = PAINTS.charAt(py * 8 + px);
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(final MouseButtonEvent event, final double dx, final double dy) {
		if (!this.drawing) {
			return super.mouseDragged(event, dx, dy);
		}
		int x = this.cellX(event.x());
		int y = this.cellY(event.y());
		// a quick hand leaves no gaps
		int steps = Math.max(1, Math.max(Math.abs(x - this.lastX), Math.abs(y - this.lastY)));
		for (int i = 1; i <= steps; i++) {
			this.dab(Math.round(Mth.lerp((float) i / steps, this.lastX, x)), Math.round(Mth.lerp((float) i / steps, this.lastY, y)));
		}
		this.lastX = x;
		this.lastY = y;
		return true;
	}

	@Override
	public boolean mouseReleased(final MouseButtonEvent event) {
		this.drawing = false;
		return super.mouseReleased(event);
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (event.key() == InputConstants.KEY_Z && event.hasControlDown() && this.getFocused() != this.name) {
			this.undo();
			return true;
		}
		return super.keyPressed(event);
	}

	private void dab(final int x, final int y) {
		if (on(x, y)) {
			for (int i = 0; i < 4; i++) {
				if ((i & ~this.mirror) == 0) {
					board[((i & 2) == 0 ? y : S - 1 - y) * S + ((i & 1) == 0 ? x : S - 1 - x)] = this.paint;
				}
			}
		}
	}

	private void fill(final int x, final int y) {
		char from = board[y * S + x];
		Deque<int[]> next = new ArrayDeque<>(List.of(new int[] {x, y}));
		while (from != this.paint && !next.isEmpty()) {
			int[] at = next.pop();
			if (on(at[0], at[1]) && board[at[1] * S + at[0]] == from) {
				board[at[1] * S + at[0]] = this.paint;
				for (Direction side : Direction.Plane.HORIZONTAL) {
					next.push(new int[] {at[0] + side.getStepX(), at[1] + side.getStepZ()});
				}
			}
		}
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		int x = this.left();
		int y = this.top();
		Panel.draw(g, x, y, W, H);
		g.text(this.font, this.title, x + 12, y + 8, Panel.AMBER, false);
		Drawing now = new Drawing(new String(board), "");
		Identifier picture = Drawings.picture(now);
		g.blit(RenderPipelines.GUI_TEXTURED, picture, x + 12, y + 20, 0.0F, 0.0F, BOARD, BOARD, BOARD, BOARD);
		for (int i = 4; i < S; i += 4) {
			g.fill(x + 12 + i * CELL, y + 20, x + 13 + i * CELL, y + 20 + BOARD, 0x30203830);
			g.fill(x + 12, y + 20 + i * CELL, x + 12 + BOARD, y + 21 + i * CELL, 0x30203830);
		}
		int cx = this.cellX(mouseX);
		int cy = this.cellY(mouseY);
		if (on(cx, cy)) {
			g.outline(x + 12 + cx * CELL, y + 20 + cy * CELL, CELL, CELL, 0xC0203830);
		}
		int right = x + BOARD + 24;
		for (int i = 0; i < PAINTS.length(); i++) {
			int px = right + i % 8 * 14;
			int py = y + 20 + i / 8 * 14;
			boolean held = PAINTS.charAt(i) == this.paint;
			g.fill(px, py, px + 13, py + 13, held ? Panel.AMBER : 0xFF14231F);
			g.fill(px + (held ? 2 : 1), py + (held ? 2 : 1), px + (held ? 11 : 12), py + (held ? 11 : 12), Drawing.PAINTS[i]);
		}
		for (int i = 0; i < 9; i++) {
			g.blit(RenderPipelines.GUI_TEXTURED, picture, right + i % 3 * S, y + 60 + i / 3 * S, 0.0F, 0.0F, S, S, S, S);
		}
	}

	@Override
	public void onClose() {
		this.drawing = false;
		super.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
