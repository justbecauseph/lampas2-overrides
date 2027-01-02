package lampas2overrides.client.heavycrossbow;

import java.util.Set;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * Normalizes WeaponMaster's back-slot rendering for {@code archers:*heavy_crossbow} items.
 *
 * <p>All four Archers heavy crossbows inherit {@code archers:item/base/crossbow_18.json} -&gt;
 * {@code archers:item/base/crossbow_32.json}, whose {@code thirdperson_righthand} display transform
 * uses {@code scale: [1.8, 1.8, 0.9]} (2x the X/Y scale of {@code crossbow_16.json}'s
 * {@code [0.9, 0.9, 0.9]}) with {@code translation: [2, 0.1, -3]}. WeaponMaster's
 * {@code RenderHelper#renderCrossbowItem} renders back crossbows via
 * {@code ItemDisplayContext.THIRD_PERSON_RIGHT_HAND}, making heavy crossbows sit oversized on the
 * player's back. Scaling by {@code 0.5} and compensating half of {@code ItemTransform}'s
 * {@code [2/16, 0.1/16, -3/16]} translation restores {@code crossbow_16.json} back-slot scale and
 * pivot alignment without affecting in-hand third-person rendering.
 */
public final class HeavyCrossbowBackSlot {

	static final String ARCHERS_NAMESPACE = "archers";
	static final Set<String> HEAVY_CROSSBOW_PATHS = Set.of(
		"heavy_crossbow",
		"netherite_heavy_crossbow",
		"ruby_heavy_crossbow",
		"aether_heavy_crossbow"
	);

	static final float BACK_SLOT_SCALE = 0.5f;
	static final float PIVOT_COMPENSATION_X = 0.0625f;
	static final float PIVOT_COMPENSATION_Y = 0.003125f;
	static final float PIVOT_COMPENSATION_Z = -0.09375f;

	private HeavyCrossbowBackSlot() {
	}

	public static boolean isHeavyCrossbow(ItemStack stack) {
		if (stack == null || stack.isEmpty()) {
			return false;
		}
		Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
		return isHeavyCrossbowId(id.getNamespace(), id.getPath());
	}

	public static boolean isHeavyCrossbowId(String namespace, String path) {
		return ARCHERS_NAMESPACE.equals(namespace) && HEAVY_CROSSBOW_PATHS.contains(path);
	}

	public static void applyBackSlotNormalization(PoseStack poseStack) {
		poseStack.translate(PIVOT_COMPENSATION_X, PIVOT_COMPENSATION_Y, PIVOT_COMPENSATION_Z);
		poseStack.scale(BACK_SLOT_SCALE, BACK_SLOT_SCALE, BACK_SLOT_SCALE);
	}
}
