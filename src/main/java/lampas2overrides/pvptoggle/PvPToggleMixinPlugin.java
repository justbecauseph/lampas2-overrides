package lampas2overrides.pvptoggle;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import lampas2overrides.Lampas2Overrides;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

/**
 * Applies the PvP Toggle tameable-protection guard whenever PvP Toggle is installed (any version; audited on
 * {@code 1.6.1+26.2}). Logs INFO on the audited version, WARN on any other version, and stays silent when absent.
 * Must not load Minecraft or PvP Toggle classes.
 */
public final class PvPToggleMixinPlugin implements IMixinConfigPlugin {

	static final String MOD_ID = "pvptoggle";
	static final String AUDITED_VERSION = "1.6.1+26.2";

	private static final Logger LOGGER = LoggerFactory.getLogger(Lampas2Overrides.MOD_ID + "/pvptoggle");

	private boolean apply;

	@Override
	public void onLoad(String mixinPackage) {
		Optional<ModContainer> container = FabricLoader.getInstance().getModContainer(MOD_ID);
		if (container.isEmpty()) {
			return;
		}
		apply = true;
		String installed = container.get().getMetadata().getVersion().getFriendlyString();
		if (AUDITED_VERSION.equals(installed)) {
			LOGGER.info(
				"Enabled the PvP Toggle {} tameable-protection guard: hostile and mob-owned OwnableEntity mobs are not treated as player tameables",
				AUDITED_VERSION);
		} else {
			LOGGER.warn(
				"PvP Toggle {} is installed (audited on {}); applying the tameable-protection guard",
				installed, AUDITED_VERSION);
		}
	}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		return apply;
	}

	@Override
	public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
	}

	@Override
	public List<String> getMixins() {
		return null;
	}

	@Override
	public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}

	@Override
	public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}
}
