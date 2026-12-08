package life.shizune.woodland.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.woodland.registry.WoodlandItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Whatever somebody carries on their back. A unit of its model is a pixel of the skin, and z eight is where the back begins. */
public final class BackLayer<M extends PlayerModel> extends RenderLayer<AvatarRenderState, M> {
	private final ItemModelResolver models;

	public BackLayer(final LivingEntityRenderer<?, AvatarRenderState, M> renderer, final EntityRendererProvider.Context context) {
		super(renderer);
		this.models = context.getItemModelResolver();
	}

	@Override
	public void submit(final PoseStack pose, final SubmitNodeCollector collector, final int light, final AvatarRenderState state, final float yRot, final float xRot) {
		// the state only carries what armour draws
		ClientLevel level = Minecraft.getInstance().level;
		ItemStack worn = level != null && level.getEntity(state.id) instanceof LivingEntity wearer ? wearer.getItemBySlot(EquipmentSlot.CHEST) : ItemStack.EMPTY;
		if (state.isInvisible || !WoodlandItems.BACKS.containsValue(worn.getItem())) {
			return;
		}
		ItemStackRenderState carried = new ItemStackRenderState();
		this.models.updateForTopItem(carried, worn, ItemDisplayContext.HEAD, null, null, 0);
		pose.pushPose();
		this.getParentModel().body.translateAndRotate(pose);
		pose.translate(0.0F, 0.375F, 0.14F);
		pose.scale(1.0F, -1.0F, -1.0F);
		carried.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
		pose.popPose();
	}
}
