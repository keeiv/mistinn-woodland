package life.shizune.woodland.guest;

import java.util.List;
import java.util.Locale;
import life.shizune.woodland.garden.FlowerBlock;
import life.shizune.woodland.item.SpeciesItem;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.world.Nook;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** 過路客: four who only pass through. They come one at a time, stay until somebody has spoken to them, and come round again. */
public enum Caller {
	/** 袋鴉, a crow in a coat of pockets: pictures and curios from everywhere. */
	POCKET(0.667F, "picture_sea", ware("picture_valley", 1, 90), ware("picture_moth", 1, 80), ware("picture_fish", 1, 80), ware("picture_sea", 1, 110),
		hat("ticket_cap", 90), hat("mushroom_hat", 90), hat("acorn_cap", 70), other(Items.MUSIC_DISC_CHIRP, 1, 220), other(Items.NAUTILUS_SHELL, 1, 60)),
	/** 毛球, an old sheep coming undone: rugs, and things for the head. */
	SKEIN(0.891F, "rug_round", ware("rug_bell", 2, 60), ware("rug_rings", 2, 60), ware("rug_rain", 2, 60), ware("rug_petal", 2, 60), ware("rug_round", 4, 100),
		hat("knitted_cap", 90), hat("straw_hat", 90), hat("lily_hat", 80), hat("flower_crown", 70)),
	/** 數星, a mole who counts the stars it cannot see: for star shards it shows how things are made of them. */
	TALLY(1.189F, "star_lamp", hat("night_cap", 90), other(Items.CLOCK, 1, 120), other(Items.CANDLE, 4, 24), other(Items.SPYGLASS, 1, 180), other(Items.MUSIC_DISC_FAR, 1, 220)),
	/** 抽屜, a hermit crab in a chest of drawers: collects, and knows how to show things. */
	DRAWER(0.595F, "curio_cabinet", ware("display_table", 1, 70), ware("glass_case", 1, 100), ware("curio_cabinet", 1, 200), ware("found_shelf", 1, 40),
		other(Items.ITEM_FRAME, 2, 40), other(Items.GLOW_ITEM_FRAME, 1, 40), other(Items.DECORATED_POT, 1, 40));

	/** Its note. */
	public final float pitch;
	/** What it leaves with somebody who has heard all its tales. */
	final String parting;
	/** What it has with it, always. */
	public final List<Goods.Ware> wares;

	Caller(final float pitch, final String parting, final Goods.Ware... wares) {
		this.pitch = pitch;
		this.parting = parting;
		this.wares = List.of(wares);
	}

	private static Goods.Ware ware(final String furniture, final int many, final int price) {
		return other(Furniture.of(furniture).asItem(), many, price);
	}

	private static Goods.Ware hat(final String id, final int price) {
		return other(WoodlandItems.HATS.get(id), 1, price);
	}

	private static Goods.Ware other(final Item item, final int many, final int price) {
		return new Goods.Ware(item, many, price, 0);
	}

	public String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	/** What it gives for something: more than the shop, for the few things it is after. */
	public int price(final Item item) {
		boolean after = switch (this) {
			case POCKET -> item instanceof SpeciesItem s && s.species().kind() == Species.Kind.FIND;
			case DRAWER -> item instanceof SpeciesItem s && s.species().kind() != Species.Kind.FIND;
			case SKEIN -> item == WoodlandItems.DRY_REED || item instanceof BlockItem block && block.getBlock() instanceof FlowerBlock;
			case TALLY -> item == WoodlandItems.STAR_SHARD;
		};
		return after ? Goods.price(item) * 3 / 2 : 0;
	}

	/** Where it lives once it stays. */
	public Nook nook() {
		return Nook.valueOf(this.name());
	}

	/** Whether somebody has asked it to stay. */
	public boolean settled(final Ledger valley) {
		return valley.has("settled/" + this.id());
	}

	/** Where it is at an hour, once it stays: at home, or by the fire for tea. */
	public BlockPos place(final double hour) {
		return Rounds.teaHour(hour) ? Callers.seat(this.ordinal()) : this.nook().door();
	}

	public static @Nullable Caller byId(final String id) {
		for (Caller caller : values()) {
			if (caller.id().equals(id)) {
				return caller;
			}
		}
		return null;
	}

	/** Who is in the valley now. */
	public static @Nullable Caller here(final Ledger valley) {
		int who = valley.count("caller");
		return who < 1 || who > values().length ? null : values()[who - 1];
	}
}
