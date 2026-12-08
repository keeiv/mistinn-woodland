package life.shizune.woodland.registry;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

/** The small good each dish does, for a few minutes: nothing anybody needs, only something nice to have. */
final class Dishes {
	static final List<String> ALL = List.of("rice_ball", "root_candy", "bean_soup", "pumpkin_bun", "stick_bread", "mist_porridge",
		"bean_cake", "tea_jelly", "petal_biscuit", "walnut_mochi", "pumpkin_pot", "picnic_box", "birthday_cake");
	private static final int MINUTE = 1200;

	private Dishes() {
	}

	static Item.Properties food(final String id) {
		List<MobEffectInstance> good = switch (id) {
			case "pumpkin_bun" -> List.of(effect(MobEffects.NIGHT_VISION, 4));
			case "bean_soup", "stick_bread" -> List.of(effect(MobEffects.HASTE, 5));
			case "root_candy" -> List.of(effect(MobEffects.SPEED, 3));
			case "rice_ball" -> List.of(effect(MobEffects.SPEED, 6));
			case "walnut_mochi", "bean_cake" -> List.of(effect(MobEffects.JUMP_BOOST, 5));
			case "mist_porridge", "petal_biscuit" -> List.of(effect(MobEffects.SLOW_FALLING, 5));
			case "tea_jelly" -> List.of(effect(MobEffects.DOLPHINS_GRACE, 5));
			case "pumpkin_pot" -> List.of(effect(MobEffects.NIGHT_VISION, 8), effect(MobEffects.SPEED, 8));
			default -> List.of(effect(MobEffects.SPEED, 12), effect(MobEffects.JUMP_BOOST, 12));
		};
		return new Item.Properties().food(new FoodProperties.Builder().nutrition(4).alwaysEdible().build(),
			Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(good)).build());
	}

	private static MobEffectInstance effect(final Holder<MobEffect> effect, final int minutes) {
		return new MobEffectInstance(effect, minutes * MINUTE, 0, true, false, true);
	}
}
