package life.shizune.woodland.client.film;

import java.util.ArrayList;
import java.util.List;
import life.shizune.woodland.client.Hud;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.world.Places;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The opening, played once when somebody first comes to the valley, after the way Exile opens a fight: the view taken
 * off the player and moved through the real valley in a few shots, black bars in, a card or two at the lower left,
 * and the four lines of the arrival as words under the picture. It comes down through the fog, follows the path up
 * behind them, looks at the hand on the copper in their pocket, goes to the empty bell, and hands the view back
 * at their own eyes. Somebody who comes to a valley that already rings sees a shorter one. Esc ends it, and the lines not yet shown are told as usual.
 */
public final class OpeningFilm {
	/** One shot: from when to when, the eye and what it looks at at both ends, the lens, and how the player stands. */
	record Shot(int from, int to, Vec3 eyeFrom, Vec3 eyeTo, Vec3 lookFrom, Vec3 lookTo, float fov, float yaw, float pitch) {
	}

	/** A card at the lower left: the wordmark, or a place's name with a line under it. */
	record Card(int from, int to, String key, boolean wordmark) {
	}

	/** The whole opening, and the shorter one for somebody who comes to a valley already set going. */
	static final int LENGTH = 600;
	private static final int SHORT = 350;
	/** The arrival's lines for a valley whose bell already rings. */
	private static final String LATE = "arrive.late";
	/** How long the picture takes to come out of black, and the bars to go at the end. */
	private static final float FADE = 30.0F;
	private static final float BARS_OUT = 50.0F;
	private static final int EYES = 10;
	/** When they walk up the path, and how far each tick: an unhurried pace, slower than the game's walk. */
	private static final int WALK_FROM = 160;
	private static final int WALK_TO = 240;
	private static final double STRIDE = 0.12;
	/** The shot of the hand at the pocket, in the full opening. */
	private static final int POCKET = 2;

	private static @Nullable OpeningFilm current;
	/** The lines waiting for the world to load, and how long they have waited. */
	private static @Nullable Show pending;
	private static int waited;
	private static int overall;
	/**
	 * After this long with the world in view and still not loaded round the player, or this much longer in all, the
	 * lines are told as usual instead.
	 */
	private static final int GIVE_UP = 600;
	private static final int GIVE_UP_AT_ALL = 6000;
	/** Set by the game tests that want to see it; other tests are spared it. */
	private static boolean wanted = System.getProperty("fabric.client.gametest") == null;

	private final List<Shot> shots;
	final List<Card> cards;
	/** The arrival's lines, each under one shot. */
	final List<Component> lines;
	private final Show told;
	/** Where the player stood when it began, and the way they walk up the path: nothing, where the way is not clear. */
	private final Vec3 start;
	private final Vec3 walk;
	/** How long this opening runs. */
	public final int length;
	private int ticks;
	private final CameraType before;
	private final boolean hudHidden;

	private OpeningFilm(final Minecraft mc, final Show told) {
		this.told = told;
		this.lines = told.lines();
		boolean late = told.about().equals(LATE);
		this.start = mc.player.position();
		this.walk = way(mc, this.start, mc.player.getYRot());
		this.shots = new ArrayList<>(late ? shortShots(mc, this.start, this.start.add(this.walk)) : shots(mc, this.start, this.start.add(this.walk)));
		this.length = this.shots.getLast().to;
		for (int i = 0; i < this.shots.size(); i++) {
			this.shots.set(i, clear(mc, this.shots.get(i), i == this.shots.size() - 1));
		}
		this.cards = late ? List.of(new Card(30, 120, "", true)) : List.of(new Card(30, 120, "", true), new Card(400, 490, "film.woodland.bell", false));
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
		if (!wanted || current != null || pending != null || mc.player == null || !(show.about().equals("arrive") || show.about().equals(LATE)) || show.lines().isEmpty()) {
			return false;
		}
		pending = show;
		waited = 0;
		overall = 0;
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
	private static List<Shot> shots(final Minecraft mc, final Vec3 me, final Vec3 there) {
		Vec3 fire = Vec3.atCenterOf(Places.FIRE);
		Vec3 bell = Vec3.atCenterOf(Places.BELL).add(0.0, 0.2, 0.0);
		float facing = mc.player.getYRot();
		return List.of(
			// down through the fog towards the fire
			new Shot(0, 140, ground(mc, me.x + 6, me.z + 40, 26.0), ground(mc, me.x + 3, me.z + 17, 9.0), fire.add(0, -2, 0), fire.add(0, 1, 0), 60.0F, facing, 0.0F),
			// up the path, behind them as they walk
			path(mc, me, there, facing),
			// beside them, the hand at the pocket
			new Shot(270, 400, there.add(2.2, 1.6, -1.2), there.add(1.6, 1.4, -1.6), there.add(0.2, 0.9, 0.0), there.add(0.1, 1.0, 0.0), 45.0F, facing + 20.0F, 45.0F),
			// the empty bell on the bent tree
			new Shot(400, 520, bell.add(4.5, -1.6, 4.0), bell.add(-3.5, -1.4, 4.5), bell, bell.add(0.0, -0.2, 0.0), 50.0F, facing, -8.0F),
			// back behind them, and the view is theirs again; from beside the bell rather than over the fire, whose smoke
			// would fill the lens on the way
			new Shot(520, LENGTH, bell.add(5.0, -0.6, 7.0), there.add(0.0, mc.player.getEyeHeight(), 0.0), bell, there.add(0.0, mc.player.getEyeHeight() - 0.15, -9.0), 70.0F, facing, 1.0F));
	}

	/**
	 * The shorter opening, for somebody who comes to a valley whose bell already rings: down through the fog, up the path
	 * behind them, and into their own eyes.
	 */
	private static List<Shot> shortShots(final Minecraft mc, final Vec3 me, final Vec3 there) {
		Vec3 chest = there.add(0.0, 1.3, 0.0);
		Vec3 fire = Vec3.atCenterOf(Places.FIRE);
		float facing = mc.player.getYRot();
		double eye = mc.player.getEyeHeight();
		return List.of(
			new Shot(0, 140, ground(mc, me.x + 6, me.z + 40, 26.0), ground(mc, me.x + 3, me.z + 17, 9.0), fire.add(0, -2, 0), fire.add(0, 1, 0), 60.0F, facing, 0.0F),
			path(mc, me, there, facing),
			new Shot(270, SHORT, ground(mc, there.x + 0.6, there.z + 5, 1.8), there.add(0.0, eye, 0.0), chest.add(-0.4, 0.4, -10.0), there.add(0.0, eye - 0.15, -9.0), 70.0F, facing, 1.0F));
	}

	/**
	 * Up the path behind them as they walk: from straight behind, or from a little to one side where a tree stands
	 * straight behind, whichever way needs the view lifted least. The view starts far behind where they set off and
	 * comes in close behind where they stop.
	 */
	private static Shot path(final Minecraft mc, final Vec3 me, final Vec3 there, final float facing) {
		Vec3 chest = there.add(0.0, 1.3, 0.0);
		Shot best = null;
		double least = Double.MAX_VALUE;
		for (int turn : new int[] {0, 30, -30, 60, -60}) {
			double r = Math.toRadians(turn);
			Vec3 far = new Vec3(2.5 * Math.cos(r) - 24.0 * Math.sin(r), 0.0, 2.5 * Math.sin(r) + 24.0 * Math.cos(r));
			Vec3 near = new Vec3(0.6 * Math.cos(r) - 5.0 * Math.sin(r), 0.0, 0.6 * Math.sin(r) + 5.0 * Math.cos(r));
			Shot shot = new Shot(140, 270, ground(mc, me.x + far.x, me.z + far.z, 1.9), ground(mc, there.x + near.x, there.z + near.z, 1.8),
				chest.add(-1.0, 0.2, -12.0), chest.add(-0.4, 0.4, -10.0), 55.0F, facing, 4.0F);
			Shot cleared = clear(mc, shot, false);
			// a view that cannot see them is the worst of all; past that, the lower the better
			double score = cleared.eyeFrom.y - shot.eyeFrom.y;
			for (int i = 0; i <= 8; i++) {
				double t = i / 8.0;
				Vec3 eye = cleared.eyeFrom.lerp(cleared.eyeTo, t);
				// where they are on their way by then
				float on = Mth.clamp((140.0F + 130.0F * (float) t - WALK_FROM) / (WALK_TO - WALK_FROM), 0.0F, 1.0F);
				if (seen(mc, eye, me.lerp(there, on).add(0.0, 1.3, 0.0)) < 1.0) {
					score += 10.0;
				}
				// leaves right before the lens fill the picture even when they do not hide them
				Vec3 ahead = cleared.lookFrom.lerp(cleared.lookTo, t);
				if (seen(mc, eye, ahead) < Math.min(4.0, eye.distanceTo(ahead)) / eye.distanceTo(ahead)) {
					score += 5.0;
				}
			}
			if (score < least - 0.5) {
				least = score;
				best = shot;
			}
		}
		return best;
	}

	/**
	 * The shot lifted clear of whatever stands in its way, a tree's crown or a roof: the way the eye goes is looked along,
	 * and the shot raised by as much as its worst point needs. The last shot ends at the player's eyes, so only its start
	 * is raised and it comes down to them.
	 */
	private static Shot clear(final Minecraft mc, final Shot shot, final boolean last) {
		double lift = 0.0;
		for (int round = 0; round < 3; round++) {
			double need = 0.0;
			Vec3 from = shot.eyeFrom.add(0.0, lift, 0.0);
			Vec3 to = last ? shot.eyeTo : shot.eyeTo.add(0.0, lift, 0.0);
			// the end of the last shot is the player's own head, which is never in the way
			int samples = last ? 15 : 16;
			for (int i = 0; i <= samples; i++) {
				Vec3 at = from.lerp(to, i / 16.0);
				int up = 0;
				while (up < 24 && blocked(mc, at.add(0.0, up, 0.0))) {
					up++;
				}
				need = Math.max(need, up == 0 ? 0.0 : up + 2.2);
			}
			if (need == 0.0) {
				break;
			}
			lift += need;
		}
		if (lift == 0.0) {
			return shot;
		}
		Vec3 up = new Vec3(0.0, lift, 0.0);
		return new Shot(shot.from, shot.to, shot.eyeFrom.add(up), last ? shot.eyeTo : shot.eyeTo.add(up), shot.lookFrom, shot.lookTo, shot.fov, shot.yaw, shot.pitch);
	}

	/**
	 * The way they walk up the path, ahead of them as they face: as far as {@link #STRIDE} takes them in the walk, or as
	 * far as the ground stays level and open, and nothing at all when that is too short to be a walk.
	 */
	private static Vec3 way(final Minecraft mc, final Vec3 me, final float facing) {
		Vec3 ahead = Vec3.directionFromRotation(0.0F, facing);
		int floor = Mth.floor(me.y);
		double most = STRIDE * (WALK_TO - WALK_FROM);
		double good = 0.0;
		for (double d = 0.5; d <= most + 1.0; d += 0.5) {
			Vec3 at = me.add(ahead.scale(d));
			BlockPos feet = BlockPos.containing(at.x, floor, at.z);
			boolean open = !blocked(mc, Vec3.atCenterOf(feet)) && !blocked(mc, Vec3.atCenterOf(feet.above()))
				&& mc.level.getFluidState(feet).isEmpty() && mc.level.getFluidState(feet.below()).isEmpty();
			if (!open || !mc.level.getBlockState(feet.below()).isSolid()) {
				break;
			}
			good = d;
		}
		// a step short of where it stops being clear
		double length = Math.min(most, good - 1.0);
		return length < 3.0 ? Vec3.ZERO : ahead.scale(length);
	}

	/** Walks the player up the path, a stroll's pace, by the ordinary way of moving: the ground and its steps are theirs. */
	private void stroll(final Minecraft mc) {
		if (this.walk == Vec3.ZERO || this.ticks < WALK_FROM || this.ticks > WALK_TO + 1) {
			return;
		}
		Vec3 left = this.start.add(this.walk).subtract(mc.player.position()).multiply(1.0, 0.0, 1.0);
		Vec3 now = mc.player.getDeltaMovement();
		Vec3 step = this.ticks > WALK_TO || left.length() < 0.15 ? Vec3.ZERO : left.normalize().scale(Math.min(STRIDE, left.length()));
		mc.player.setDeltaMovement(step.x, now.y, step.z);
		// once they have stopped, the rest of the opening is laid where they stand
		if (this.ticks == WALK_TO + 1) {
			Vec3 here = mc.player.position();
			boolean late = this.told.about().equals(LATE);
			List<Shot> again = late ? shortShots(mc, this.start, here) : shots(mc, this.start, here);
			for (int i = 2; i < this.shots.size(); i++) {
				this.shots.set(i, clear(mc, again.get(i), i == this.shots.size() - 1));
			}
		}
	}

	/** How far along the way from the eye to a point one sees before something is in the way, 0 to 1. */
	private static double seen(final Minecraft mc, final Vec3 eye, final Vec3 point) {
		HitResult hit = mc.level.clip(new ClipContext(eye, point, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
		return hit.getType() == HitResult.Type.MISS ? 1.0 : eye.distanceTo(hit.getLocation()) / eye.distanceTo(point);
	}

	private static boolean blocked(final Minecraft mc, final Vec3 at) {
		BlockState state = mc.level.getBlockState(BlockPos.containing(at));
		return !state.isAir() && (state.isSolid() || state.canOcclude() || state.is(BlockTags.LEAVES));
	}

	/** A point this far over the ground there, tree tops and water counted, so that the view is never inside a tree. */
	private static Vec3 ground(final Minecraft mc, final double x, final double z, final double over) {
		int y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
		return new Vec3(x, Math.max(y, mc.level.getSeaLevel()) + over, z);
	}

	public static void tick(final Minecraft mc) {
		Show waiting = pending;
		if (waiting != null && mc.player != null && mc.level != null) {
			// the loading screen can stay up a long while on a slow machine or a long view; only time with the world in
			// view counts towards giving up, with a far longer limit over all for a screen that never goes
			boolean clear = mc.gui.screen() == null;
			waited += clear ? 1 : 0;
			overall++;
			boolean ready = clear && mc.level.hasChunkAt(mc.player.blockPosition()) && mc.level.hasChunkAt(Places.BELL) && waited > 20;
			if (ready || waited > GIVE_UP || overall > GIVE_UP_AT_ALL) {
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
		film.stroll(mc);
		// the last few ticks are seen from the player's own eyes, where the shot has come to: their body is not in the way
		if (film.ticks >= film.length - EYES && mc.options.getCameraType() != CameraType.FIRST_PERSON) {
			mc.options.setCameraType(CameraType.FIRST_PERSON);
		}
		if (film.ticks >= film.length) {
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
		return Mth.clamp(this.ticks + partial, 0.0F, this.length);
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

	/**
	 * How far the right hand is in the coat pocket, 0 to 1, where the bell's heart is: it goes in as the shot of the hand
	 * begins, stays there through it, and comes out as the bell is seen. With it, a small pat, as one checks a thing is
	 * still there.
	 */
	public float[] pocket(final float partial) {
		if (this.shots.size() <= POCKET + 2) {
			return new float[] {0.0F, 0.0F};
		}
		Shot shot = this.shots.get(POCKET);
		float t = this.time(partial) - shot.from;
		float in = Mth.clamp((t - 6.0F) / 18.0F, 0.0F, 1.0F);
		float out = Mth.clamp((shot.to - shot.from + 16.0F - t) / 16.0F, 0.0F, 1.0F);
		float share = Math.min(in, out);
		float pat = t > 58.0F && t < 82.0F ? Mth.sin((t - 58.0F) / 24.0F * Mth.TWO_PI * 2.0F) * 0.5F + 0.5F : 0.0F;
		return new float[] {share * share * (3.0F - 2.0F * share), pat * share};
	}

	/** How far the bars are in, 0 to 1: in at once, out over the last shot. */
	float bars(final float partial) {
		return Mth.clamp((this.length - this.time(partial)) / BARS_OUT, 0.0F, 1.0F);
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
