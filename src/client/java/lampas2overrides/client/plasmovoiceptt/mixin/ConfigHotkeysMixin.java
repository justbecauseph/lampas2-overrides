package lampas2overrides.client.plasmovoiceptt.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import lampas2overrides.client.plasmovoiceptt.PlasmoVoicePttDefault;

/**
 * Changes Plasmo Voice's default {@code key.plasmovoice.proximity.ptt} keycode in {@code ConfigHotkeys#<init>} from
 * {@code 342} ({@code GLFW_KEY_LEFT_ALT}) to {@code 86} ({@code GLFW_KEY_V}), separating Push-to-Talk from Spell
 * Engine's {@code Alt+1..9} spell hotbar modifier.
 * <p>
 * All other hotkeys (including {@code key.plasmovoice.general.mute_microphone} on {@code 77} / {@code M}) are
 * untouched, and any explicit user override loaded afterward from {@code config/plasmovoice/client.toml} via
 * {@code ConfigHotkeys#deserialize} still wins.
 */
@Mixin(targets = "su.plo.voice.client.config.hotkey.ConfigHotkeys", remap = false)
public abstract class ConfigHotkeysMixin {

	@ModifyConstant(method = "<init>()V", constant = @Constant(intValue = PlasmoVoicePttDefault.UPSTREAM_LEFT_ALT))
	private static int lampas2$defaultPttToV(int originalKeyCode) {
		return PlasmoVoicePttDefault.resolveDefaultKeyCode(originalKeyCode);
	}
}
