package life.shizune.woodland.guest;

import java.util.ArrayList;
import java.util.List;
import life.shizune.woodland.item.EveningItem;
import life.shizune.woodland.nature.BoatEntity;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.registry.WoodlandEntities;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.Places;
import life.shizune.woodland.world.ValleyShape;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What happens on the valley's own evenings: the opening, what there is to see and hear, and a photograph afterwards. */
public final class Evenings {
	private static final double ROUND = 44.0;
	private static final Vec3 POND = new Vec3(17.5, ValleyShape.WATER + 1.0, 15.5);
	private static final int BOATS = 12;
	private static final int[] LEAVES = {0xE07A2E, 0xC9482B, 0xE8B33C, 0xA8552A};
	/** How many pictures the sparks can draw. */
	private static final int PICTURES = 6;
	/** Who sings when, by place in the list; -1 is a breath. The very last note is the keeper's. */
	private static final int[] TUNE = {0, 2, 3, 4, 3, -1, 5, 4, 3, 2, 1, -1, 0, 1, 2, 3, 4, 5, 6, -1, 7, 6, 5, 4, 5, -1, 7, 8, -1, -1, -1, -1, -1, -1};
	private static final int BEAT = 9;

	private static @Nullable Evening last;

	private Evenings() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> last = null);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			Evening now = server.getTickCount() % 20 == 0 ? Evening.now(server.overworld()) : last;
			if (last != null && now == null) {
				over(server, last);
			}
			last = now;
			if (now != null) {
				show(server.overworld(), now, server.getTickCount());
			}
		});
	}

	/** The bell is rung with one of the small things in hand; false if it is only the bell. */
	static boolean begin(final ServerPlayer keeper) {
		ItemStack held = keeper.getMainHandItem();
		if (!(held.getItem() instanceof EveningItem item)) {
			return false;
		}
		ServerLevel level = keeper.level();
		if (!Rounds.teaHour(Almanac.hour(level))) {
			keeper.sendSystemMessage(Component.translatable("message.woodland.evening.wait"), true);
			return true;
		}
		int today = Almanac.day(level) + 1;
		if (Valley.of(level).count("eveday") == today) {
			keeper.sendSystemMessage(Component.translatable("message.woodland.evening.already"), true);
			return true;
		}
		Evening evening = item.evening();
		held.consume(1, keeper);
		Valley.change(level.getServer(), l -> l.with("eveday", today).with("evehour", (int) (Almanac.hour(level) * 100.0)).with("evening", evening.ordinal()));
		List<Component> lines = new ArrayList<>(List.of(Component.translatable("evening.woodland." + evening.id())));
		lines.addAll(Story.lines("eve_" + evening.id(), 3));
		for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
			Show.to(player, Show.TALE, "eve_" + evening.id(), lines);
		}
		return true;
	}

	private static List<ServerPlayer> there(final ServerLevel level) {
		return level.getPlayers(p -> p.position().distanceTo(Vec3.atCenterOf(Places.FIRE)) < ROUND);
	}

	/** Everybody who stayed gets a photograph, the first time of each kind. */
	private static void over(final MinecraftServer server, final Evening evening) {
		for (ServerPlayer player : there(server.overworld())) {
			if (!Valley.of(player).has("evening/" + evening.id())) {
				Valley.change(player, l -> l.with("evening/" + evening.id()));
				Story.give(player, photograph(player, evening));
				player.sendSystemMessage(Component.translatable("message.woodland.evening.photograph"), true);
			}
		}
	}

	public static ItemStack photograph(final ServerPlayer player, final Evening evening) {
		ItemStack photograph = new ItemStack(WoodlandItems.PHOTOGRAPH);
		photograph.set(DataComponents.ITEM_NAME, Component.translatable("item.woodland.photograph.of", Component.translatable("evening.woodland." + evening.id())));
		photograph.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("photograph.woodland." + evening.id(), player.getDisplayName()).withStyle(ChatFormatting.GRAY))));
		return photograph;
	}

	private static void show(final ServerLevel level, final Evening evening, final int tick) {
		List<ServerPlayer> there = there(level);
		if (there.isEmpty()) {
			return;
		}
		RandomSource random = level.getRandom();
		switch (evening) {
			case LEAVES -> {
				if (tick % 4 == 0) {
					for (ServerPlayer player : there) {
						level.sendParticles(player, ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, 0xFF000000 | LEAVES[random.nextInt(LEAVES.length)]), false, false,
							player.getX(), player.getY() + 6.0, player.getZ(), 6, 9.0, 1.5, 9.0, 0.0);
					}
				}
			}
			case SNOW -> {
				if (tick % 2 == 0) {
					for (ServerPlayer player : there) {
						level.sendParticles(player, ParticleTypes.SNOWFLAKE, false, false, player.getX(), player.getY() + 5.0, player.getZ(), 20, 8.0, 2.5, 8.0, 0.0);
					}
				}
				if (tick % 30 == 0 && random.nextInt(3) > 0) {
					level.playSound(null, Places.FIRE, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 1.4F, GuestKind.values()[random.nextInt(8)].pitch);
				}
			}
			case SPARKS -> {
				if (tick % 34 == 0) {
					burst(level, random);
				}
				if (tick % 6 == 0) {
					for (GuestKind kind : GuestKind.values()) {
						GuestEntity guest = Rounds.find(kind);
						if (guest != null && random.nextInt(3) == 0) {
							sparkle(level, guest.getEyePosition().add(guest.getForward().scale(0.7)).add(0.0, -0.2, 0.0));
						}
					}
				}
			}
			case BOATS -> {
				if (tick % 40 == 0 && level.getEntitiesOfClass(BoatEntity.class, new AABB(POND, POND).inflate(9.0, 3.0, 9.0)).size() < BOATS) {
					double turn = random.nextDouble() * Mth.TWO_PI;
					launch(level, POND.add(Math.cos(turn) * 4.0, 0.0, Math.sin(turn) * 4.0));
				}
			}
			case SONG -> {
				if (tick % BEAT == 0) {
					sing(level, tick / BEAT % TUNE.length);
				}
			}
		}
	}

	/** Puts a lit boat on the water. */
	public static void launch(final ServerLevel level, final Vec3 at) {
		BoatEntity boat = new BoatEntity(WoodlandEntities.BOAT, level);
		boat.snapTo(at.x, at.y, at.z, level.getRandom().nextFloat() * 360.0F, 0.0F);
		level.addFreshEntity(boat);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.BOAT_PADDLE_WATER, SoundSource.AMBIENT, 0.4F, 1.4F);
	}

	private static void burst(final ServerLevel level, final RandomSource random) {
		Vec3 at = POND.add(random.nextGaussian() * 6.0, 11.0 + random.nextDouble() * 7.0, random.nextGaussian() * 6.0);
		for (ServerPlayer player : level.players()) {
			Show.to(player, Show.SPARK, "", List.of(), String.valueOf(at.x), String.valueOf(at.y), String.valueOf(at.z), String.valueOf(random.nextInt(PICTURES + 2)));
		}
		level.playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_TWINKLE_FAR, SoundSource.AMBIENT, 2.0F, 1.0F);
	}

	/** A few sparks off a stick. */
	public static void sparkle(final ServerLevel level, final Vec3 at) {
		level.sendParticles(ParticleTypes.FIREWORK, at.x, at.y, at.z, 4, 0.05, 0.05, 0.05, 0.05);
	}

	private static void sing(final ServerLevel level, final int beat) {
		int who = TUNE[beat];
		GuestEntity guest = who < 0 ? null : Rounds.find(GuestKind.values()[who]);
		if (guest != null) {
			guest.hum(1.5F);
			level.sendParticles(ParticleTypes.NOTE, guest.getX(), guest.getEyeY() + 0.7, guest.getZ(), 1, 0.1, 0.1, 0.1, 1.0);
		}
	}
}
