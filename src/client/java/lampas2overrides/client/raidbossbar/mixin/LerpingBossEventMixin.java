package lampas2overrides.client.raidbossbar.mixin;

import java.util.UUID;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import lampas2overrides.raidbossbar.BossBarProgressSanitizer;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.BossEvent;

/**
 * Defense-in-depth client guard on {@link LerpingBossEvent}: vanilla's {@code Mth.lerp(alpha, progress, targetPercent)}
 * propagates {@link Float#NaN} permanently across every subsequent {@code setProgress} call, leaving the boss bar
 * stuck at width 0 until removed and re-added. Sanitizing on construction, update, and read keeps the bar recoverable
 * even if an unpatched server sends a non-finite progress value.
 */
@Mixin(LerpingBossEvent.class)
public abstract class LerpingBossEventMixin extends BossEvent {

	@Shadow
	protected float targetPercent;

	protected LerpingBossEventMixin(UUID id, Component name, BossBarColor color, BossBarOverlay overlay) {
		super(id, name, color, overlay);
	}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void lampas2$sanitizeInitialProgress(CallbackInfo ci) {
		this.progress = BossBarProgressSanitizer.sanitizeProgress(this.progress);
		this.targetPercent = BossBarProgressSanitizer.sanitizeProgress(this.targetPercent);
	}

	@ModifyVariable(method = "setProgress(F)V", at = @At("HEAD"), argsOnly = true)
	private float lampas2$sanitizeIncomingProgress(float progress) {
		return BossBarProgressSanitizer.sanitizeProgress(progress);
	}

	@Inject(method = "setProgress(F)V", at = @At("HEAD"))
	private void lampas2$recoverNonFiniteStateBeforeSet(float progress, CallbackInfo ci) {
		if (!Float.isFinite(this.progress)) {
			this.progress = 0.0F;
		}
		if (!Float.isFinite(this.targetPercent)) {
			this.targetPercent = 0.0F;
		}
	}

	@Inject(method = "getProgress()F", at = @At("HEAD"))
	private void lampas2$recoverNonFiniteStateBeforeRead(CallbackInfoReturnable<Float> cir) {
		if (!Float.isFinite(this.progress)) {
			this.progress = 0.0F;
		}
		if (!Float.isFinite(this.targetPercent)) {
			this.targetPercent = 0.0F;
		}
	}
}
