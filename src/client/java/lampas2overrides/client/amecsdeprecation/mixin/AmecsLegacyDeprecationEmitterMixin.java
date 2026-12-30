package lampas2overrides.client.amecsdeprecation.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Suppresses the synthetic {@code RuntimeException} stack-trace spam emitted by Amecs Core Legacy API
 * {@code 1.8.3+mc26.2-pre-2}'s {@code AmecsLegacyDeprecationEmitter#invoke()}.
 * <p>
 * Upstream escalates reporting by wall-clock UTC date in its static initializer and, from 2026-08-01 onward, sets
 * {@code REPORTING_LEVEL = ERROR_MORE} with no config or system-property opt-out. Every legacy API call from mods such
 * as Xaero's World Map / Minimap ({@code xaerolib}'s {@code AmecsCompatibility#modifiersArePressed}) then instantiates
 * a {@code new RuntimeException()} and logs it at {@code ERROR} (up to 10 full stack traces per client launch) despite
 * no functional error. {@code invoke()} has no side effects beyond incrementing its report counter and logging, so
 * cancelling at {@code HEAD} removes the log noise and stack-capture overhead cleanly.
 */
@Mixin(targets = "de.siphalor.amecs.impl.AmecsLegacyDeprecationEmitter", remap = false)
public abstract class AmecsLegacyDeprecationEmitterMixin {

	@Inject(method = "invoke()V", at = @At("HEAD"), cancellable = true)
	private static void lampas2$suppressDeprecationLog(CallbackInfo ci) {
		ci.cancel();
	}
}
