package life.shizune.woodland.client.render;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.client.Greetings;
import life.shizune.woodland.client.screen.Lines;
import life.shizune.woodland.guest.Caller;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.ValleyFolk;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.phys.Vec3;

/** Draws everybody who lives in the valley or passes through it, each with its own shape and paint. */
public final class GuestRenderer extends MobRenderer<ValleyFolk, GuestState, GuestModel> {
	/** How wide words over a head may be before they take a second line. */
	private static final int WIDE = 150;
	private static final List<String> ALL = Stream.concat(Stream.of(GuestKind.values()).map(GuestKind::id), Stream.of(Caller.values()).map(Caller::id)).toList();

	private final Map<String, GuestModel> models = new HashMap<>();

	public GuestRenderer(final EntityRendererProvider.Context context) {
		super(context, new GuestModel(context.bakeLayer(layer(ALL.getFirst())), names(ALL.getFirst())), 0.45F);
		for (String id : ALL) {
			this.models.put(id, new GuestModel(context.bakeLayer(layer(id)), names(id)));
		}
	}

	public static void layers() {
		for (String id : Stream.concat(ALL.stream(), Stream.of("mistling")).toList()) {
			ModelLayerRegistry.registerModelLayer(layer(id), () -> GuestSpec.read(id));
		}
	}

	static ModelLayerLocation layer(final String id) {
		return new ModelLayerLocation(Woodland.id("guest_" + id), "main");
	}

	static List<String> names(final String id) {
		try (InputStream in = GuestRenderer.class.getResourceAsStream("/assets/woodland/guests/" + id + ".json")) {
			JsonObject spec = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			List<String> names = new ArrayList<>();
			spec.getAsJsonArray("parts").forEach(part -> names.add(part.getAsJsonObject().get("name").getAsString()));
			return names;
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	@Override
	public void submit(final GuestState state, final PoseStack pose, final SubmitNodeCollector collector, final CameraRenderState camera) {
		this.model = this.models.get(state.id);
		super.submit(state, pose, collector, camera);
	}

	@Override
	public GuestState createRenderState() {
		return new GuestState();
	}

	@Override
	public void extractRenderState(final ValleyFolk guest, final GuestState state, final float partialTicks) {
		super.extractRenderState(guest, state, partialTicks);
		state.id = guest.id();
		state.maker = guest.getId();
		state.dozing = guest.dozing();
		// a greeting is drawn where a name would be, over the head; a longer one in two lines, the second where a score
		// would go under a name
		Component greeting = Greetings.over(guest.getId());
		if (greeting != null) {
			Font font = Minecraft.getInstance().font;
			List<String> lines = Lines.of(font, greeting, WIDE);
			if (lines.size() > 2) {
				lines = Lines.of(font, greeting, font.width(greeting) / 2 + 12);
			}
			String all = greeting.getString();
			String first = lines.getFirst();
			state.nameTag = Component.literal(first);
			state.scoreText = lines.size() > 1 && all.length() > first.length() ? Component.literal(all.substring(first.length()).strip()) : null;
			state.nameTagAttachment = guest.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, guest.getYRot(partialTicks));
		}
		// whoever speaks turns its head to whom it speaks to, as far as a neck goes
		Vec3 to = Greetings.looksAt(guest.getId(), partialTicks);
		if (to != null) {
			Vec3 from = guest.getEyePosition(partialTicks);
			Vec3 d = to.subtract(from);
			float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
			float turned = Greetings.turned(partialTicks);
			state.yRot = Mth.lerp(turned, state.yRot, Mth.clamp(Mth.wrapDegrees(yaw - state.bodyRot), -70.0F, 70.0F));
			state.xRot = Mth.lerp(turned, state.xRot, (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
		}
	}

	@Override
	public Identifier getTextureLocation(final GuestState state) {
		return Woodland.id("textures/entity/guest/" + state.id + ".png");
	}
}
