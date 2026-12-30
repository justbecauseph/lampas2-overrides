package lampas2overrides.cluttered;

import java.util.List;
import java.util.Set;

import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Applies safety and lifecycle fixes for Cluttered (Unofficial Fabric Port) whenever the {@code cluttered} mod is
 * installed:
 *
 * <ul>
 *   <li>Guards {@code HandDrillItem#useOn} with standard build/interact permission checks and refuses unbreakable
 *       blocks, doors, double chests, active pistons, and non-Cluttered block entities when rotating.</li>
 *   <li>Persists {@code ChairEntity#CHAIR_POS}, stops {@code ChairEntity#clearChair} from mutating {@code (0, 0, 0)}
 *       on clients or distant positions, and discards orphaned or unseated chairs on server tick.</li>
 *   <li>Self-heals stale {@code OCCUPIED=true} state on {@code ChairBlock} and {@code MultiblockChair} when no live
 *       occupied {@code ChairEntity} is present.</li>
 * </ul>
 *
 * <p>The gate is not version-bound so upgrades do not reopen the hand-drill or chair bugs; versions other than
 * {@link #AUDITED_VERSION} log a warning.
 */
public final class ClutteredMixinPlugin implements IMixinConfigPlugin {

	static final String MOD_ID = "cluttered";
	/** The release whose bytecode was inspected and whose descriptors the contract tests pin. */
	static final String AUDITED_VERSION = "3.0.3-26.2.x-0.1.2-fabric-unofficial";
	private static final Logger LOGGER = LoggerFactory.getLogger("lampas2-overrides/cluttered");

	private boolean apply;

	@Override
	public void onLoad(String mixinPackage) {
		apply = FabricLoader.getInstance()
			.getModContainer(MOD_ID)
			.map(container -> {
				String version = container.getMetadata().getVersion().getFriendlyString();
				if (isAudited(version)) {
					LOGGER.info("Enabled Cluttered {} fixes (HandDrillItem permission/block guard, ChairEntity persistence "
						+ "and orphan cleanup, ChairBlock stale-occupied self-heal)", version);
				} else {
					LOGGER.warn("Cluttered {} is not the audited {} artifact; Cluttered fixes are applied, but their "
						+ "bytecode contract has not been inspected for this version", version, AUDITED_VERSION);
				}
				return true;
			})
			.orElse(false);
	}

	/** Whether {@code version} is the inspected release. Exact match only. */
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
