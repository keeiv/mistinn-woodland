package life.shizune.woodland.client.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import life.shizune.woodland.guest.GuestKind;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Reads a guest's shape from {@code assets/woodland/guests/<id>.json}: its parts in order, each with a parent, a hinge, a
 * turn in degrees and its boxes ({@code u, v, x, y, z, width, height, depth, swell}). The same file lays out the
 * texture for painting.
 */
final class GuestSpec {
	private GuestSpec() {
	}

	static LayerDefinition read(final GuestKind kind) {
		try (InputStream in = Objects.requireNonNull(GuestSpec.class.getResourceAsStream("/assets/woodland/guests/" + kind.id() + ".json"), kind.id())) {
			JsonObject spec = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			MeshDefinition mesh = new MeshDefinition();
			Map<String, PartDefinition> parts = new HashMap<>();
			parts.put("", mesh.getRoot());
			for (JsonElement element : spec.getAsJsonArray("parts")) {
				JsonObject part = element.getAsJsonObject();
				CubeListBuilder cubes = CubeListBuilder.create();
				for (JsonElement box : part.getAsJsonArray("boxes")) {
					JsonArray b = box.getAsJsonArray();
					cubes.texOffs(b.get(0).getAsInt(), b.get(1).getAsInt()).addBox(at(b, 2), at(b, 3), at(b, 4), at(b, 5), at(b, 6), at(b, 7), new CubeDeformation(at(b, 8)));
				}
				JsonArray hinge = part.getAsJsonArray("hinge");
				JsonArray turn = part.getAsJsonArray("turn");
				PartPose pose = PartPose.offsetAndRotation(at(hinge, 0), at(hinge, 1), at(hinge, 2), at(turn, 0) * Mth.DEG_TO_RAD, at(turn, 1) * Mth.DEG_TO_RAD,
					at(turn, 2) * Mth.DEG_TO_RAD);
				String name = part.get("name").getAsString();
				parts.put(name, parts.get(part.get("parent").getAsString()).addOrReplaceChild(name, cubes, pose));
			}
			return LayerDefinition.create(mesh, spec.get("texture").getAsInt(), spec.get("texture").getAsInt());
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static float at(final JsonArray array, final int index) {
		return array.get(index).getAsFloat();
	}
}
