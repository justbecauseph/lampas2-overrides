package lampas2overrides.client.heavycrossbow;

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
 * Applies the WeaponMaster back-slot heavy crossbow normalization mixin only to the audited
 * {@code weaponmaster_ydm} release ({@code weaponmaster_ydm-fabric-26.2-4.4.4.jar}, which declares
 * {@code "version": "4.4.3"} in its {@code fabric.mod.json}). Any other installed version is left
 * unchanged and named in a WARN, and an absent mod is silent.
 */
public final class HeavyCrossbowMixinPlugin implements IMixinConfigPlugin {

	static final String MOD_ID = "weaponmaster_ydm";
	static final String AUDITED_VERSION = "4.4.3";

	private static final Logger LOGGER = LoggerFactory.getLogger(Lampas2Overrides.MOD_ID + "/heavy-crossbow");

	private boolean apply;

	@Override
	public void onLoad(String mixinPackage) {
		Optional<ModContainer> container = FabricLoader.getInstance().getModContainer(MOD_ID);
		if (container.isEmpty()) {
			return;
		}
		String installed = container.get().getMetadata().getVersion().getFriendlyString();
		if (AUDITED_VERSION.equals(installed)) {
			apply = true;
			LOGGER.info("Enabled the WeaponMaster {} heavy crossbow back-slot normalization", AUDITED_VERSION);
		} else {
			LOGGER.warn("WeaponMaster {} is installed but is not the audited {} release; "
				+ "the heavy crossbow back-slot normalization is not applied", installed, AUDITED_VERSION);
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
