package life.shizune.woodland.client.film;

import java.util.List;
import life.shizune.woodland.client.Hud;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.world.Places;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The opening, played once when somebody first comes to the valley, after the way Exile opens a fight: the view taken
 * off the player and moved through the real valley in a few shots, black bars in, a card or two at the lower left,
 * and the four lines of the arrival as words under the picture. It comes down through the fog, follows the path up
 * behind them, looks at the hand on the copper in their pocket, goes to the empty bell, and hands the view back
 * at their own eyes. Esc ends it, and the lines not yet shown are told as usual.
 */
public final class OpeningFilm {
	/** One shot: from when to when, the eye and what it looks at at both ends, the lens, and how the player stands. */
	record Shot(int from, int to, Vec3 eyeFrom, Vec3 eyeTo, Vec3 lookFrom, Vec3 lookTo, float fov, float yaw, float pitch) {
	}

	/** A card at the lower left: the wordmark, or a place's name with a line under it. */
	record Card(int from, int to, String key, boolean wordmark) {
	}

	static final int LENGTH = 600;
	/** How long the picture takes to come out of black, and the bars to go at the end. */
	private static final float FADE = 30.0F;
	private static final float BARS_OUT = 50.0F;
	private static final int EYES = 10;

	private static @Nullable OpeningFilm current;
	/** The lines waiting for the world to load, and how long they have waited. */
	private static @Nullable Show pending;
	private static int waited;
	/** After this long the world has still not loaded, and the lines are told as usual. */
	private static final int GIVE_UP = 600;
	/** Set by the game tests that want to see it; other tests are spared it. */
	private static boolean wanted = System.getProperty("fabric.client.gametest") == null;

	private final List<Shot> shots;
	final List<Card> cards;
	/** The arrival's lines, each under one shot. */
	final List<Component> lines;
	private final Show told;
	private int ticks;
	private final CameraType before;
	private final boolean hudHidden;

	private OpeningFilm(final Minecraft mc, final Show told) {
		this.told = told;
		this.lines = told.lines();
		this.shots = shots(mc);
		this.cards = List.of(new Card(30, 120, "", true), new Card(400, 490, "film.woodland.bell", false));
		this.before = mc.options.getCameraType();
		this.hudHidden = mc.gui.hud.isHidden();
	}

	public static @Nullable OpeningFilm current() {
		return current;
	}

	/** On leaving a world: nothing is left waiting or playing for the next one. */
	public static void forget() {
		pending = null;
		OpeningFilm film = current;
		if (film != null) {
			film.end(Minecraft.getInstance(), false);
		}
	}

	/** Lets a game test see the opening. */
	public static void want(final boolean see) {
		wanted = see;
	}

	/**
	 * Takes the first arrival's lines for the opening, if they are those; true when it has. The film waits for the world
	 * to have loaded round the player before it starts, so that its shots are laid on the ground as it is.
	 */
	public static boolean takes(final Show show) {
		Minecraft mc = Minecraft.getInstance();
		if (!wanted || current != null || pending != null || mc.player == null || !show.about().equals("arrive") || show.lines().isEmpty()) {
			return false;
		}
		pending = show;
		waited = 0;
		return true;
	}

	private static void begin(final Minecraft mc, final Show show) {
		OpeningFilm film = new OpeningFilm(mc, show);
		current = film;
		mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		if (!film.hudHidden) {
			mc.gui.hud.toggle();
		}
		mc.gui.setScreen(new OpeningFilmScreen(film));
	}

	/**
	 * The shots, laid on the valley as it is: the ground under each eye is looked up, so that a shot along the path never
	 * goes through a hill, and the player is where the server has put them.
	 */
	private static List<Shot> shots(final Minecraft mc) {
		Vec3 me = mc.player.position();
		Vec3 chest = me.add(0.0, 1.3, 0.0);
		Vec3 fire = Vec3.atCenterOf(Places.FIRE);
		Vec3 bell = Vec3.atCenterOf(Places.BELL).add(0.0, 0.2, 0.0);
		float facing = mc.player.getYRot();
		return List.of(
			// down through the fog towards the fire
			new Shot(0, 140, ground(mc, me.x + 6, me.z + 40, 26.0), ground(mc, me.x + 3, me.z + 17, 9.0), fire.add(0, -2, 0), fire.add(0, 1, 0), 60.0F, facing, 0.0F),
			// up the path, behind them
			new Shot(140, 270, ground(mc, me.x + 2.5, me.z + 24, 1.9), ground(mc, me.x + 0.6, me.z + 5, 1.8), chest.add(-1.0, 0.2, -12.0), chest.add(-0.4, 0.4, -10.0), 55.0F, facing, 4.0F),
			// beside them, the hand at the pocket
			new Shot(270, 400, me.add(2.2, 1.6, -1.2), me.add(1.6, 1.4, -1.6), me.add(0.2, 0.9, 0.0), me.add(0.1, 1.0, 0.0), 45.0F, facing + 20.0F, 45.0F),
			// the empty bell on the bent tree
			new Shot(400, 520, bell.add(4.5, -1.6, 4.0), bell.add(-3.5, -1.4, 4.5), bell, bell.add(0.0, -0.2, 0.0), 50.0F, facing, -8.0F),
			// back behind them, and the view is theirs again
			new Shot(520, LENGTH, bell.add(-2.0, -0.6, 8.0), me.add(0.0, mc.player.getEyeHeight(), 0.0), bell, me.add(0.0, mc.player.getEyeHeight() - 0.15, -9.0), 70.0F, facing, 1.0F));
	}

	/** A point this far over the ground there, tree tops and water counted, so that the view is never inside a tree. */
	private static Vec3 ground(final Minecraft mc, final double x, final double z, final double over) {
		int y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
		return new Vec3(x, Math.max(y, mc.level.getSeaLevel()) + over, z);
	}

	public static void tick(final Minecraft mc) {
		Show waiting = pending;
		if (waiting != null && mc.player != null && mc.level != null) {
			waited++;
			boolean ready = mc.gui.screen() == null && mc.level.hasChunkAt(mc.player.blockPosition()) && mc.level.hasChunkAt(Places.BELL) && waited > 20;
			if (ready || waited > GIVE_UP) {
				pending = null;
				if (ready) {
					begin(mc, waiting);
				} else {
					Hud.tell(waiting);
				}
			}
			return;
		}
		OpeningFilm film = current;
		if (film == null) {
			return;
		}
		if (mc.player == null || mc.level == null) {
			film.end(mc, false);
			return;
		}
		film.ticks++;
		// the last few ticks are seen from the player's own eyes, where the shot has come to: their body is not in the way
		if (film.ticks >= LENGTH - EYES && mc.options.getCameraType() != CameraType.FIRST_PERSON) {
			mc.options.setCameraType(CameraType.FIRST_PERSON);
		}
		if (film.ticks >= LENGTH) {
			film.end(mc, false);
		}
	}

	/** Ends the opening: skipped, the lines not yet shown are told over the world as usual. */
	void end(final Minecraft mc, final boolean skipped) {
		this.end(mc, skipped, true);
	}

	/** Ends it; {@code close} is false when its screen is already going. */
	void end(final Minecraft mc, final boolean skipped, final boolean close) {
		if (current != this) {
			return;
		}
		current = null;
		mc.options.setCameraType(this.before);
		if (!this.hudHidden && mc.gui.hud.isHidden()) {
			mc.gui.hud.toggle();
		}
		if (close && mc.gui.screen() instanceof OpeningFilmScreen) {
			mc.gui.setScreen(null);
		}
		if (skipped) {
			int shown = Math.min(this.lines.size(), this.line(this.ticks) + 1);
			List<Component> left = this.lines.subList(Math.max(0, shown), this.lines.size());
			if (!left.isEmpty()) {
				Hud.tell(new Show(this.told.what(), this.told.about(), List.copyOf(left), this.told.options()));
			}
		}
	}

	/** Ticks run, for the game test. */
	public int ticks() {
		return this.ticks;
	}

	/** The picture's time, in ticks into the opening. */
	float time(final float partial) {
		return Mth.clamp(this.ticks + partial, 0.0F, LENGTH);
	}

	private Shot shot(final float time) {
		for (Shot shot : this.shots) {
			if (time < shot.to) {
				return shot;
			}
		}
		return this.shots.getLast();
	}

	/** How far through its shot the picture is, eased at both ends as a dolly is. */
	private static float through(final Shot shot, final float time) {
		float t = Mth.clamp((time - shot.from) / (shot.to - shot.from), 0.0F, 1.0F);
		return t * t * (3.0F - 2.0F * t);
	}

	public Vec3 eye(final float partial) {
		float time = this.time(partial);
		Shot shot = this.shot(time);
		return shot.eyeFrom.lerp(shot.eyeTo, through(shot, time));
	}

	public Vec3 look(final float partial) {
		float time = this.time(partial);
		Shot shot = this.shot(time);
		return shot.lookFrom.lerp(shot.lookTo, through(shot, time));
	}

	public float fov(final float partial) {
		float time = this.time(partial);
		Shot shot = this.shot(time);
		Shot last = this.shots.getLast();
		// the last shot's lens opens out to the player's own
		if (shot == last) {
			float own = Minecraft.getInstance().options.fov().get();
			return Mth.lerp(through(shot, time), shot.fov, own);
		}
		return shot.fov;
	}

	/** Where the player looks in this shot: ahead up the path, down at the pocket, up at the bell. */
	public float[] pose(final float partial) {
		float time = this.time(partial);
		Shot shot = this.shot(time);
		int at = this.shots.indexOf(shot);
		Shot before = at == 0 ? shot : this.shots.get(at - 1);
		// the head turns over the first second of each shot, from where the last one left it
		float turn = Mth.clamp((time - shot.from) / 20.0F, 0.0F, 1.0F);
		return new float[] {Mth.rotLerp(turn, before.yaw, shot.yaw), Mth.lerp(turn, before.pitch, shot.pitch)};
	}

	/** How far the bars are in, 0 to 1: in at once, out over the last shot. */
	float bars(final float partial) {
		return Mth.clamp((LENGTH - this.time(partial)) / BARS_OUT, 0.0F, 1.0F);
	}

	/** How dark the picture is, 0 to 1: it comes up out of black. */
	float dark(final float partial) {
		return 1.0F - Mth.clamp(this.time(partial) / FADE, 0.0F, 1.0F);
	}

	/** How far one sees through the valley's fog: it opens out as the view comes down through it. */
	public float fog(final float partial) {
		float time = this.time(partial);
		return time < 140.0F ? Mth.lerp(time / 140.0F, 18.0F, 64.0F) : 64.0F;
	}

	/** Which of the arrival's lines goes under the picture now: one to each of the first shots. */
	int line(final float time) {
		Shot shot = this.shot(time);
		return Math.min(this.shots.indexOf(shot), this.lines.size() - 1);
	}

	/** How much of the line's shot has gone, for its words to come and go. */
	float lineAlpha(final float time) {
		Shot shot = this.shot(time);
		float in = Mth.clamp((time - shot.from - 10.0F) / 12.0F, 0.0F, 1.0F);
		float out = Mth.clamp((shot.to - 6.0F - time) / 12.0F, 0.0F, 1.0F);
		return this.shots.indexOf(shot) >= this.lines.size() ? 0.0F : Math.min(in, out);
	}
}
