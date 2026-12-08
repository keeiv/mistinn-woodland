package life.shizune.woodland.client;

import life.shizune.woodland.registry.WoodlandItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Whoever steps off something high with an umbrella up comes down slowly; crouching lets go of the air. */
public final class Umbrellas {
	private static final double SLOW = -0.13;

	private Umbrellas() {
	}

	public static boolean is(final ItemStack stack) {
		return WoodlandItems.UMBRELLAS.containsValue(stack.getItem());
	}

	static void tick(final LocalPlayer player) {
		Vec3 going = player.getDeltaMovement();
		if (going.y < SLOW && (is(player.getMainHandItem()) || is(player.getOffhandItem())) && !player.onGround() && !player.isShiftKeyDown() && !player.isInWater()
			&& !player.getAbilities().flying && !player.isPassenger()) {
			player.setDeltaMovement(going.x, SLOW, going.z);
		}
	}
}
