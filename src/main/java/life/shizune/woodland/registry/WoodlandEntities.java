package life.shizune.woodland.registry;

import life.shizune.woodland.Woodland;
import life.shizune.woodland.guest.GuestEntity;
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

/** The mod's entities. None of them is saved: the valley sends its creatures and guests out again wherever somebody is. */
public final class WoodlandEntities {
	/** 林客: everybody who lives in the valley. */
	public static final EntityType<GuestEntity> GUEST = register("guest",
		EntityType.Builder.<GuestEntity>of(GuestEntity::new, MobCategory.MISC).sized(0.8F, 1.5F).eyeHeight(1.2F).clientTrackingRange(10).noSave().fireImmune());
	/** Insects, finds and materials about the valley. */
	public static final EntityType<WildEntity> WILD = register("wild",
		EntityType.Builder.<WildEntity>of(WildEntity::new, MobCategory.MISC).sized(0.7F, 0.6F).clientTrackingRange(4).updateInterval(2).noSave().fireImmune());
	/** A fish, seen from above the water. */
	public static final EntityType<ShadowEntity> SHADOW = register("shadow",
		EntityType.Builder.<ShadowEntity>of(ShadowEntity::new, MobCategory.MISC).sized(0.6F, 0.2F).clientTrackingRange(4).updateInterval(2).noSave().fireImmune());
	/** The float on a reed rod's line. */
	public static final EntityType<FloatEntity> FLOAT = register("float",
		EntityType.Builder.<FloatEntity>of(FloatEntity::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(2).noSave().noSummon().fireImmune());

	private WoodlandEntities() {
	}

	public static void init() {
		FabricDefaultAttributeRegistry.register(GUEST, PathfinderMob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FOLLOW_RANGE, 64.0)
			.add(Attributes.STEP_HEIGHT, 1.0));
	}

	private static <T extends Entity> EntityType<T> register(final String name, final EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Woodland.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}
}
