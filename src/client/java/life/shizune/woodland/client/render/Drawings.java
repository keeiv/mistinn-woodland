package life.shizune.woodland.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.LinkedHashMap;
import java.util.Map;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.draw.Drawing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;

/** Turns drawings into pictures the game can show, and keeps the ones seen lately. */
public final class Drawings {
	private static final int KEPT = 512;
	private static final Map<String, Identifier> READY = new LinkedHashMap<>(64, 0.75F, true);
	private static int made;

	private Drawings() {
	}

	/** The picture of some cells. */
	public static Identifier picture(final Drawing drawing) {
		Identifier ready = READY.get(drawing.cells());
		if (ready != null) {
			return ready;
		}
		NativeImage image = new NativeImage(Drawing.SIDE, Drawing.SIDE, false);
		for (int x = 0; x < Drawing.SIDE; x++) {
			for (int y = 0; y < Drawing.SIDE; y++) {
				image.setPixel(x, y, drawing.paint(x, y));
			}
		}
		Identifier id = Woodland.id("drawing/" + made++);
		Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, image));
		READY.put(drawing.cells(), id);
		if (READY.size() > KEPT) {
			String oldest = READY.keySet().iterator().next();
			Minecraft.getInstance().getTextureManager().release(READY.remove(oldest));
		}
		return id;
	}

	/** Nothing drawn in one world is kept for the next. */
	public static void clear() {
		READY.values().forEach(Minecraft.getInstance().getTextureManager()::release);
		READY.clear();
	}

	/** One picture as a flat square: its lower left corner, the way right, the way up, and the way it faces. */
	static void square(final PoseStack pose, final SubmitNodeCollector nodes, final Identifier picture, final Vector3f corner, final Vector3f right, final Vector3f up,
		final Vector3f out, final int light,
		final int overlay) {
		nodes.submitCustomGeometry(pose, RenderTypes.entityCutoutCull(picture), (p, buffer) -> {
			for (int i = 0; i < 4; i++) {
				float u = i == 1 || i == 2 ? 1.0F : 0.0F;
				float v = i > 1 ? 1.0F : 0.0F;
				buffer.addVertex(p, corner.x + right.x * u + up.x * v, corner.y + right.y * u + up.y * v, corner.z + right.z * u + up.z * v)
					.setColor(-1).setUv(u, 1.0F - v).setOverlay(overlay).setLight(light).setNormal(p, out.x, out.y, out.z);
			}
		});
	}
}
