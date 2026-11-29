package dev.softwarevault.lanternbound.game.look;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads a Minecraft skin the way a person would describe it: the skin tone, the hair on top of
 * the head, the shirt, the trousers, the shoes, the eyes, a beard if there is one and one accent
 * colour. The hero keeps its own shape and simply wears these colours.
 */
public final class SkinTones {
	/** Goes up whenever the reading changes, so colours worked out by an older version are read again. */
	public static final int VERSION = 2;

	/** Colours closer than this count as the same material, shaded differently. See {@link #apart}. */
	private static final float SAME = 0.075f;
	/** Lighter than this is white, or near enough: the whites of eyes, shine, paper. */
	private static final float WHITE = 0.82f;
	private static final int GOLD = 0xFFF6B93B;

	private final SkinImage skin;
	private final int s;
	private final int armWidth;
	private final boolean hat;

	private SkinTones(SkinImage skin) {
		this.skin = skin;
		this.s = skin.scale();
		this.armWidth = skin.slim() ? 3 : 4;
		this.hat = !skin.legacy() || hatIsReal(skin);
	}

	/** The seven colours, indexed like {@link HeroLook}. */
	public static int[] of(SkinImage skin) {
		return new SkinTones(skin).read();
	}

	private int[] read() {
		float[] hair = pick(tally(t -> {
			add(t, HEAD_TOP, 0, 8, 2);
			add(t, HEAD_FRONT, 0, 1, 1);
			add(t, HEAD_BACK, 0, 6, 0.5f);
			add(t, HEAD_RIGHT, 0, 3, 0.5f);
			add(t, HEAD_LEFT, 0, 3, 0.5f);
		}), null);
		float[] face = skinTone(hair);
		Tally shirt = tally(t -> {
			add(t, BODY_FRONT, 0, 9, 2);
			add(t, BODY_BACK, 0, 9, 1);
			add(t, BODY_RIGHT, 0, 9, 0.5f);
			add(t, BODY_LEFT, 0, 9, 0.5f);
			add(t, armRight(), 0, 5, 1);
			add(t, armLeft(), 0, 5, 1);
		});
		float[] cloak = pick(hair == null ? shirt : shirt.without(hair, 0.25f), null);
		float[] legs = pick(tally(t -> {
			add(t, LEG_RIGHT, 0, 8, 2);
			add(t, legLeft(), 0, 8, 2);
			add(t, LEG_RIGHT_SIDE, 0, 8, 1);
			add(t, legLeftSide(), 0, 8, 1);
		}), null);
		float[] boots = pick(tally(t -> {
			add(t, LEG_RIGHT, 9, 10, 1);
			add(t, legLeft(), 9, 10, 1);
			add(t, LEG_RIGHT, 10, 12, 2);
			add(t, legLeft(), 10, 12, 2);
			add(t, LEG_RIGHT_SIDE, 10, 12, 1);
			add(t, legLeftSide(), 10, 12, 1);
		}), null);
		if (face == null || hair == null || cloak == null || legs == null || boots == null) {
			return HeroLook.DEFAULT.clone();
		}
		if (!differs(boots, legs)) {
			// no shoes of their own: darker trousers read as boots
			boots = Oklab.withLightness(legs, legs[0] * 0.74f);
		}
		float[] eyes = eyes(face, hair);
		float[] beard = beard(face, hair);
		float[] scarf = accent(face, hair, cloak, legs, boots);

		int[] out = new int[HeroLook.PARTS];
		out[HeroLook.SKIN] = Oklab.argb(clamp(face, 0.30f, 0.96f));
		out[HeroLook.HAIR] = Oklab.argb(clamp(hair, 0.26f, 0.96f));
		out[HeroLook.CLOAK] = Oklab.argb(clamp(cloak, 0.27f, 0.96f));
		out[HeroLook.LEGS] = Oklab.argb(clamp(legs, 0.27f, 0.94f));
		out[HeroLook.BOOTS] = Oklab.argb(clamp(boots, 0.25f, 0.92f));
		out[HeroLook.SCARF] = scarf != null ? Oklab.argb(clamp(scarf, 0.32f, 0.96f)) : plainScarf(cloak, legs, hair);
		out[HeroLook.EYES] = Oklab.argb(eyes);
		out[HeroLook.BEARD] = beard == null ? 0 : Oklab.argb(clamp(beard, 0.24f, 0.96f));
		return out;
	}

	// --- the skin and the beard -------------------------------------------------------------

	/**
	 * The colour of the skin: the face colour that is also on the hands, and is not hair
	 * hanging into the face (or a beard, often the hair's colour too). A hat brim, glasses and
	 * a beard can cover more of a face than skin does, so the plain majority is not enough;
	 * and a bald head is the skin's colour, so being on the hands counts for most.
	 */
	private float[] skinTone(float[] hair) {
		Tally face = tally(t -> add(t, HEAD_FRONT, 1, 8, 1));
		Tally hands = tally(t -> {
			add(t, armRight(), 8, 12, 1);
			add(t, armLeft(), 8, 12, 1);
		});
		Cluster best = null;
		float bestScore = 0;
		for (Cluster c : face.clusters()) {
			float[] lit = c.lit();
			float score = c.weight;
			if (hair != null && !differs(lit, hair)) {
				score *= 0.5f;
			}
			score *= 0.35f + 0.65f * Math.min(1, hands.weightNear(lit) / 4);
			if (score > bestScore) {
				best = c;
				bestScore = score;
			}
		}
		return best == null ? null : best.lit();
	}

	/**
	 * A beard, or null: one colour over a good part of the jaw, on both sides and over more
	 * than one row, so a mouth or a blush does not count; and either the hair's colour or
	 * clearly darker or lighter than the skin, so lips do not either. The outermost columns
	 * are left out, as long hair often frames the face there.
	 */
	private float[] beard(float[] face, float[] hair) {
		Tally all = new Tally();
		Tally left = new Tally();
		Tally right = new Tally();
		Tally[] rows = {new Tally(), new Tally(), new Tally()};
		for (int row = 5; row <= 7; row++) {
			for (int col = 1; col <= 6; col++) {
				int c = visible(HEAD_FRONT, col, row);
				if (differs(Oklab.of(c), face)) {
					all.add(c, 1);
					(col < 4 ? left : right).add(c, 1);
					rows[row - 5].add(c, 1);
				}
			}
		}
		List<Cluster> found = all.clusters();
		if (found.isEmpty()) {
			return null;
		}
		Cluster c = found.get(0);
		float[] lit = c.lit();
		int rowsWithIt = 0;
		for (Tally r : rows) {
			rowsWithIt += r.weightNear(c.seed) > 0 ? 1 : 0;
		}
		boolean shape = c.weight >= 4 && rowsWithIt >= 2 && left.weightNear(c.seed) >= 2 && right.weightNear(c.seed) >= 2;
		boolean colour = hair != null && !differs(lit, hair) || Math.abs(lit[0] - face[0]) >= 0.15f;
		return shape && colour ? lit : null;
	}

	// --- the eyes and the accent ----------------------------------------------------------

	/** The iris colour on the face, made to stand out from the skin around it. */
	private float[] eyes(float[] face, float[] hair) {
		// the eye row is the one with the most matching pairs of non-skin pixels left and right;
		// whites of the eyes make it very likely, a fringe of hair hardly at all
		int eyeRow = -1;
		float bestPairs = 0;
		for (int row = 2; row <= 5; row++) {
			float pairs = 0;
			for (int col = 0; col <= 2; col++) {
				float[] a = Oklab.of(visible(HEAD_FRONT, col, row));
				float[] b = Oklab.of(visible(HEAD_FRONT, 7 - col, row));
				if (differs(a, face) && differs(b, face) && !differs(a, b)) {
					pairs += a[0] > WHITE ? 3 : differs(a, hair) ? 1 : 0.5f;
				}
			}
			if (pairs > bestPairs) {
				bestPairs = pairs;
				eyeRow = row;
			}
		}
		float[] eye = null;
		if (eyeRow >= 0) {
			Tally t = new Tally();
			for (int col : new int[] {0, 1, 2, 5, 6, 7}) {
				int c = visible(HEAD_FRONT, col, eyeRow);
				float[] lab = Oklab.of(c);
				if (differs(lab, face) && lab[0] <= WHITE) {
					boolean mirrored = !differs(lab, Oklab.of(visible(HEAD_FRONT, 7 - col, eyeRow)));
					// pixels next to the middle of the face are more likely the iris than the edge of a fringe
					t.add(c, (mirrored ? 2 : 1) + (col == 2 || col == 5 ? 0.5f : 0));
				}
			}
			List<Cluster> found = t.clusters();
			if (!found.isEmpty()) {
				eye = found.get(0).dark();
			}
		}
		if (eye == null) {
			eye = Oklab.of(HeroLook.DEFAULT[HeroLook.EYES]);
		}
		float gap = eye[0] - face[0];
		if (Math.abs(gap) < 0.2f) {
			if (gap >= 0 && face[0] < 0.72f) {
				eye = Oklab.withLightness(eye, Math.min(0.97f, face[0] + 0.26f));
			} else {
				eye = Oklab.withLightness(eye, Math.max(0.12f, face[0] - 0.32f));
			}
		}
		return eye;
	}

	/**
	 * A second colour from the outfit for the hero's scarf: trim, a print, a jacket over a shirt,
	 * headphones. Null when the outfit has nothing that would stand out, so the scarf stays gold.
	 */
	private float[] accent(float[] face, float[] hair, float[] cloak, float[] legs, float[] boots) {
		Tally t = tally(x -> {
			add(x, BODY_FRONT, 0, 12, 1);
			add(x, BODY_BACK, 0, 12, 0.5f);
			add(x, armRight(), 0, 12, 0.5f);
			add(x, armLeft(), 0, 12, 0.5f);
			if (hat) {
				// headphones, bows and the like sit on the sides; the front of the hat layer is
				// mostly fringe and face details, which belong to hair and eyes
				overlayOnly(x, HEAD_RIGHT, 0.5f);
				overlayOnly(x, HEAD_LEFT, 0.5f);
			}
		});
		float[][] taken = {face, hair, cloak, legs, boots};
		Cluster best = null;
		for (Cluster c : t.clusters()) {
			float[] lit = c.lit();
			boolean fresh = true;
			for (float[] other : taken) {
				fresh &= apart(lit, other) >= 0.13f;
			}
			boolean shows = Oklab.chroma(lit) >= 0.05f || Math.abs(lit[0] - cloak[0]) >= 0.2f;
			if (fresh && shows && c.weight >= 3 && (best == null || c.weight > best.weight)) {
				best = c;
			}
		}
		return best == null ? null : best.lit();
	}

	/**
	 * Lantern gold when the outfit has no accent of its own, unless the shirt is gold-ish too;
	 * then the trousers or the hair lend their colour, or failing that a deeper shirt colour.
	 */
	private static int plainScarf(float[] cloak, float[] legs, float[] hair) {
		float[] gold = Oklab.of(GOLD);
		if (apart(gold, cloak) >= 0.15f) {
			return GOLD;
		}
		for (float[] other : new float[][] {legs, hair}) {
			if (apart(other, cloak) >= 0.15f) {
				return Oklab.argb(clamp(other, 0.32f, 0.96f));
			}
		}
		return Oklab.argb(clamp(Oklab.withLightness(cloak, cloak[0] * 0.7f), 0.3f, 0.96f));
	}

	// --- reading pixels -----------------------------------------------------------------

	/** One side of a body part on the skin sheet, in skin pixels, and where its second layer sits. */
	private record Face(int x, int y, int w, int h, int ox, int oy) {
	}

	private static final Face HEAD_TOP = new Face(8, 0, 8, 8, 40, 0);
	private static final Face HEAD_FRONT = new Face(8, 8, 8, 8, 40, 8);
	private static final Face HEAD_RIGHT = new Face(0, 8, 8, 8, 32, 8);
	private static final Face HEAD_LEFT = new Face(16, 8, 8, 8, 48, 8);
	private static final Face HEAD_BACK = new Face(24, 8, 8, 8, 56, 8);
	private static final Face BODY_FRONT = new Face(20, 20, 8, 12, 20, 36);
	private static final Face BODY_BACK = new Face(32, 20, 8, 12, 32, 36);
	private static final Face BODY_RIGHT = new Face(16, 20, 4, 12, 16, 36);
	private static final Face BODY_LEFT = new Face(28, 20, 4, 12, 28, 36);
	private static final Face LEG_RIGHT = new Face(4, 20, 4, 12, 4, 36);
	private static final Face LEG_RIGHT_SIDE = new Face(0, 20, 4, 12, 0, 36);

	private Face armRight() {
		return new Face(44, 20, armWidth, 12, 44, 36);
	}

	private Face armLeft() {
		return skin.legacy() ? armRight() : new Face(36, 52, armWidth, 12, 52, 52);
	}

	private Face legLeft() {
		return skin.legacy() ? LEG_RIGHT : new Face(20, 52, 4, 12, 4, 52);
	}

	private Face legLeftSide() {
		return skin.legacy() ? LEG_RIGHT_SIDE : new Face(24, 52, 4, 12, 8, 52);
	}

	private interface Fill {
		void into(Tally t);
	}

	private static Tally tally(Fill fill) {
		Tally t = new Tally();
		fill.into(t);
		return t;
	}

	/** Adds rows [from, to) of a face, as the player sees them: second layer over the first. */
	private void add(Tally t, Face f, int from, int to, float weight) {
		float each = weight / (s * s);
		for (int row = from; row < to; row++) {
			for (int col = 0; col < f.w(); col++) {
				for (int j = 0; j < s; j++) {
					for (int i = 0; i < s; i++) {
						t.add(visible(f, col, row, i, j), each);
					}
				}
			}
		}
	}

	/** Adds only the opaque pixels of a face's second layer: hats, headphones, glasses. */
	private void overlayOnly(Tally t, Face f, float weight) {
		float each = weight / (s * s);
		for (int row = 0; row < f.h(); row++) {
			for (int col = 0; col < f.w(); col++) {
				for (int j = 0; j < s; j++) {
					for (int i = 0; i < s; i++) {
						int c = skin.at((f.ox() + col) * s + i, (f.oy() + row) * s + j);
						if (c >>> 24 >= 128) {
							t.add(c, each);
						}
					}
				}
			}
		}
	}

	private int visible(Face f, int col, int row) {
		return visible(f, col, row, s / 2, s / 2);
	}

	private int visible(Face f, int col, int row, int i, int j) {
		boolean overlay = f.y() < 16 ? hat : !skin.legacy();
		if (overlay) {
			int c = skin.at((f.ox() + col) * s + i, (f.oy() + row) * s + j);
			if (c >>> 24 >= 128) {
				return c | 0xFF000000;
			}
		}
		// Minecraft draws the first layer fully opaque, whatever its alpha says
		return skin.at((f.x() + col) * s + i, (f.y() + row) * s + j) | 0xFF000000;
	}

	/**
	 * Old 64x32 skins often filled the hat area with a solid colour by accident; Minecraft
	 * ignores it unless some of it is see-through, and so does this.
	 */
	private static boolean hatIsReal(SkinImage skin) {
		int s = skin.scale();
		for (int y = 0; y < 16 * s; y++) {
			for (int x = 32 * s; x < 64 * s; x++) {
				if (skin.at(x, y) >>> 24 < 128) {
					return true;
				}
			}
		}
		return false;
	}

	// --- colour groups --------------------------------------------------------------------

	private static float[] pick(Tally t, float[] fallback) {
		List<Cluster> clusters = t.clusters();
		return clusters.isEmpty() ? fallback : clusters.get(0).lit();
	}

	/**
	 * How different two colours look as materials. Shading changes lightness far more than hue,
	 * so a change of hue or chroma weighs three times as much as one of lightness.
	 */
	static float apart(float[] x, float[] y) {
		float dl = (x[0] - y[0]) * 0.6f, da = (x[1] - y[1]) * 2f, db = (x[2] - y[2]) * 2f;
		return (float) Math.sqrt(dl * dl + da * da + db * db);
	}

	private static boolean differs(float[] x, float[] y) {
		return apart(x, y) >= SAME;
	}

	private static float[] clamp(float[] lab, float min, float max) {
		return lab[0] < min || lab[0] > max ? Oklab.withLightness(lab, Math.max(min, Math.min(max, lab[0]))) : lab;
	}

	/** Colours and how much of each was seen. */
	private static final class Tally {
		private final Map<Integer, Float> weights = new HashMap<>();

		void add(int argb, float weight) {
			weights.merge(argb & 0xFFFFFF, weight, Float::sum);
		}

		float weightNear(float[] lab) {
			float sum = 0;
			for (Map.Entry<Integer, Float> e : weights.entrySet()) {
				if (apart(Oklab.of(e.getKey()), lab) < SAME) {
					sum += e.getValue();
				}
			}
			return sum;
		}

		/**
		 * The same tally minus everything near one colour, unless that would leave less than
		 * {@code keep} of it (then that colour is what there mostly is, and it stays).
		 */
		Tally without(float[] lab, float keep) {
			Tally out = new Tally();
			float total = 0;
			for (Map.Entry<Integer, Float> e : weights.entrySet()) {
				total += e.getValue();
				if (apart(Oklab.of(e.getKey()), lab) >= SAME) {
					out.weights.put(e.getKey(), e.getValue());
				}
			}
			float left = 0;
			for (float w : out.weights.values()) {
				left += w;
			}
			return left >= total * keep ? out : this;
		}

		/** Groups shades of the same colour together, heaviest group first. */
		List<Cluster> clusters() {
			List<Map.Entry<Integer, Float>> colours = new ArrayList<>(weights.entrySet());
			colours.sort(Map.Entry.<Integer, Float>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()));
			List<Cluster> out = new ArrayList<>();
			for (Map.Entry<Integer, Float> e : colours) {
				float[] lab = Oklab.of(e.getKey());
				Cluster home = null;
				float nearest = SAME;
				for (Cluster c : out) {
					float d = apart(c.seed, lab);
					if (d < nearest) {
						home = c;
						nearest = d;
					}
				}
				if (home == null) {
					home = new Cluster(lab);
					out.add(home);
				}
				home.add(lab, e.getValue());
			}
			out.sort(Comparator.comparingDouble((Cluster c) -> -c.weight));
			return out;
		}
	}

	/** One colour in its lit and shaded versions. */
	private static final class Cluster {
		final float[] seed;
		final List<float[]> members = new ArrayList<>();
		final List<Float> memberWeights = new ArrayList<>();
		float weight;

		Cluster(float[] seed) {
			this.seed = seed;
		}

		void add(float[] lab, float w) {
			members.add(lab);
			memberWeights.add(w);
			weight += w;
		}

		/** The lighter half: the colour as it looks where light falls on it. */
		float[] lit() {
			return half(true);
		}

		/** The darker half, for eyes, which are drawn as the darkest part of a face. */
		float[] dark() {
			return half(false);
		}

		private float[] half(boolean light) {
			Integer[] order = new Integer[members.size()];
			for (int i = 0; i < order.length; i++) {
				order[i] = i;
			}
			java.util.Arrays.sort(order, Comparator.comparingDouble(i -> light ? -members.get(i)[0] : members.get(i)[0]));
			float taken = 0;
			float[] sum = new float[3];
			for (int i : order) {
				float w = Math.min(memberWeights.get(i), weight / 2 - taken);
				if (w <= 0) {
					break;
				}
				float[] m = members.get(i);
				sum[0] += m[0] * w;
				sum[1] += m[1] * w;
				sum[2] += m[2] * w;
				taken += w;
			}
			return new float[] {sum[0] / taken, sum[1] / taken, sum[2] / taken};
		}
	}
}
