package life.shizune.woodland.item;

import java.util.Locale;
import java.util.function.Consumer;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.state.Valley;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** Something caught or found. Until its word is written down nobody can say what it is, and its name says so. */
public final class SpeciesItem extends Item {
	private final Species species;

	public SpeciesItem(final Species species, final Properties properties) {
		super(properties);
		this.species = species;
	}

	public Species species() {
		return this.species;
	}

	@Override
	public Component getName(final ItemStack stack) {
		return Valley.known(this.species.id()) ? super.getName(stack)
			: Component.translatable("unnamed.woodland." + this.species.kind().name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.ITALIC);
	}

	@Override
	public void appendHoverText(final ItemStack stack, final TooltipContext context, final TooltipDisplay display, final Consumer<Component> lines, final TooltipFlag flag) {
		if (Valley.known(this.species.id())) {
			lines.accept(Component.translatable("page.woodland." + this.species.id()).withStyle(ChatFormatting.GRAY));
		} else {
			lines.accept(Component.translatable("unnamed.woodland.hint").withStyle(ChatFormatting.DARK_GRAY));
		}
	}
}
