package lampas2overrides.raidbossbar;

import net.minecraft.util.Mth;

/**
 * Sanitizes boss bar progress and raid total-health values so {@code 0.0F / 0.0F} ({@link Float#NaN}) or negative
 * totals can never poison a server {@code ServerBossEvent} or client {@code LerpingBossEvent}.
 */
public final class BossBarProgressSanitizer {

	private BossBarProgressSanitizer() {
	}

	/** Maps non-finite values to {@code 0.0F} and clamps finite values into {@code [0.0F, 1.0F]}. */
	public static float sanitizeProgress(float progress) {
		if (!Float.isFinite(progress)) {
			return 0.0F;
		}
		float clamped = Mth.clamp(progress, 0.0F, 1.0F);
		return clamped == 0.0F ? 0.0F : clamped;
	}

	/** Maps non-finite or non-positive totals to {@code 0.0F}. */
	public static float sanitizeTotalHealth(float totalHealth) {
		if (!Float.isFinite(totalHealth) || totalHealth <= 0.0F) {
			return 0.0F;
		}
		return totalHealth;
	}
}
