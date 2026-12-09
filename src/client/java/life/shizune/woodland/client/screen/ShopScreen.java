package life.shizune.woodland.client.screen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import life.shizune.woodland.guest.Caller;
import life.shizune.woodland.guest.Goods;
import life.shizune.woodland.guest.Happenings;
import life.shizune.woodland.item.SpeciesItem;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.Store;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The stall, the workbench and the stove, which are the same list looked at from two sides: what there is on the left, and for the
 * stall what somebody carries that it would buy on the right. Holding shift does ten at a time.
 */
public final class ShopScreen extends Screen {
	private static final int W = 380;
	private static final int H = 214;
	private static final int ROWS = 9;

	private final @Nullable Caller caller;
	private final List<String> wares;
	private final List<Goods.Recipe> makes;
	private final boolean bench;
	private int scroll;
	private int seen = -1;

	private ShopScreen(final String title, final @Nullable Caller caller, final List<String> wares, final List<Goods.Recipe> makes) {
		super(Component.translatable("screen.woodland." + title));
		this.caller = caller;
		this.wares = wares;
		this.makes = makes;
		this.bench = !makes.isEmpty();
	}

	/** The shop, or what somebody passing through has with them. */
	public static ShopScreen shop(final String who, final List<String> wares) {
		Caller caller = Caller.byId(who);
		return new ShopScreen(caller == null ? "shop" : "shop." + who, caller, wares, List.of());
	}

	/** The workbench or the stove. */
	public static ShopScreen make(final String title, final List<Goods.Recipe> makes) {
		return new ShopScreen(title, null, List.of(), makes);
	}

	private int left() {
		return Math.max(6, (this.width - W) / 2);
	}

	private int top() {
		return Math.max(6, (this.height - H) / 2);
	}

	private int panelWidth() {
		return Math.min(W, this.width - 12);
	}

	private int many() {
		return this.minecraft.hasShiftDown() ? 10 : 1;
	}

	@Override
	protected void init() {
		int half = this.bench ? this.panelWidth() - 20 : this.panelWidth() / 2 - 14;
		int y = this.top() + 30;
		List<Goods.Recipe> recipes = this.makes.stream().filter(r -> r.known(Valley.of(this.minecraft.player))).toList();
		int rows = this.bench ? recipes.size() : this.wares.size();
		this.scroll = Math.clamp(this.scroll, 0, Math.max(0, rows - ROWS));
		for (int i = this.scroll; i < Math.min(rows, this.scroll + ROWS); i++) {
			this.addRenderableWidget(this.bench ? this.recipe(recipes.get(i), y, half) : this.ware(this.wares.get(i).split(" "), y, half));
			y += 19;
		}
		if (!this.bench) {
			this.sellRows(this.left() + this.panelWidth() / 2 + 4, half);
		}
	}

	private Panel.Row ware(final String[] ware, final int y, final int w) {
		ItemStack stack = new ItemStack(Goods.item(ware[0]), Integer.parseInt(ware[1]));
		int price = Integer.parseInt(ware[2]);
		Component name = stack.getCount() > 1 ? Component.translatable("screen.woodland.many", stack.getHoverName(), stack.getCount()) : stack.getHoverName();
		Panel.Row row = new Panel.Row(this.left() + 10, y, w, stack.copyWithCount(1), name, Component.literal(String.valueOf(price)), () -> this.ask("buy", ware[0], 1));
		row.active = Valley.of(this.minecraft.player).count(Valley.CHESTNUTS) >= price;
		return row;
	}

	private Panel.Row recipe(final Goods.Recipe recipe, final int y, final int w) {
		ItemStack stack = new ItemStack(recipe.result(), recipe.many());
		StringBuilder needs = new StringBuilder();
		boolean enough = true;
		for (Map.Entry<Item, Integer> need : new LinkedHashMap<>(recipe.needs()).entrySet()) {
			int have = this.minecraft.player.getInventory().countItem(need.getKey());
			enough &= have >= need.getValue();
			needs.append(needs.isEmpty() ? "" : "  ").append(new ItemStack(need.getKey()).getHoverName().getString()).append(' ').append(have).append('/').append(need.getValue());
		}
		Component name = stack.getCount() > 1 ? Component.translatable("screen.woodland.many", stack.getHoverName(), stack.getCount()) : stack.getHoverName();
		Panel.Row row = new Panel.Row(this.left() + 10, y, w, stack.copyWithCount(1), name, Component.literal(needs.toString()), () -> this.ask("make", Goods.id(recipe.result()), this.many()));
		row.active = enough;
		return row;
	}

	private void sellRows(final int x, final int w) {
		List<Item> carried = new ArrayList<>();
		for (ItemStack stack : this.minecraft.player.getInventory().getNonEquipmentItems()) {
			boolean unnamed = stack.getItem() instanceof SpeciesItem species && !Valley.known(species.species().id());
			if (!unnamed && this.price(stack.getItem()) > 0 && !carried.contains(stack.getItem())) {
				carried.add(stack.getItem());
			}
		}
		int y = this.top() + 30;
		for (Item item : carried.subList(0, Math.min(ROWS, carried.size()))) {
			int price = this.price(item);
			Component name = Component.translatable("screen.woodland.many", new ItemStack(item).getHoverName(), this.minecraft.player.getInventory().countItem(item));
			this.addRenderableWidget(new Panel.Row(x, y, w, new ItemStack(item), name, Component.literal("+" + price), () -> this.ask("sell", Goods.id(item), this.many())));
			y += 19;
		}
	}

	private int price(final Item item) {
		int times = this.caller == null && item == Goods.wanted(Valley.of(this.minecraft.level)) ? Goods.WANTED : 1;
		return this.caller == null ? Goods.price(item) * times : this.caller.price(item);
	}

	private void ask(final String what, final String about, final int times) {
		ClientPlayNetworking.send(new Ask(what, this.caller == null ? about : this.caller.id() + " " + about, times));
	}

	@Override
	public void tick() {
		// the rows follow the pouch
		int now = Valley.of(this.minecraft.player).count(Valley.CHESTNUTS) * 31;
		for (ItemStack stack : this.minecraft.player.getInventory().getNonEquipmentItems()) {
			now = now * 31 + stack.getItem().hashCode() + stack.getCount();
		}
		if (now != this.seen) {
			this.seen = now;
			this.rebuildWidgets();
		}
	}

	@Override
	public boolean mouseScrolled(final double x, final double y, final double sideways, final double up) {
		this.scroll -= (int) Math.signum(up);
		this.rebuildWidgets();
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		int x = this.left();
		int y = this.top();
		Panel.draw(g, x, y, this.panelWidth(), H);
		g.text(this.font, this.title, x + 12, y + 12, Panel.AMBER, false);
		Component pouch = Component.translatable("hud.woodland.chestnuts", Valley.of(this.minecraft.player).count(Valley.CHESTNUTS));
		g.text(this.font, pouch, x + this.panelWidth() - 12 - this.font.width(pouch), y + 12, Panel.TEXT, false);
		Item wanted = this.bench || this.caller != null ? null : Goods.wanted(Valley.of(this.minecraft.level));
		if (wanted != null) {
			Component words = Component.translatable("screen.woodland.wanted", new ItemStack(wanted).getHoverName(), Goods.WANTED);
			g.text(this.font, words, x + this.panelWidth() / 2 - this.font.width(words) / 2, y + 12, Panel.SOFT, false);
		}
		// on Burr's cheap day the corner says so, in place of the hint
		boolean sale = !this.bench && this.caller == null && Happenings.today(this.minecraft.level) == Happenings.Kind.SALE;
		Component shift = Component.translatable(sale ? "screen.woodland.shop.sale" : "screen.woodland.shift");
		int left = this.bench ? 0 : Store.left(Valley.of(this.minecraft.level));
		Component note = this.caller != null ? Component.translatable("screen.woodland.after." + this.caller.id())
			: left > 0 ? Component.translatable("screen.woodland.shop.grows", left) : Component.empty();
		int wide = this.font.width(note);
		boolean both = wide + this.font.width(shift) + 32 < this.panelWidth();
		// where both do not fit on the line, the cheap day comes before the note, and the note before the hint
		if (!sale || both) {
			g.text(this.font, note, x + this.panelWidth() - 12 - wide, y + H - 12, Panel.SOFT, false);
		}
		if (sale || both) {
			g.text(this.font, shift, x + 12, y + H - 12, sale ? Panel.AMBER : Panel.DIM, false);
		}
	}
}
