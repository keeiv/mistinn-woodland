package life.shizune.woodland.guest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import life.shizune.woodland.block.MailboxBlock;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.registry.WoodlandBlocks;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.registry.WoodlandSounds;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.Rim;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The post. At most one letter comes in a day, and it waits in the box for as long as it likes. Everybody has three to
 * write, when they know somebody well enough; after that, now and then, somebody sends a small thing with a line or two.
 */
public final class Post {
	/** Days between two small things. */
	private static final int SMALL_DAYS = 3;
	private static final int NOTES = 8;
	/** Something one wrote oneself has come. */
	static final String OWN = "post/own";
	private static final String PARCEL = "parcel";

	/** One letter: who wrote it is the first half of its id. */
	public record Letter(String id, List<String> when, String gift) {
		public String from() {
			return this.id.substring(0, this.id.indexOf('_'));
		}
	}

	private static final List<Letter> LETTERS = read();

	private Post() {
	}

	private static List<Letter> read() {
		List<Letter> letters = new ArrayList<>();
		try (InputStream in = Objects.requireNonNull(Post.class.getResourceAsStream("/data/woodland/letters.json"), "letters.json is missing")) {
			for (Map.Entry<String, JsonElement> letter : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().entrySet()) {
				JsonObject about = letter.getValue().getAsJsonObject();
				letters.add(new Letter(letter.getKey(), List.of(about.get("when").getAsString().split(" ")), about.get("gift").getAsString()));
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return List.copyOf(letters);
	}

	public static void init() {
		OwnLetter.init();
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 != 0) {
				return;
			}
			boolean any = false;
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				bring(player);
				OwnLetter.bring(player);
				any |= waiting(Valley.of(player));
			}
			ServerLevel level = server.overworld();
			if (level.isLoaded(Rim.MAILBOX)) {
				BlockState box = level.getBlockState(Rim.MAILBOX);
				if (box.is(WoodlandBlocks.MAILBOX) && box.getValue(MailboxBlock.FULL) != any) {
					level.setBlockAndUpdate(Rim.MAILBOX, box.setValue(MailboxBlock.FULL, any));
				}
			}
		});
	}

	/** Every letter there is. */
	public static List<Letter> letters() {
		return LETTERS;
	}

	/** The gift a letter or a parcel holds, written as an id and how many. */
	public static ItemStack gift(final String written) {
		int star = written.indexOf('*');
		return new ItemStack(Goods.item(star < 0 ? written : written.substring(0, star)), star < 0 ? 1 : Integer.parseInt(written.substring(star + 1)));
	}

	public static boolean waiting(final Ledger person) {
		return person.count(PARCEL) > 0 || person.many("post/") > 0;
	}

	/** What has come for somebody since they last looked, once a day. */
	private static void bring(final ServerPlayer player) {
		Ledger person = Valley.of(player);
		Ledger valley = Valley.of(player.level());
		int today = Almanac.day(player.level()) + 1;
		if (person.count("postday") == today || !valley.has(Valley.RUNG) || valley.many("name/") == 0) {
			return;
		}
		Valley.change(player, l -> l.with("postday", today));
		for (Letter letter : LETTERS) {
			GuestKind from = GuestKind.byId(letter.from());
			if (person.count("letter/" + letter.id) == 0 && !person.has("post/" + letter.id) && letter.when.stream().allMatch(c -> Talk.fits(c, player, from))) {
				Valley.change(player, l -> l.with("post/" + letter.id));
				player.sendSystemMessage(Component.translatable("message.woodland.post.new"), true);
				return;
			}
		}
		List<GuestKind> friends = Arrays.stream(GuestKind.values()).filter(k -> k.here(valley) && person.count("friend/" + k.id()) >= 3).toList();
		if (!waiting(person) && !friends.isEmpty() && Math.abs(today - person.count("parcelday")) >= SMALL_DAYS) {
			GuestKind from = friends.get(player.getRandom().nextInt(friends.size()));
			int code = from.ordinal() * NOTES + player.getRandom().nextInt(NOTES) + 1;
			Valley.change(player, l -> l.with(PARCEL, code).with("parcelday", today));
			player.sendSystemMessage(Component.translatable("message.woodland.post.new"), true);
		}
	}

	/** Somebody looks into the box: the letter that has waited longest, or a small thing, or nothing. */
	public static void open(final ServerPlayer player) {
		Ledger person = Valley.of(player);
		for (Letter letter : LETTERS) {
			if (person.has("post/" + letter.id)) {
				int order = person.count("letters") + 1;
				Valley.change(player, l -> l.without("post/" + letter.id).with("letter/" + letter.id, order).with("letters", order));
				Story.give(player, gift(letter.gift));
				page(player, letter.id);
				return;
			}
		}
		if (person.has(OWN)) {
			int order = person.count("letters") + 1;
			int which = OwnLetter.open(player, order);
			Valley.change(player, l -> l.without(OWN).with("letters", order));
			if (which >= 0) {
				Valley.change(player, l -> l.with("ownread", l.count("ownread") + 1));
				page(player, "own:" + which);
				return;
			}
		}
		int parcel = person.count(PARCEL);
		if (parcel == 0) {
			// nothing in it: there is paper, and somebody to write to
			Show.to(player, Show.WRITE, "", List.of());
			return;
		}
		List<Item> could = new ArrayList<>(WoodlandItems.MATERIALS);
		could.addAll(WoodlandItems.TEAS);
		Item item = could.get(player.getRandom().nextInt(could.size()));
		int many = WoodlandItems.TEAS.contains(item) ? 1 : 4;
		Valley.change(player, l -> l.with(PARCEL, 0));
		Story.give(player, new ItemStack(item, many));
		GuestKind from = GuestKind.values()[(parcel - 1) / NOTES % GuestKind.values().length];
		page(player, "small_" + ((parcel - 1) % NOTES + 1), from.id(), Goods.id(item) + "*" + many);
	}

	private static void page(final ServerPlayer player, final String id, final String... about) {
		player.level().playSound(null, player.blockPosition(), WoodlandSounds.PAGE, SoundSource.BLOCKS, 0.8F, 1.1F);
		Show.to(player, Show.LETTER, id, List.of(), about);
	}
}
