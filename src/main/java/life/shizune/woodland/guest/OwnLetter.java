package life.shizune.woodland.guest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.registry.WoodlandSounds;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.Rim;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Player;

/**
 * A letter somebody wrote to themselves: the words, the day it was posted and how that day is written, how long it is
 * to take, and its place among the letters read; zero while it is still on its way.
 */
public record OwnLetter(String words, int posted, int season, int day, String when, int order) {
	private static final Codec<OwnLetter> ONE = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("words").forGetter(OwnLetter::words),
		Codec.INT.fieldOf("posted").forGetter(OwnLetter::posted),
		Codec.INT.fieldOf("season").forGetter(OwnLetter::season),
		Codec.INT.fieldOf("day").forGetter(OwnLetter::day),
		Codec.STRING.fieldOf("when").forGetter(OwnLetter::when),
		Codec.INT.optionalFieldOf("order", 0).forGetter(OwnLetter::order)).apply(i, OwnLetter::new));
	private static final AttachmentType<List<OwnLetter>> ALL = AttachmentRegistry.<List<OwnLetter>>builder().persistent(ONE.listOf()).copyOnDeath()
		.syncWith(ByteBufCodecs.fromCodec(ONE.listOf()), AttachmentSyncPredicate.targetOnly()).buildAndRegister(Woodland.id("own_letters"));

	/** How long one may take, in the order they are offered. */
	public static final List<String> WHEN = List.of("morrow", "week", "month", "rain", "someday");
	/** How long one may be. */
	public static final int LONG = 320;
	/** How many may be on their way at once. */
	private static final int UNDER_WAY = 12;
	private static final int KEPT = 200;

	static void init() {
	}

	public static List<OwnLetter> of(final Player player) {
		return player.getAttachedOrElse(ALL, List.of());
	}

	/** Whether it has been long enough. A clock that was set back or forward never keeps a letter from coming. */
	private boolean due(final ServerPlayer player) {
		int days = Math.abs(Almanac.day(player.level()) - this.posted);
		return this.order == 0 && switch (this.when) {
			case "week" -> days >= 7;
			case "month" -> days >= 28;
			case "rain" -> days >= 1 && player.level().isRaining();
			// as many days as the letter itself says, somewhere between five and twenty-five
			case "someday" -> days >= 5 + Math.floorMod(this.words.hashCode() + this.posted, 21);
			default -> days >= 1;
		};
	}

	/** Puts those whose time has come into the box. */
	static void bring(final ServerPlayer player) {
		if (!Valley.of(player).has(Post.OWN) && of(player).stream().anyMatch(l -> l.due(player))) {
			Valley.change(player, l -> l.with(Post.OWN));
			player.sendSystemMessage(Component.translatable("message.woodland.post.new"), true);
		}
	}

	/** Somebody posts one. */
	static void post(final ServerPlayer player, final String written, final int when) {
		String words = StringUtil.filterText(written, true).strip();
		List<OwnLetter> all = new ArrayList<>(of(player));
		if (words.isEmpty() || when >= WHEN.size() || player.blockPosition().distSqr(Rim.MAILBOX) > 100.0) {
			return;
		}
		if (all.size() >= KEPT || all.stream().filter(l -> l.order == 0).count() >= UNDER_WAY) {
			player.sendSystemMessage(Component.translatable("message.woodland.post.full"), true);
			return;
		}
		all.add(new OwnLetter(words.substring(0, Math.min(LONG, words.length())), Almanac.day(player.level()), Almanac.season(player.level()).ordinal(), Almanac.dayOfSeason(player.level()),
			WHEN.get(Math.max(0, when)), 0));
		player.setAttached(ALL, List.copyOf(all));
		Valley.change(player, l -> l.with("posted", l.count("posted") + 1));
		player.level().playSound(null, Rim.MAILBOX, WoodlandSounds.PAGE, SoundSource.BLOCKS, 0.9F, 0.9F);
		player.sendSystemMessage(Component.translatable("message.woodland.post.sent"), true);
	}

	/** Takes the oldest one that has come out of the box; returns its place in the book, or -1. */
	static int open(final ServerPlayer player, final int order) {
		List<OwnLetter> all = new ArrayList<>(of(player));
		int found = -1;
		for (int i = 0; i < all.size() && found < 0; i++) {
			if (all.get(i).due(player)) {
				found = i;
				OwnLetter l = all.get(i);
				all.set(i, new OwnLetter(l.words, l.posted, l.season, l.day, l.when, order));
			}
		}
		// the rain may have stopped since the flag went up
		for (int i = 0; i < all.size() && found < 0; i++) {
			OwnLetter l = all.get(i);
			if (l.order == 0 && l.when.equals("rain") && Math.abs(Almanac.day(player.level()) - l.posted) >= 1) {
				found = i;
				all.set(i, new OwnLetter(l.words, l.posted, l.season, l.day, l.when, order));
			}
		}
		player.setAttached(ALL, List.copyOf(all));
		return found;
	}
}
