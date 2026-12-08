package life.shizune.woodland.test;

import java.util.EnumSet;
import java.util.Set;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.client.notebook.NotebookScreen;
import life.shizune.woodland.guest.Errands;
import life.shizune.woodland.guest.GuestEntity;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Rounds;
import life.shizune.woodland.guest.Wish;
import life.shizune.woodland.guest.Wishes;
import life.shizune.woodland.nature.WildEntity;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.Keepsafe;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Small wishes of every kind: told by everybody, changed for another, and each met the way it asks to be. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandWishTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.command("gamerule send_command_feedback false");
			visit.command("gamerule advance_time false");
			visit.command("time set 4000");
			this.told(context, visit);
			this.find(context, visit);
			this.hide(context, visit);
			this.rest(context, visit);
		}
	}

	private static GuestEntity go(final ClientGameTestContext context, final ValleyVisit visit, final GuestKind kind) {
		visit.on(p -> p.connection.teleport(kind.place.getX() + 0.5, kind.place.getY() + 1.0, kind.place.getZ() + 2.5, 180.0F, 10.0F));
		for (int i = 0; i < 40 && !visit.server(p -> Rounds.find(kind) != null); i++) {
			context.waitTicks(10);
		}
		GuestEntity guest = visit.server(p -> Rounds.find(kind));
		visit.on(p -> p.connection.teleport(guest.getX(), guest.getY(), guest.getZ() + 2.4, 180.0F, 5.0F));
		context.waitTicks(10);
		return guest;
	}

	private static void told(final ClientGameTestContext context, final ValleyVisit visit, final GuestKind kind) {
		GuestEntity guest = go(context, visit, kind);
		Set<Wish> told = visit.server(p -> {
			Set<Wish> all = EnumSet.noneOf(Wish.class);
			for (int i = 0; i < 60; i++) {
				Valley.change(p, l -> l.with("met/" + kind.id(), 0));
				Wishes.ask(p, guest);
				all.add(Wishes.open(Valley.of(p), kind));
				Wishes.other(p, guest);
			}
			ValleyVisit.check(p.getInventory().countItem(WoodlandItems.PARCEL) == 0, "a parcel goes back when somebody would rather not");
			p.getInventory().clearContent();
			return all;
		});
		Woodland.LOGGER.info("[woodland test] {} asks for {}", kind, told);
		ValleyVisit.check(told.size() >= 3, kind + " asks for different things");
	}

	private void told(final ClientGameTestContext context, final ValleyVisit visit) {
		for (GuestKind kind : GuestKind.values()) {
			told(context, visit, kind);
		}
		context.setScreen(() -> null);
	}

	/** Has a guest ask until it asks for this. */
	private static void until(final ValleyVisit visit, final GuestEntity guest, final Wish wish) {
		String id = guest.kind().id();
		visit.on(p -> {
			for (int i = 0; i < 300 && Wishes.open(Valley.of(p), guest.kind()) != wish; i++) {
				Wishes.other(p, guest);
				Valley.change(p, l -> l.with("met/" + id, 0));
				p.getInventory().clearContent();
				Wishes.ask(p, guest);
			}
			ValleyVisit.check(Wishes.open(Valley.of(p), guest.kind()) == wish, id + " asks for " + wish);
		});
	}

	private static void done(final ValleyVisit visit, final GuestKind kind, final String what) {
		ValleyVisit.check(visit.server(p -> Wishes.open(Valley.of(p), kind) == null), what);
	}

	private void find(final ClientGameTestContext context, final ValleyVisit visit) {
		GuestEntity burr = go(context, visit, GuestKind.BURR);
		until(visit, burr, Wish.FIND);
		context.waitTicks(80);
		visit.photo("wish_find");
		visit.on(p -> Wishes.ask(p, burr));
		context.waitTicks(80);
		context.setScreen(() -> null);
		context.waitTicks(5);
		int spot = visit.server(p -> Valley.of(p).count("spot/burr"));
		double x = spot / 1024 - 512 + 0.5;
		double z = spot % 1024 - 512 + 0.5;
		visit.command("tp @a " + x + " 90 " + z);
		context.waitTicks(60);
		visit.on(p -> {
			WildEntity lost = p.level().getEntitiesOfClass(WildEntity.class, p.getBoundingBox().inflate(14.0, 60.0, 14.0), w -> WoodlandItems.LOST.contains(w.item().getItem())).getFirst();
			p.connection.teleport(lost.getX(), lost.getY() + 0.5, lost.getZ() + 2.5, 180.0F, 35.0F);
		});
		context.waitTicks(60);
		visit.photo("wish_lost");
		visit.on(p -> {
			WildEntity lost = p.level().getEntitiesOfClass(WildEntity.class, p.getBoundingBox().inflate(14.0), w -> WoodlandItems.LOST.contains(w.item().getItem())).getFirst();
			lost.interact(p, InteractionHand.MAIN_HAND, lost.position());
		});
		GuestEntity again = go(context, visit, GuestKind.BURR);
		visit.on(p -> Wishes.ask(p, again));
		done(visit, GuestKind.BURR, "what was lost is back");
		context.waitTicks(70);
		visit.photo("wish_found");
		context.setScreen(() -> null);
	}

	private void hide(final ClientGameTestContext context, final ValleyVisit visit) {
		GuestEntity ringlet = go(context, visit, GuestKind.RINGLET);
		until(visit, ringlet, Wish.HIDE);
		context.waitTicks(80);
		visit.photo("wish_hide");
		Vec3 before = visit.server(p -> ringlet.position());
		context.runOnClient(mc -> ClientPlayNetworking.send(new Ask("hide", "ringlet", 1)));
		context.setScreen(() -> null);
		context.waitTicks(30);
		visit.photo("wish_count");
		context.waitTicks(60);
		ValleyVisit.check(visit.server(p -> ringlet.position().distanceTo(before)) > 8.0, "it has gone to hide");
		visit.on(p -> p.connection.teleport(ringlet.getX(), ringlet.getY(), ringlet.getZ() + 3.0, 180.0F, 10.0F));
		context.waitTicks(30);
		visit.photo("wish_hidden");
		visit.on(p -> Errands.talk(p, ringlet));
		done(visit, GuestKind.RINGLET, "and is found");
		context.setScreen(() -> null);
	}

	private void rest(final ClientGameTestContext context, final ValleyVisit visit) {
		GuestEntity kettle = go(context, visit, GuestKind.KETTLE);
		until(visit, kettle, Wish.FURNISH);
		visit.on(p -> {
			ItemStack piece = p.getInventory().getNonEquipmentItems().stream().filter(s -> s.getItem() instanceof BlockItem).findFirst().orElseThrow();
			BlockPos at = GuestKind.KETTLE.place.offset(2, 0, 2);
			p.level().setBlockAndUpdate(at, ((BlockItem) piece.getItem()).getBlock().defaultBlockState());
			Keepsafe.mark(p.level(), at, true);
			Wishes.ask(p, kettle);
		});
		done(visit, GuestKind.KETTLE, "a piece set up near the teahouse counts");
		until(visit, kettle, Wish.PARCEL);
		GuestKind to = visit.server(p -> GuestKind.values()[Valley.of(p).count("about/kettle")]);
		context.runOnClient(mc -> mc.gui.setScreen(new NotebookScreen(NotebookScreen.Tab.STEPS)));
		context.waitTicks(10);
		visit.photo("wish_notebook");
		context.setScreen(() -> null);
		GuestEntity other = go(context, visit, to);
		visit.on(p -> Errands.talk(p, other));
		done(visit, GuestKind.KETTLE, "the parcel reaches " + to);
		context.waitTicks(80);
		visit.photo("wish_parcel");
		GuestEntity whorl = go(context, visit, GuestKind.WHORL);
		until(visit, whorl, Wish.SHOW);
		visit.on(p -> {
			Valley.change(p, l -> l.with("about/whorl", 2000));
			p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(WoodlandItems.HATS.get("acorn_cap")));
			Wishes.ask(p, whorl);
			ValleyVisit.check(!p.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), "what was only to be seen is kept");
		});
		done(visit, GuestKind.WHORL, "a hat has been looked at");
		context.setScreen(() -> null);
	}
}
