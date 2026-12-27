package lampas2overrides.raidbossbar.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import lampas2overrides.raidbossbar.BossBarProgressSanitizer;
import net.minecraft.server.level.ServerBossEvent;

/**
 * Prevents non-finite progress values (such as {@code 0.0F / 0.0F = Float.NaN} from {@code Raid#updateBossbar} or
 * Lithium's {@code RaidMixin#onTick} when {@code totalHealth == 0.0F}) from being stored in {@link ServerBossEvent}
 * or broadcast to clients.
 */
@Mixin(ServerBossEvent.class)
public abstract class ServerBossEventMixin {

	@ModifyVariable(method = "setProgress(F)V", at = @At("HEAD"), argsOnly = true)
	private float lampas2$sanitizeProgress(float progress) {
		return BossBarProgressSanitizer.sanitizeProgress(progress);
	}
}
