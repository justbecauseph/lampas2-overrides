package lampas2overrides.client.leawindeating;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;

/**
 * Determines whether a player is currently consuming an edible or drinkable item.
 * <p>
 * Leawind's Third Person {@code 3.0.3-beta+fabric-26.2}'s {@code Bridge#isEating(LocalPlayer)} checks only
 * {@code DataComponents.FOOD != null}, which misses drinkables and custom consumables that carry
 * {@code DataComponents.CONSUMABLE} without {@code DataComponents.FOOD} (potions, milk buckets, ominous bottles,
 * custom elixirs) as well as items declaring {@code ItemUseAnimation.EAT} or {@code ItemUseAnimation.DRINK}.
 */
public final class LeawindConsumableCheck {

	private LeawindConsumableCheck() {
	}

	public static boolean isConsuming(LocalPlayer player) {
		if (player == null) {
			return false;
		}
		return isConsuming(player.isUsingItem(), player.getUseItem());
	}

	public static boolean isConsuming(boolean usingItem, ItemStack useItem) {
		if (!usingItem) {
			return false;
		}
		return isConsumable(useItem);
	}

	public static boolean isConsumable(ItemStack stack) {
		if (stack == null || stack.isEmpty()) {
			return false;
		}
		return isConsumable(
			stack.get(DataComponents.FOOD) != null,
			stack.get(DataComponents.CONSUMABLE) != null,
			stack.getUseAnimation()
		);
	}

	public static boolean isConsumable(boolean hasFood, boolean hasConsumable, ItemUseAnimation useAnimation) {
		return hasFood
			|| hasConsumable
			|| useAnimation == ItemUseAnimation.EAT
			|| useAnimation == ItemUseAnimation.DRINK;
	}
}
