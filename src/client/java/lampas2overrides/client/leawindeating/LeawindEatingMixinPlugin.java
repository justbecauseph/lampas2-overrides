package lampas2overrides.client.leawindeating;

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
 * Applies the Leawind's Third Person consumable eating-check fix whenever {@code leawind_third_person} is installed.
 * The audited artifact is {@value #AUDITED_VERSION}; other versions still apply the fix and log a warning so an upgrade
 * is surfaced, while an absent mod is silent.
 */
public final class LeawindEatingMixinPlugin implements IMixinConfigPlugin {

	static final String MOD_ID = "leawind_third_person";
	static final String AUDITED_VERSION = "3.0.3-beta+fabric-26.2";

	private static final Logger LOGGER = LoggerFactory.getLogger(Lampas2Overrides.MOD_ID + "/leawind-eating");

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
		LOGGER.info("Enabled the Leawind's Third Person {} consumable eating check fix", installed);
		if (!AUDITED_VERSION.equals(installed)) {
			LOGGER.warn("Leawind's Third Person {} is installed but is not the audited {} release; "
				+ "the consumable eating check fix stays enabled", installed, AUDITED_VERSION);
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
