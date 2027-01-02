package lampas2overrides.client.leawindeating;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import net.minecraft.SharedConstants;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;

class LeawindConsumableCheckTest {

	@BeforeAll
	static void bootstrapRegistries() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		if (!BuiltInRegistries.ITEM.wrapAsHolder(Items.APPLE).areComponentsBound()) {
			BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createLookup())
				.forEach(DataComponentInitializers.PendingComponents::apply);
		}
	}

	@Test
	void foodItemsAreConsumingWhenUsed() {
		ItemStack apple = new ItemStack(Items.APPLE);
		ItemStack beef = new ItemStack(Items.COOKED_BEEF);
		ItemStack goldenApple = new ItemStack(Items.GOLDEN_APPLE);

		assertNotNull(apple.get(DataComponents.FOOD));
		assertTrue(LeawindConsumableCheck.isConsuming(true, apple));
		assertTrue(LeawindConsumableCheck.isConsuming(true, beef));
		assertTrue(LeawindConsumableCheck.isConsuming(true, goldenApple));
	}

	@Test
	void drinksAndConsumableOnlyItemsWithoutFoodAreConsumingWhenUsed() {
		ItemStack potion = new ItemStack(Items.POTION);
		assertNull(potion.get(DataComponents.FOOD), "vanilla potion should not carry DataComponents.FOOD");
		assertNotNull(potion.get(DataComponents.CONSUMABLE), "vanilla potion should carry DataComponents.CONSUMABLE");
		assertTrue(LeawindConsumableCheck.isConsuming(true, potion));

		ItemStack milkBucket = new ItemStack(Items.MILK_BUCKET);
		assertNull(milkBucket.get(DataComponents.FOOD));
		assertNotNull(milkBucket.get(DataComponents.CONSUMABLE));
		assertTrue(LeawindConsumableCheck.isConsuming(true, milkBucket));

		ItemStack ominousBottle = new ItemStack(Items.OMINOUS_BOTTLE);
		assertNull(ominousBottle.get(DataComponents.FOOD));
		assertNotNull(ominousBottle.get(DataComponents.CONSUMABLE));
		assertTrue(LeawindConsumableCheck.isConsuming(true, ominousBottle));

		ItemStack customElixir = new ItemStack(Items.GLASS_BOTTLE);
		customElixir.set(DataComponents.CONSUMABLE, Consumables.DEFAULT_DRINK);
		assertNull(customElixir.get(DataComponents.FOOD));
		assertTrue(LeawindConsumableCheck.isConsuming(true, customElixir));

		ItemStack customConsumableNoneAnim = new ItemStack(Items.STICK);
		customConsumableNoneAnim.set(DataComponents.CONSUMABLE,
			Consumable.builder().animation(ItemUseAnimation.NONE).build());
		assertNull(customConsumableNoneAnim.get(DataComponents.FOOD));
		assertTrue(LeawindConsumableCheck.isConsuming(true, customConsumableNoneAnim));
	}

	@Test
	void honeyBottleIsConsumingWhenUsed() {
		ItemStack honey = new ItemStack(Items.HONEY_BOTTLE);
		assertNotNull(honey.get(DataComponents.FOOD));
		assertNotNull(honey.get(DataComponents.CONSUMABLE));
		assertTrue(LeawindConsumableCheck.isConsuming(true, honey));
	}

	@Test
	void animationOnlyEatOrDrinkMatchesWithoutFoodOrConsumableComponents() {
		assertTrue(LeawindConsumableCheck.isConsumable(false, false, ItemUseAnimation.EAT));
		assertTrue(LeawindConsumableCheck.isConsumable(false, false, ItemUseAnimation.DRINK));
		assertFalse(LeawindConsumableCheck.isConsumable(false, false, ItemUseAnimation.BOW));
		assertFalse(LeawindConsumableCheck.isConsumable(false, false, ItemUseAnimation.BLOCK));
		assertFalse(LeawindConsumableCheck.isConsumable(false, false, ItemUseAnimation.SPYGLASS));
		assertFalse(LeawindConsumableCheck.isConsumable(false, false, ItemUseAnimation.NONE));
		assertFalse(LeawindConsumableCheck.isConsumable(false, false, null));
	}

	@Test
	void nonConsumableUsableItemsReturnFalse() {
		assertFalse(LeawindConsumableCheck.isConsuming(true, new ItemStack(Items.BOW)));
		assertFalse(LeawindConsumableCheck.isConsuming(true, new ItemStack(Items.SHIELD)));
		assertFalse(LeawindConsumableCheck.isConsuming(true, new ItemStack(Items.SPYGLASS)));
		assertFalse(LeawindConsumableCheck.isConsuming(true, new ItemStack(Items.CROSSBOW)));
		assertFalse(LeawindConsumableCheck.isConsuming(true, new ItemStack(Items.TRIDENT)));
		assertFalse(LeawindConsumableCheck.isConsuming(true, new ItemStack(Items.STICK)));
	}

	@Test
	void notUsingItemEmptyStackAndNullInputsReturnFalse() {
		assertFalse(LeawindConsumableCheck.isConsuming(false, new ItemStack(Items.APPLE)));
		assertFalse(LeawindConsumableCheck.isConsuming(false, new ItemStack(Items.POTION)));
		assertFalse(LeawindConsumableCheck.isConsuming(true, ItemStack.EMPTY));
		assertFalse(LeawindConsumableCheck.isConsumable(ItemStack.EMPTY));
		assertFalse(LeawindConsumableCheck.isConsuming(true, null));
		assertFalse(LeawindConsumableCheck.isConsumable(null));
		assertFalse(LeawindConsumableCheck.isConsuming((LocalPlayer) null));
	}
}
