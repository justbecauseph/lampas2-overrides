package lampas2overrides.client.boatmask;

import java.util.List;
import java.util.Set;

import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import net.fabricmc.loader.api.FabricLoader;

/** Applies the boat mask compatibility hook when EMF (any version) and an audited boat provider are present. */
public final class BoatWaterMaskMixinPlugin implements IMixinConfigPlugin {

	private static final Logger LOGGER = LoggerFactory.getLogger("Lampas2 Overrides/Boat water mask");

	private boolean apply;

	@Override
	public void onLoad(String mixinPackage) {
		FabricLoader loader = FabricLoader.getInstance();
		apply = loader.isModLoaded(BoatWaterMaskProfiles.EMF_MOD_ID)
			&& BoatWaterMaskProfiles.hasSupportedProvider(loader);
		if (apply) {
			String emfVersion = loader.getModContainer(BoatWaterMaskProfiles.EMF_MOD_ID)
				.map(container -> container.getMetadata().getVersion().getFriendlyString())
				.orElse("unknown");
			LOGGER.info("Enabled the boat water-mask fix for EMF {} (EMF is not version-gated)", emfVersion);
			if (!BoatWaterMaskProfiles.LAST_PROBED_EMF_VERSION.equals(emfVersion)) {
				LOGGER.warn("EMF {} is not {}, the last release the boat water-mask probe ran on; the fix applies "
					+ "anyway, so rerun tools/boat-water-mask-probe", emfVersion, BoatWaterMaskProfiles.LAST_PROBED_EMF_VERSION);
			}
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
