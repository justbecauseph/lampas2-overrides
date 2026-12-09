package lampas2overrides.knockoutglide;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

/**
 * Applies the knockout glide hook whenever Hardcore Revival is installed, at any version. The member contract
 * {@code HardcoreRevivalContractTest} checks is the inspected 26.2.0.6; other releases also activate but are not claimed as
 * inspected or tested. The hook targets vanilla {@code Player}, and {@link KnockoutGlide} names Hardcore Revival only by
 * string, so a release that moved the member disables the fix with one warning naming it.
 */
public final class HardcoreRevivalMixinPlugin implements IMixinConfigPlugin {

	private static final Logger LOGGER = LoggerFactory.getLogger("lampas2-overrides/knockoutglide");
	private boolean applies;

	@Override
	public void onLoad(String mixinPackage) {
		Optional<ModContainer> hardcoreRevival = FabricLoader.getInstance().getModContainer(KnockoutGlide.HARDCORE_REVIVAL_MOD_ID);
		if (hardcoreRevival.isEmpty()) {
			return;
		}
		applies = true;
		LOGGER.info("Enabled the Hardcore Revival {} knockout glide stop",
				hardcoreRevival.get().getMetadata().getVersion().getFriendlyString());
	}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		return applies;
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
