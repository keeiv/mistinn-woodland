package life.shizune.woodland.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SimpleAnimatedParticle;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** A spark that opens into a picture in the air, turned to whoever looks. It makes no noise. */
final class Sparks {
	/** The pictures, drawn in sparks; the letters are places in the colours. */
	private static final List<String[]> PICTURES = List.of(
		// a leaf
		new String[] {"......aa.", "....aaba.", "..aaabaa.", ".aaabaaa.", ".aabaaa..", ".abaaa...", ".baa.....", "c........"},
		// a cup of tea
		new String[] {"..d...d..", "...d...d.", "..d...d..", ".........", "eeeeeee..", "ebbbbbeee", "eeeeeee.e", ".eeeeeee.", "..eeeee.."},
		// a chestnut
		new String[] {"....c....", "...ccc...", "..ccccc..", ".ccccccc.", ".cccbccc.", ".ccbbbcc.", "..bbbbb.."},
		// a bell
		new String[] {"....b....", "...aaa...", "..aaaaa..", "..aaaaa..", "..aaaaa..", ".aaaaaaa.", "aaaaaaaaa", "....b...."},
		// a flower
		new String[] {"..ff.ff..", ".fffffff.", ".ffbbbff.", "..fbbbf..", ".ffbbbff.", ".fffffff.", "..ff.ff.."},
		// a fish
		new String[] {"...ddd...d", ".ddddddd.dd", "ddbddddddd", ".ddddddd.dd", "...ddd...d"});
	private static final int[] INKS = {0x8FE0A8, 0xFFE08A, 0xE79A58, 0xA6DDF0, 0xF6F0DC, 0xF7A8C0};
	private static final int GRAINS = 110;
	/** A spark comes to rest about eleven times its first step away. */
	private static final double STEP = 0.062;

	private Sparks() {
	}

	/** Where it opens, and which picture; anything past the last is a plain ball. */
	static void open(final Minecraft mc, final List<String> where) {
		double x = Double.parseDouble(where.get(0));
		double y = Double.parseDouble(where.get(1));
		double z = Double.parseDouble(where.get(2));
		int which = Integer.parseInt(where.get(3));
		RandomSource random = mc.level.getRandom();
		if (which >= PICTURES.size()) {
			int ink = INKS[random.nextInt(INKS.length)];
			for (int i = 0; i < GRAINS; i++) {
				double up = 1.0 - 2.0 * (i + 0.5) / GRAINS;
				double out = Math.sqrt(1.0 - up * up);
				spark(mc, x, y, z, Math.cos(i * 2.399963) * out * 0.4, up * 0.4, Math.sin(i * 2.399963) * out * 0.4, ink);
			}
			return;
		}
		Vec3 look = new Vec3(x - mc.player.getX(), 0.0, z - mc.player.getZ()).normalize();
		String[] rows = PICTURES.get(which);
		for (int row = 0; row < rows.length; row++) {
			for (int at = 0; at < rows[row].length(); at++) {
				char ink = rows[row].charAt(at);
				if (ink != '.') {
					double side = (at - 4.0) * STEP;
					spark(mc, x, y, z, -look.z * side, (rows.length / 2.0 - row) * STEP, look.x * side, INKS[ink - 'a']);
				}
			}
		}
	}

	private static void spark(final Minecraft mc, final double x, final double y, final double z, final double dx, final double dy, final double dz, final int ink) {
		Particle grain = mc.particleEngine.createParticle(ParticleTypes.FIREWORK, x, y, z, dx, dy, dz);
		if (grain instanceof SimpleAnimatedParticle light) {
			light.setColor(ink);
			light.setLifetime(50 + mc.level.getRandom().nextInt(14));
			light.scale(1.6F);
		}
	}
}
