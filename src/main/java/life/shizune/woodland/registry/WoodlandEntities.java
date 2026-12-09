package life.shizune.woodland.registry;

import java.util.List;
import java.util.Set;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.draw.ClothEntity;
import life.shizune.woodland.guest.CallerEntity;
import life.shizune.woodland.guest.GuestEntity;
import life.shizune.woodland.guest.MistlingEntity;
import life.shizune.woodland.guest.ValleyFolk;
import life.shizune.woodland.home.DisplayBlock;
import life.shizune.woodland.home.DisplayEntity;
import life.shizune.woodland.home.SeatEntity;
import life.shizune.woodland.home.ShadowLampBlock;
import life.shizune.woodland.home.ShadowLampEntity;
import life.shizune.woodland.home.StorageBlock;
import life.shizune.woodland.home.StorageEntity;
import life.shizune.woodland.nature.BoatEntity;
import life.shizune.woodland.nature.FloatEntity;
import life.shizune.woodland.nature.ShadowEntity;
import life.shizune.woodland.nature.WildEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** The mod's entities, and what cupboards and stands keep. None of the entities is saved: the valley sends its creatures and guests out again wherever somebody is. */
public final class WoodlandEntities {
	/** 林客: everybody who lives in the valley. */
	public static final EntityType<GuestEntity> GUEST = register("guest",
		EntityType.Builder.<GuestEntity>of(GuestEntity::new, MobCategory.MISC).sized(0.8F, 1.5F).eyeHeight(1.2F).clientTrackingRange(10).noSave().fireImmune());
	/** 過路客: those who only pass through. */
	public static final EntityType<CallerEntity> CALLER = register("caller",
		EntityType.Builder.<CallerEntity>of(CallerEntity::new, MobCategory.MISC).sized(0.9F, 1.4F).eyeHeight(1.1F).clientTrackingRange(10).noSave().fireImmune());
	/** Insects, finds and materials about the valley. */
	public static final EntityType<WildEntity> WILD = register("wild",
		EntityType.Builder.<WildEntity>of(WildEntity::new, MobCategory.MISC).sized(0.7F, 0.6F).clientTrackingRange(4).updateInterval(2).noSave().fireImmune());
	/** A fish, seen from above the water. */
	public static final EntityType<ShadowEntity> SHADOW = register("shadow",
		EntityType.Builder.<ShadowEntity>of(ShadowEntity::new, MobCategory.MISC).sized(0.6F, 0.2F).clientTrackingRange(4).updateInterval(2).noSave().fireImmune());
	/** 水燈: a paper boat with a light in it. */
	public static final EntityType<BoatEntity> BOAT = register("paper_boat",
		EntityType.Builder.<BoatEntity>of(BoatEntity::new, MobCategory.MISC).sized(0.6F, 0.5F).clientTrackingRange(5).updateInterval(2).noSave().fireImmune());
	/** The float on a reed rod's line. */
	public static final EntityType<FloatEntity> FLOAT = register("float",
		EntityType.Builder.<FloatEntity>of(FloatEntity::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(2).noSave().noSummon().fireImmune());

	/** 霧團子: a scrap of fog that goes along with somebody. */
	public static final EntityType<MistlingEntity> MISTLING = register("mistling",
		EntityType.Builder.<MistlingEntity>of(MistlingEntity::new, MobCategory.MISC).sized(0.6F, 0.8F).clientTrackingRange(5).updateInterval(1).noSave().noSummon().fireImmune());

	/** What holds somebody sitting down. */
	public static final EntityType<SeatEntity> SEAT = register("seat",
		EntityType.Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC).sized(0.1F, 0.1F).passengerAttachments(0.0F).clientTrackingRange(6).noSummon().fireImmune());

	public static final BlockEntityType<StorageEntity> STORAGE = block("storage", StorageEntity::new, StorageBlock.class);
	public static final BlockEntityType<ClothEntity> CLOTH = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Woodland.id("cloth"), new BlockEntityType<>(ClothEntity::new,
		Set.of(WoodlandBlocks.DRAWN_CLOTH)));
	public static final BlockEntityType<DisplayEntity> DISPLAY = block("display", DisplayEntity::new, DisplayBlock.class);
	public static final BlockEntityType<ShadowLampEntity> SHADOW_LAMP = block("shadow_lamp", ShadowLampEntity::new, ShadowLampBlock.class);

	private WoodlandEntities() {
	}

	public static void init() {
		for (EntityType<? extends ValleyFolk> folk : List.of(GUEST, CALLER)) {
			FabricDefaultAttributeRegistry.register(folk, PathfinderMob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FOLLOW_RANGE, 64.0)
				.add(Attributes.STEP_HEIGHT, 1.0));
		}
	}

	private static <T extends BlockEntity> BlockEntityType<T> block(final String name, final BlockEntityType.BlockEntitySupplier<T> make, final Class<? extends Block> kind) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Woodland.id(name), new BlockEntityType<>(make, Set.copyOf(Furniture.ofKind(kind))));
	}

	private static <T extends Entity> EntityType<T> register(final String name, final EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Woodland.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}
}
