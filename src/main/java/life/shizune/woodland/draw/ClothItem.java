package life.shizune.woodland.draw;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** A drawn cloth goes by what it was called. */
public final class ClothItem extends BlockItem {
	public ClothItem(final Block block, final Properties properties) {
		super(block, properties);
	}

	@Override
	public Component getName(final ItemStack stack) {
		Drawing drawing = stack.get(Drawing.TYPE);
		return drawing == null || drawing.title().isEmpty() ? super.getName(stack) : Component.translatable("item.woodland.drawn_cloth.called", drawing.title());
	}
}
