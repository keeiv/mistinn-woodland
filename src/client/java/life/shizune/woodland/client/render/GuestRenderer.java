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
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.guest.GuestEntity;
import life.shizune.woodland.guest.GuestKind;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

/** Draws everybody who lives in the valley, each with its own shape and paint. */
public final class GuestRenderer extends MobRenderer<GuestEntity, GuestState, GuestModel> {
	private final Map<GuestKind, GuestModel> models = new EnumMap<>(GuestKind.class);

	public GuestRenderer(final EntityRendererProvider.Context context) {
		super(context, new GuestModel(context.bakeLayer(layer(GuestKind.WHORL)), names(GuestKind.WHORL)), 0.45F);
		for (GuestKind kind : GuestKind.values()) {
			this.models.put(kind, new GuestModel(context.bakeLayer(layer(kind)), names(kind)));
		}
	}

	public static void layers() {
		for (GuestKind kind : GuestKind.values()) {
			ModelLayerRegistry.registerModelLayer(layer(kind), () -> GuestSpec.read(kind));
		}
	}

	private static ModelLayerLocation layer(final GuestKind kind) {
		return new ModelLayerLocation(Woodland.id("guest_" + kind.id()), "main");
	}

	private static List<String> names(final GuestKind kind) {
		try (InputStream in = GuestRenderer.class.getResourceAsStream("/assets/woodland/guests/" + kind.id() + ".json")) {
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
		this.model = this.models.get(state.kind);
		super.submit(state, pose, collector, camera);
	}

	@Override
	public GuestState createRenderState() {
		return new GuestState();
	}

	@Override
	public void extractRenderState(final GuestEntity guest, final GuestState state, final float partialTicks) {
		super.extractRenderState(guest, state, partialTicks);
		state.kind = guest.kind();
		state.dozing = guest.dozing();
	}

	@Override
	public Identifier getTextureLocation(final GuestState state) {
		return Woodland.id("textures/entity/guest/" + state.kind.id() + ".png");
	}
}
