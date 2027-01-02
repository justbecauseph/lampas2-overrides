package lampas2overrides.client.plasmovoiceptt;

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

/**
 * Applies the Plasmo Voice default Push-to-Talk keybind override whenever {@code plasmovoice} is installed.
 * The audited artifact is {@value #AUDITED_VERSION}; other versions still apply the fix and log a warning so an
 * upgrade is surfaced, while an absent mod is silent.
 */
public final class PlasmoVoicePttMixinPlugin implements IMixinConfigPlugin {

	static final String MOD_ID = "plasmovoice";
	static final String AUDITED_VERSION = "2.2.2";

	private static final Logger LOGGER = LoggerFactory.getLogger(Lampas2Overrides.MOD_ID + "/plasmovoice-ptt");

	private boolean apply;

	@Override
	public void onLoad(String mixinPackage) {
		resolve(FabricLoader.getInstance().getModContainer(MOD_ID)
			.map(container -> container.getMetadata().getVersion().getFriendlyString()));
	}

	boolean resolve(Optional<String> installedVersion) {
		if (installedVersion.isEmpty()) {
			apply = false;
			return false;
		}
		apply = true;
		String installed = installedVersion.get();
		LOGGER.info("Enabled the Plasmo Voice {} default Push-to-Talk keybind override (Left Alt -> V)", installed);
		if (!AUDITED_VERSION.equals(installed)) {
			LOGGER.warn("Plasmo Voice {} is installed but is not the audited {} release; "
				+ "the default Push-to-Talk keybind override stays enabled", installed, AUDITED_VERSION);
		}
		return true;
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
