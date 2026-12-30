package lampas2overrides.client.figurareplay;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AvatarRecorderCaptureDecisionTest {

	@Test
	void capturesImmediatelyWheneverInMemoryNbtIsPresent() {
		assertEquals(AvatarRecorder.CaptureAction.CAPTURE_NOW, AvatarRecorder.decideCapture(true, false, false));
		assertEquals(AvatarRecorder.CaptureAction.CAPTURE_NOW, AvatarRecorder.decideCapture(true, false, true));
		assertEquals(AvatarRecorder.CaptureAction.CAPTURE_NOW, AvatarRecorder.decideCapture(true, true, false));
		assertEquals(AvatarRecorder.CaptureAction.CAPTURE_NOW, AvatarRecorder.decideCapture(true, true, true));
	}

	@Test
	void waitsWhileAvatarIsStillLoadingWithoutNbt() {
		assertEquals(AvatarRecorder.CaptureAction.WAIT_FOR_LOAD, AvatarRecorder.decideCapture(false, false, false));
		assertEquals(AvatarRecorder.CaptureAction.WAIT_FOR_LOAD, AvatarRecorder.decideCapture(false, false, true));
	}

	@Test
	void reloadsLazilyWhenLoadedAvatarDroppedNbtAndLoaderExists() {
		assertEquals(AvatarRecorder.CaptureAction.RELOAD_ASYNC, AvatarRecorder.decideCapture(false, true, true));
	}

	@Test
	void skipsWhenLoadedAvatarHasNoNbtAndNoLazyLoader() {
		assertEquals(AvatarRecorder.CaptureAction.SKIP, AvatarRecorder.decideCapture(false, true, false));
	}
}
