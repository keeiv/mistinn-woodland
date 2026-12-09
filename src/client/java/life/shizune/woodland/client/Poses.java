package life.shizune.woodland.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import life.shizune.woodland.client.film.OpeningFilm;
import life.shizune.woodland.guest.Gesture;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Who is making what gesture, and how that looks on a body. One's own is watched from the front until it is over. */
public final class Poses {
	private static final Map<Integer, Made> MADE = new HashMap<>();
	private static final float EASE = 6.0F;
	private static @Nullable CameraType before;

	/** A gesture under way: which, since when, and where its maker stood. */
	private record Made(Gesture gesture, int since, Vec3 at) {
	}

	private Poses() {
	}

	static void start(final Minecraft mc, final Gesture gesture, final int id) {
		Entity who = mc.level.getEntity(id);
		if (who == null) {
			return;
		}
		MADE.put(id, new Made(gesture, who.tickCount, who.position()));
		if (who == mc.player && mc.options.getCameraType().isFirstPerson()) {
			before = mc.options.getCameraType();
			mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
		}
	}

	static void tick(final Minecraft mc) {
		MADE.entrySet().removeIf(e -> {
			Entity who = mc.level.getEntity(e.getKey());
			Made made = e.getValue();
			return who == null || who.isPassenger() || who.isCrouching() || who.tickCount < made.since || made.gesture.ticks > 0 && who.tickCount - made.since > made.gesture.ticks
				|| who.position().distanceTo(made.at) > (made.gesture.ticks > 0 ? 0.8 : 0.2);
		});
		if (before != null && !MADE.containsKey(mc.player.getId())) {
			mc.options.setCameraType(before);
			before = null;
		}
	}

	static void clear() {
		MADE.clear();
		if (before != null) {
			Minecraft.getInstance().options.setCameraType(before);
			before = null;
		}
	}

	/** The gesture somebody is making now, if any. */
	public static @Nullable Gesture making(final int id) {
		Made made = MADE.get(id);
		return made == null ? null : made.gesture;
	}

	private static float age(final Made made, final float now) {
		return Math.max(0.0F, now - made.since);
	}

	/** Slowly into it, and slowly out again. */
	private static float share(final Made made, final float age) {
		float in = Math.min(1.0F, age / EASE);
		float out = made.gesture.ticks == 0 ? 1.0F : Mth.clamp((made.gesture.ticks - age) / EASE, 0.0F, 1.0F);
		float both = Math.min(in, out);
		return both * both * (3.0F - 2.0F * both);
	}

	/** A traveller's body. */
	public static void traveller(final PlayerModel model, final AvatarRenderState state) {
		Minecraft mc = Minecraft.getInstance();
		OpeningFilm film = OpeningFilm.current();
		if (film != null && mc.player != null && state.id == mc.player.getId()) {
			// the opening's hand at the pocket: the arm down and a little back, the hand in at the hip
			float[] pocket = film.pocket(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
			turn(model.rightArm, pocket[0], 0.28F - 0.12F * pocket[1], 0.1F, -0.08F);
			model.rightArm.z += 0.6F * pocket[0];
		}
		Made made = MADE.get(state.id);
		if (made == null) {
			return;
		}
		float t = age(made, state.ageInTicks);
		float s = share(made, t);
		ModelPart right = model.rightArm;
		ModelPart left = model.leftArm;
		switch (made.gesture) {
			case WAVE -> turn(right, s, 0.0F, 0.0F, 2.55F + 0.35F * Mth.sin(t * 0.55F));
			case BOW -> {
				lean(model, 0.85F * s);
				turn(right, s, -0.25F, 0.0F, 0.0F);
				turn(left, s, -0.25F, 0.0F, 0.0F);
				model.head.xRot = Mth.lerp(s, model.head.xRot, 0.7F);
			}
			case CLAP -> {
				float beat = 0.5F + 0.16F * Mth.sin(t * 1.1F);
				turn(right, s, -1.25F, -beat, 0.0F);
				turn(left, s, -1.25F, beat, 0.0F);
			}
			case SIT -> {
				model.root().y += 10.0F * s;
				turn(model.rightLeg, s, -1.45F, 0.18F, 0.0F);
				turn(model.leftLeg, s, -1.45F, -0.18F, 0.0F);
				turn(right, s, 0.35F, 0.0F, 0.25F);
				turn(left, s, 0.35F, 0.0F, -0.25F);
				lean(model, -0.12F * s);
			}
			case LIE -> {
				model.root().xRot = -Mth.HALF_PI * s;
				model.root().y += 20.5F * s;
				model.root().z += 12.0F * s;
				turn(right, s, -2.75F, 0.0F, -0.45F);
				turn(left, s, -2.75F, 0.0F, 0.45F);
				turn(model.rightLeg, s, 0.0F, 0.0F, 0.06F);
				turn(model.leftLeg, s, -0.12F, 0.0F, 0.1F);
			}
			case DANCE -> {
				float beat = t * 0.42F;
				model.root().y -= Math.abs(Mth.sin(beat)) * 2.0F * s;
				model.root().yRot = Mth.sin(beat * 0.5F) * 0.6F * s;
				turn(right, s, 0.0F, 0.0F, 1.5F + 0.9F * Mth.sin(beat));
				turn(left, s, 0.0F, 0.0F, -1.5F + 0.9F * Mth.sin(beat));
				model.rightLeg.xRot = Mth.sin(beat) * 0.5F * s;
				model.leftLeg.xRot = -Mth.sin(beat) * 0.5F * s;
				model.head.zRot = Mth.sin(beat) * 0.15F * s;
			}
			case THINK -> {
				turn(right, s, -2.0F, -0.45F, 0.0F);
				turn(left, s, -0.95F, 0.85F, 0.0F);
				model.head.xRot = Mth.lerp(s, model.head.xRot, 0.18F + 0.05F * Mth.sin(t * 0.15F));
				model.head.zRot = 0.14F * s;
			}
			case LAUGH -> {
				lean(model, (-0.14F + 0.05F * Mth.sin(t * 1.2F)) * s);
				turn(right, s, -0.7F, -0.75F, 0.0F);
				turn(left, s, -0.7F, 0.75F, 0.0F);
				model.head.xRot = Mth.lerp(s, model.head.xRot, -0.35F + 0.07F * Mth.sin(t * 1.2F));
			}
			case POINT -> turn(right, s, -1.5F + model.head.xRot, model.head.yRot, 0.0F);
			case STRETCH -> {
				model.root().y -= 0.6F * s;
				lean(model, -0.14F * s);
				turn(right, s, 0.0F, 0.0F, 2.7F);
				turn(left, s, 0.0F, 0.0F, -2.7F);
				model.head.xRot = Mth.lerp(s, model.head.xRot, -0.3F);
			}
		}
	}

	private static void turn(final ModelPart part, final float share, final float x, final float y, final float z) {
		part.setRotation(Mth.lerp(share, part.xRot, x), Mth.lerp(share, part.yRot, y), Mth.lerp(share, part.zRot, z));
	}

	/** Bends at the hip: everything above it goes along. */
	private static void lean(final PlayerModel model, final float by) {
		float down = 12.0F * (1.0F - Mth.cos(by));
		float ahead = 12.0F * Mth.sin(by);
		for (ModelPart part : List.of(model.body, model.head, model.rightArm, model.leftArm)) {
			part.y += down;
			part.z -= ahead;
		}
		model.body.xRot += by;
	}

	/** A guest's body: they are built very differently, so it is told by what parts there are. */
	public static void guest(final Map<String, ModelPart> parts, final int id, final float now) {
		Made made = MADE.get(id);
		if (made == null) {
			return;
		}
		float t = age(made, now);
		float s = share(made, t);
		parts.forEach((name, part) -> {
			float side = name.endsWith("left") ? 1.0F : -1.0F;
			if (name.equals("body")) {
				switch (made.gesture) {
					case BOW -> part.xRot += 0.5F * s;
					case SIT -> part.y += 2.0F * s;
					case DANCE -> {
						part.y -= Math.abs(Mth.sin(t * 0.42F)) * 2.5F * s;
						part.zRot += Mth.sin(t * 0.42F) * 0.2F * s;
						part.yRot += Mth.sin(t * 0.21F) * 0.5F * s;
					}
					case LAUGH -> part.y -= Math.abs(Mth.sin(t * 0.6F)) * 0.9F * s;
					case STRETCH -> part.xRot -= 0.14F * s;
					default -> part.zRot += side * 0.04F * s;
				}
			} else if (name.equals("head")) {
				part.xRot += switch (made.gesture) {
					case BOW -> 0.25F;
					case LAUGH, STRETCH -> -0.3F;
					default -> 0.0F;
				} * s;
				part.zRot += (made.gesture == Gesture.THINK ? 0.25F : made.gesture == Gesture.WAVE ? 0.15F * Mth.sin(t * 0.3F) : 0.0F) * s;
			} else if (name.startsWith("arm") || name.startsWith("wing")) {
				switch (made.gesture) {
					case WAVE -> part.zRot -= side > 0.0F ? 0.0F : -(2.1F + 0.35F * Mth.sin(t * 0.55F)) * s;
					case DANCE -> part.zRot -= side * (1.1F + 0.6F * Mth.sin(t * 0.42F + side)) * s;
					case STRETCH -> part.zRot -= side * 2.3F * s;
					case THINK -> part.xRot -= side > 0.0F ? 0.0F : 1.5F * s;
					case LAUGH -> part.xRot -= 0.6F * s;
					default -> part.xRot -= 0.2F * s;
				}
			}
		});
	}
}
