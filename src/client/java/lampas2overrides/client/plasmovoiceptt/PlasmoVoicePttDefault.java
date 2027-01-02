package lampas2overrides.client.plasmovoiceptt;

/**
 * Default keycode mapping for Plasmo Voice's {@code key.plasmovoice.proximity.ptt} hotkey.
 * <p>
 * Upstream registers Push-to-Talk with {@code GLFW_KEY_LEFT_ALT} ({@value #UPSTREAM_LEFT_ALT}), which collides with
 * Spell Engine's {@code Alt+1..9} spell hotbar modifier. Remapping the constructor default to {@code GLFW_KEY_V}
 * ({@value #DEFAULT_KEY_V}) separates the two on fresh and upgraded installs without touching any explicit user
 * override loaded afterward from {@code config/plasmovoice/client.toml}.
 */
public final class PlasmoVoicePttDefault {

	public static final int UPSTREAM_LEFT_ALT = 342;
	public static final int DEFAULT_KEY_V = 86;

	private PlasmoVoicePttDefault() {
	}

	public static int resolveDefaultKeyCode(int originalKeyCode) {
		return originalKeyCode == UPSTREAM_LEFT_ALT ? DEFAULT_KEY_V : originalKeyCode;
	}
}
