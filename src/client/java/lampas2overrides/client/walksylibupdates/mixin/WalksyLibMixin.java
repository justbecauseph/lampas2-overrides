package lampas2overrides.client.walksylibupdates.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

/**
 * Keeps WalksyLib's update check off whatever its "Notify For New Updates" option says, without changing the option.
 *
 * <p>WalksyLib stores that option in a per-user file outside the instance ({@code %APPDATA%\WalksyLib\walksylib.json} on
 * Windows) and imports the pack's {@code config/WalksyLib/walksylib.json} only when that file has no Appearance section,
 * so the pack cannot set it. When the option is on, {@code WalksyLib#applyUpdateChecks} starts a Modrinth request for
 * WalksyLib and every Walksy mod, shows a toast for each newer release and offers to download it into {@code mods/}.
 *
 * <p>Only the read inside {@code applyUpdateChecks} is replaced, which sends it down WalksyLib's own "off" branch,
 * {@code ModUpdates#stopChecking}, and also skips the startup changelog request. {@code AppearanceConfig#checksForUpdates}
 * itself is left alone: it is also the option's getter, which WalksyLib's screen shows and its serializer writes back to
 * the per-user file on every save, so changing it would turn the option off in the player's other instances too.
 */
@Mixin(targets = "main.walksy.lib.core.WalksyLib", remap = false)
public class WalksyLibMixin {

	@ModifyExpressionValue(method = "applyUpdateChecks()V",
		at = @At(value = "INVOKE", target = "Lmain/walksy/lib/core/config/internal/AppearanceConfig;checksForUpdates()Z"))
	private boolean lampas2$neverCheckForUpdates(boolean configured) {
		return false;
	}
}
