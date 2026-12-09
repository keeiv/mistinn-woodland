package life.shizune.woodland.client.render;

import java.util.HashMap;
import java.util.Map;
import life.shizune.woodland.client.Poses;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Moves any guest by the names of its parts: the head looks, legs stride, arms swing, ears and tails follow, wings
 * beat slowly. A guest walks with a small roll of its own and breathes when it stands; asleep, its head sinks.
 */
final class GuestModel extends EntityModel<GuestState> {
	private final Map<String, ModelPart> parts = new HashMap<>();

	GuestModel(final ModelPart root, final Iterable<String> names) {
		super(root);
		for (String name : names) {
			find(root, name);
		}
	}

	private void find(final ModelPart from, final String name) {
		if (from.hasChild(name)) {
			this.parts.put(name, from.getChild(name));
			return;
		}
		for (String known : java.util.List.copyOf(this.parts.keySet())) {
			if (this.parts.get(known).hasChild(name)) {
				this.parts.put(name, this.parts.get(known).getChild(name));
				return;
			}
		}
	}

	@Override
	public void setupAnim(final GuestState state) {
		super.setupAnim(state);
		float stride = state.walkAnimationPos * 0.9F;
		float pace = Math.min(1.0F, state.walkAnimationSpeed * 1.6F);
		float age = state.ageInTicks;
		float breath = Mth.sin(age * 0.07F);
		this.parts.forEach((name, part) -> {
			float side = name.endsWith("left") ? 1.0F : -1.0F;
			if (name.equals("body")) {
				part.y += breath * 0.12F * (1.0F - pace) - Math.abs(Mth.sin(stride)) * 0.7F * pace;
				part.zRot += Mth.sin(stride) * 0.06F * pace;
			} else if (name.equals("head")) {
				part.yRot += state.yRot * Mth.DEG_TO_RAD * 0.8F;
				part.xRot += state.dozing ? 0.5F + breath * 0.04F : state.xRot * Mth.DEG_TO_RAD * 0.7F;
				part.zRot += state.dozing ? 0.12F : Mth.sin(age * 0.023F) * 0.04F;
			} else if (name.startsWith("leg")) {
				part.xRot += Mth.cos(stride + (side > 0.0F ? Mth.PI : 0.0F)) * 0.9F * pace;
			} else if (name.startsWith("arm")) {
				part.xRot += Mth.cos(stride + (side > 0.0F ? 0.0F : Mth.PI)) * 0.6F * pace + breath * 0.03F;
				part.zRot -= side * (0.04F + breath * 0.02F);
			} else if (name.startsWith("wing")) {
				part.yRot += side * (0.12F + 0.1F * Mth.sin(age * 0.09F) + 0.35F * pace * Mth.sin(age * 0.5F));
			} else if (name.startsWith("ear") || name.startsWith("feeler")) {
				part.xRot += Mth.sin(age * 0.05F + side) * 0.06F + pace * 0.18F * Mth.sin(stride * 2.0F);
				// a twitch now and then
				part.zRot += side * Math.max(0.0F, Mth.sin(age * 0.031F + side * 2.0F) - 0.97F) * 8.0F;
			} else if (name.startsWith("wisp") || name.equals("sprout")) {
				part.xRot += Mth.sin(age * 0.11F + part.z) * 0.12F;
				part.zRot += Mth.sin(age * 0.08F + part.z * 2.0F) * 0.1F;
			} else if (name.startsWith("tail")) {
				part.yRot += Mth.sin(age * 0.06F) * 0.12F + Mth.sin(stride) * 0.2F * pace;
			}
		});
		Poses.guest(this.parts, state.maker, state.ageInTicks);
	}
}
