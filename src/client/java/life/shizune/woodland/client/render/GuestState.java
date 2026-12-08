package life.shizune.woodland.client.render;

import life.shizune.woodland.guest.GuestKind;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the renderer needs to know of a guest. */
public final class GuestState extends LivingEntityRenderState {
	GuestKind kind = GuestKind.WHORL;
	boolean dozing;
}
