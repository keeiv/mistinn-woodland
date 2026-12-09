package life.shizune.woodland.client.render;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the renderer needs to know of a guest. */
public final class GuestState extends LivingEntityRenderState {
	String id = "whorl";
	boolean dozing;
	/** Whose body it is, for gestures. */
	int maker;
}
