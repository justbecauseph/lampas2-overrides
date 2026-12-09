package lampas2overrides.knockoutglide;

import net.blay09.mods.hardcorerevival.api.HardcoreRevivalAPI;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Server-side GameTest running with the real Hardcore Revival and Balm jars: a gliding player knocked out through Hardcore
 * Revival's API stops gliding on their next tick and cannot take off again until revived.
 */
public final class KnockoutGlideGameTests {

	@GameTest(maxTicks = 5)
	public void knockedOutPlayerStopsGlidingAndCannotTakeOff(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
		player.setPos(player.getX(), player.getY() + 40.0, player.getZ());
		player.setOnGround(false);

		helper.assertTrue(player.tryToStartFallFlying(), "an airborne player wearing an elytra must take off");
		player.doTick();
		helper.assertTrue(player.isFallFlying(), "a conscious player must still be gliding after a tick");

		HardcoreRevivalAPI.knockout(player, player.damageSources().generic());
		helper.assertTrue(HardcoreRevivalAPI.isKnockedOut(player), "Hardcore Revival must report the player knocked out");
		helper.assertTrue(KnockoutGlide.isActive(), "the Hardcore Revival knockout lookup must resolve");
		player.doTick();
		helper.assertFalse(player.isFallFlying(), "a knocked-out player must stop gliding on their next tick");
		helper.assertFalse(player.onGround(), "the player must still be airborne, so only the knockout stopped the glide");
		helper.assertFalse(player.tryToStartFallFlying(), "a knocked-out player must not take off");

		HardcoreRevivalAPI.wakeup(player, true);
		helper.assertFalse(HardcoreRevivalAPI.isKnockedOut(player), "Hardcore Revival must report the player revived");
		helper.assertTrue(player.tryToStartFallFlying(), "a revived player must be able to take off again");
		helper.succeed();
	}
}
