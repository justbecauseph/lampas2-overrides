package lampas2overrides.client.amecskeyname;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AmecsKeyNameGuardTest {

	@Test
	void allowsWidthMeasurementOnlyWithFontOnRenderThread() {
		assertTrue(AmecsKeyNameGuard.canMeasureWidth(true, true));
	}

	@Test
	void skipsWidthMeasurementWhenFontIsNullOrOffRenderThread() {
		assertFalse(AmecsKeyNameGuard.canMeasureWidth(false, false));
		assertFalse(AmecsKeyNameGuard.canMeasureWidth(false, true));
		assertFalse(AmecsKeyNameGuard.canMeasureWidth(true, false));
	}
}
