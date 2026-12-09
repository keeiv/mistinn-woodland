package life.shizune.woodland.net;

import java.util.List;
import life.shizune.woodland.Woodland;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** The server asks a client to show something: a talk, a list, a returned word, the fog closing. */
public record Show(String what, String about, List<Component> lines, List<String> options) implements CustomPacketPayload {
	/** Somebody speaks: about is the guest, the lines are what they say, the options what can be answered. */
	public static final String TALK = "talk";
	/** The shopkeeper's goods: each option is an item and its price. */
	public static final String SHOP = "shop";
	/** The workbench. */
	public static final String BENCH = "bench";
	/** The tea stove opens: what can be cooked. */
	public static final String STOVE = "stove";
	/** The shopkeeper opens the house's account. */
	public static final String HOUSE = "house";
	/** A letter out of the box: about is its id; for a small thing the options are who sent it and what was in it. */
	public static final String LETTER = "letter";
	/** A word has come back: about is the species. */
	public static final String WORD = "word";
	/** The bell carries further: about is the part of the valley that has opened. */
	public static final String REACH = "reach";
	/** The fog has turned somebody round. */
	public static final String FOG = "fog";
	/** Music: about is the song or the flute, the option is the notes to give back. */
	public static final String TUNE = "tune";
	/** The tea maker puts the kettle on. */
	public static final String BREW = "brew";
	/** A spark opens in the air: the options are where, and which picture. */
	public static final String SPARK = "spark";
	/** A name for the mistling. */
	public static final String MISTLING = "mistling";
	/** The bell on a raft has been touched. */
	public static final String ISLES = "isles";
	/** Paper at the letterbox. */
	public static final String WRITE = "write";
	/** Paper for the bell: about is the tune it has. */
	public static final String BELLTUNE = "belltune";
	/** The easel: about is the drawing to go on with, its cells and then its title. */
	public static final String EASEL = "easel";
	/** Somebody makes a gesture: about is which, the option whose it is. */
	public static final String GESTURE = "gesture";
	/** Lines told over the world, one after another. */
	public static final String TALE = "tale";
	/** News of the day, on a card at the corner of the screen: somebody has come, the wind has got up, a contest is on. */
	public static final String NOTICE = "notice";

	public static final Type<Show> TYPE = new Type<>(Woodland.id("show"));
	public static final StreamCodec<RegistryFriendlyByteBuf, Show> CODEC = StreamCodec.composite(
		ByteBufCodecs.STRING_UTF8, Show::what,
		ByteBufCodecs.STRING_UTF8, Show::about,
		ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list()), Show::lines,
		ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Show::options,
		Show::new);

	@Override
	public Type<Show> type() {
		return TYPE;
	}

	public static void to(final ServerPlayer player, final String what, final String about, final List<Component> lines, final String... options) {
		if (ServerPlayNetworking.canSend(player, TYPE)) {
			ServerPlayNetworking.send(player, new Show(what, about, lines, List.of(options)));
		}
	}

	/** A piece of news for somebody: on a card for those who can show one, in the chat for those who cannot. */
	public static void notice(final ServerPlayer player, final Component news) {
		if (ServerPlayNetworking.canSend(player, TYPE)) {
			ServerPlayNetworking.send(player, new Show(NOTICE, "", List.of(news), List.of()));
		} else {
			player.sendSystemMessage(news);
		}
	}

	public static void all(final MinecraftServer server, final String what, final String about, final List<Component> lines) {
		server.getPlayerList().getPlayers().forEach(player -> to(player, what, about, lines));
	}
}
