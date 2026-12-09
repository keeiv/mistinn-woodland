package life.shizune.woodland.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import java.util.function.Consumer;
import life.shizune.woodland.draw.Drawing;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/** A drawn cloth in a hand or a slot shows its drawing. */
public final class ClothItemRenderer implements SpecialModelRenderer<Drawing> {
	private static final float LOW = 1.0F / 16.0F;
	private static final float WIDE = 14.0F / 16.0F;
	private static final float THICK = 0.5F / 16.0F;

	@Override
	public Drawing extractArgument(final ItemStack stack) {
		return stack.getOrDefault(Drawing.TYPE, Drawing.BLANK);
	}

	@Override
	public void submit(final @Nullable Drawing drawing, final PoseStack pose, final SubmitNodeCollector nodes, final int light, final int overlay, final boolean foil, final int outline) {
		Identifier picture = Drawings.picture(drawing == null ? Drawing.BLANK : drawing);
		Vector3f up = new Vector3f(0.0F, WIDE, 0.0F);
		Drawings.square(pose, nodes, picture, new Vector3f(LOW, LOW, 0.5F + THICK), new Vector3f(WIDE, 0.0F, 0.0F), up, new Vector3f(0.0F, 0.0F, 1.0F), light, overlay);
		Drawings.square(pose, nodes, picture, new Vector3f(LOW + WIDE, LOW, 0.5F - THICK), new Vector3f(-WIDE, 0.0F, 0.0F), up, new Vector3f(0.0F, 0.0F, -1.0F), light, overlay);
	}

	@Override
	public void getExtents(final Consumer<Vector3fc> output) {
		output.accept(new Vector3f(LOW, LOW, 0.5F - THICK));
		output.accept(new Vector3f(LOW + WIDE, LOW + WIDE, 0.5F + THICK));
	}

	/** Named by the item's model. */
	public record Unbaked() implements SpecialModelRenderer.Unbaked<Drawing> {
		public static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

		@Override
		public MapCodec<Unbaked> type() {
			return CODEC;
		}

		@Override
		public ClothItemRenderer bake(final SpecialModelRenderer.BakingContext context) {
			return new ClothItemRenderer();
		}
	}
}
