package lampas2overrides.umbrellas;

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
 * Applies the Umbrellas unloaded-chunk guard only to the audited Umbrellas {@code 1.4.4} release
 * ({@code umbrellas-1.4.4+26.2+A.jar}). Any other installed version is left unchanged and named in a WARN, and an
 * absent mod is silent. Common-side: {@code UmbrellaUtils} runs on both dedicated servers (through
 * {@code UmbrellaSkylightMixin#canSeeSky} and {@code LivingEntityMixin#tickUmbrellaMovement}) and clients (through
 * {@code ClientLevelMixin} and {@code WeatherRendererMixin}).
 */
public final class UmbrellasMixinPlugin implements IMixinConfigPlugin {

	static final String MOD_ID = "umbrellas";
	static final String AUDITED_VERSION = "1.4.4";

	private static final Logger LOGGER = LoggerFactory.getLogger(Lampas2Overrides.MOD_ID + "/umbrellas");

	private boolean apply;

	@Override
	public void onLoad(String mixinPackage) {
		Optional<ModContainer> container = FabricLoader.getInstance().getModContainer(MOD_ID);
		if (container.isEmpty()) {
			return;
		}
		String installed = container.get().getMetadata().getVersion().getFriendlyString();
		if (isAudited(installed)) {
			apply = true;
			LOGGER.info(
				"Enabled the Umbrellas {} unloaded-chunk guard: UmbrellaUtils skips unloaded chunks in isUnderUmbrella, getShelteredHeight, and getHeightInSmoke",
				AUDITED_VERSION);
		} else {
			LOGGER.warn(
				"Umbrellas {} is installed but is not the audited {} release; the unloaded-chunk guard is not applied",
				installed, AUDITED_VERSION);
		}
	}

	/** Whether {@code version} is the audited Umbrellas release. Exact match only. */
	static boolean isAudited(String version) {
		return AUDITED_VERSION.equals(version);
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
