package lampas2overrides.raidbossbar;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class BossBarProgressSanitizerTest {

	@Test
	void sanitizesNonFiniteAndOutOfRangeProgress() {
		assertEquals(0.0F, BossBarProgressSanitizer.sanitizeProgress(Float.NaN));
		assertEquals(0.0F, BossBarProgressSanitizer.sanitizeProgress(Float.POSITIVE_INFINITY));
		assertEquals(0.0F, BossBarProgressSanitizer.sanitizeProgress(Float.NEGATIVE_INFINITY));
		assertEquals(0.0F, BossBarProgressSanitizer.sanitizeProgress(-0.5F));
		assertEquals(0.0F, BossBarProgressSanitizer.sanitizeProgress(-0.0F));
		assertEquals(0.0F, BossBarProgressSanitizer.sanitizeProgress(0.0F));
		assertEquals(0.42F, BossBarProgressSanitizer.sanitizeProgress(0.42F));
		assertEquals(1.0F, BossBarProgressSanitizer.sanitizeProgress(1.0F));
		assertEquals(1.0F, BossBarProgressSanitizer.sanitizeProgress(2.5F));
	}

	@Test
	void sanitizesTotalHealth() {
		assertEquals(0.0F, BossBarProgressSanitizer.sanitizeTotalHealth(Float.NaN));
		assertEquals(0.0F, BossBarProgressSanitizer.sanitizeTotalHealth(Float.POSITIVE_INFINITY));
		assertEquals(0.0F, BossBarProgressSanitizer.sanitizeTotalHealth(Float.NEGATIVE_INFINITY));
		assertEquals(0.0F, BossBarProgressSanitizer.sanitizeTotalHealth(-12.5F));
		assertEquals(0.0F, BossBarProgressSanitizer.sanitizeTotalHealth(-0.0F));
		assertEquals(0.0F, BossBarProgressSanitizer.sanitizeTotalHealth(0.0F));
		assertEquals(272.0F, BossBarProgressSanitizer.sanitizeTotalHealth(272.0F));
	}
}
