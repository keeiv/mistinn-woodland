package life.shizune.woodland.draw;

import life.shizune.woodland.registry.WoodlandEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Remembers what is drawn on a cloth that has been put somewhere. */
public final class ClothEntity extends BlockEntity {
	private Drawing drawing = Drawing.BLANK;

	public ClothEntity(final BlockPos pos, final BlockState state) {
		super(WoodlandEntities.CLOTH, pos, state);
	}

	public Drawing drawing() {
		return this.drawing;
	}

	@Override
	protected void applyImplicitComponents(final DataComponentGetter components) {
		super.applyImplicitComponents(components);
		this.drawing = components.getOrDefault(Drawing.TYPE, Drawing.BLANK);
	}

	@Override
	protected void collectImplicitComponents(final DataComponentMap.Builder components) {
		super.collectImplicitComponents(components);
		components.set(Drawing.TYPE, this.drawing);
	}

	@Override
	public void removeComponentsFromTag(final ValueOutput output) {
		output.discard("drawing");
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.drawing = input.read("drawing", Drawing.CODEC).orElse(Drawing.BLANK);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		output.store("drawing", Drawing.CODEC, this.drawing);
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
