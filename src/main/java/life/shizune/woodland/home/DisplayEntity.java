package life.shizune.woodland.home;

import life.shizune.woodland.registry.WoodlandEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** The thing on a stand. */
public final class DisplayEntity extends BlockEntity {
	private ItemStack shown = ItemStack.EMPTY;

	public DisplayEntity(final BlockPos pos, final BlockState state) {
		super(WoodlandEntities.DISPLAY, pos, state);
	}

	public ItemStack shown() {
		return this.shown;
	}

	/** Puts something else on the stand, and gives back what was there. */
	public ItemStack show(final ItemStack next) {
		ItemStack before = this.shown;
		this.shown = next;
		this.setChanged();
		this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
		return before;
	}

	@Override
	public void preRemoveSideEffects(final BlockPos pos, final BlockState state) {
		if (this.level != null && !this.shown.isEmpty()) {
			Block.popResource(this.level, pos, this.shown);
			this.shown = ItemStack.EMPTY;
		}
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.shown = input.read("shown", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		output.store("shown", ItemStack.OPTIONAL_CODEC, this.shown);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(final HolderLookup.Provider registries) {
		return this.saveCustomOnly(registries);
	}
}
