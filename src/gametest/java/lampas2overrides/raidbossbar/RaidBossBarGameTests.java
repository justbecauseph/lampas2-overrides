package lampas2overrides.raidbossbar;

import java.lang.reflect.Field;
import java.util.UUID;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.raid.Raid;

/**
 * Server GameTests for {@code RaidBossBarMixin} and {@code ServerBossEventMixin}.
 */
public final class RaidBossBarGameTests {

	@GameTest(maxTicks = 1)
	public void serverBossEventSanitizesNonFiniteProgress(GameTestHelper helper) {
		ServerBossEvent event = new ServerBossEvent(
			UUID.randomUUID(),
			Component.literal("Raid"),
			BossEvent.BossBarColor.RED,
			BossEvent.BossBarOverlay.NOTCHED_10
		);
		event.setProgress(0.5F);
		helper.assertValueEqual(event.getProgress(), 0.5F, "initial finite progress");

		event.setProgress(Float.NaN);
		helper.assertTrue(Float.isFinite(event.getProgress()), "ServerBossEvent stored NaN progress");
		helper.assertValueEqual(event.getProgress(), 0.0F, "NaN progress should sanitize to 0");

		event.setProgress(Float.POSITIVE_INFINITY);
		helper.assertValueEqual(event.getProgress(), 0.0F, "+Inf progress should sanitize to 0");

		event.setProgress(0.75F);
		helper.assertValueEqual(event.getProgress(), 0.75F, "recovery to finite progress failed");
		helper.succeed();
	}

	@GameTest(maxTicks = 1)
	public void raidSyncsScaledRaiderHealthAndNeverProducesNaNOnRemoval(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos center = helper.absolutePos(new BlockPos(2, 2, 2));
		PoiManager poiManager = level.getPoiManager();
		var homePoi = level.registryAccess()
			.lookupOrThrow(net.minecraft.core.registries.Registries.POINT_OF_INTEREST_TYPE)
			.getOrThrow(PoiTypes.HOME);
		poiManager.add(center, homePoi);
		poiManager.take(holder -> holder.is(PoiTypes.HOME), (holder, pos) -> pos.equals(center), center, 1);

		Raid raid = new Raid(center, Difficulty.HARD);
		Pillager pillager = EntityTypes.PILLAGER.create(level, EntitySpawnReason.EVENT);
		helper.assertTrue(pillager != null, "failed to create Pillager");

		try {
			pillager.setPos(center.getX() + 0.5, center.getY(), center.getZ() + 0.5);
			level.addFreshEntity(pillager);
			// Join with base health (24.0F), as vanilla Raid#joinRaid does before LevelledMobs END_SERVER_TICK scaling.
			raid.joinRaid(level, 1, pillager, null, true);
			float baseTotal = raid.getTotalHealth();
			helper.assertTrue(baseTotal > 0.0F, "expected positive base totalHealth");

			// Simulate LevelledMobs raising max_health and health after joinRaid.
			AttributeInstance maxHealth = pillager.getAttribute(Attributes.MAX_HEALTH);
			helper.assertTrue(maxHealth != null, "missing MAX_HEALTH attribute");
			maxHealth.addPermanentModifier(new AttributeModifier(
				Identifier.fromNamespaceAndPath("lampas_gametest", "raid_health_scale"),
				46.0,
				AttributeModifier.Operation.ADD_VALUE
			));
			pillager.setHealth(pillager.getMaxHealth());
			float scaledHealth = pillager.getHealth();
			helper.assertTrue(scaledHealth > baseTotal, "scaled health did not exceed base totalHealth");

			// Raid#tick HEAD must sync totalHealth up to scaled living health before bar update.
			raid.tick(level);
			helper.assertFalse(raid.isStopped(), "raid unexpectedly stopped inside village");
			helper.assertValueEqual(raid.getTotalHealth(), scaledHealth, "raid totalHealth did not sync to scaled health");

			// Removing the only raider with removeFromTotalHealth=true drives totalHealth to 0 and calls updateBossbar
			// (0.0F / 0.0F = NaN in vanilla); ServerBossEventMixin must sanitize that to 0.0F, never NaN.
			raid.removeFromRaid(level, pillager, true);
			helper.assertValueEqual(raid.getTotalHealth(), 0.0F, "totalHealth should clamp at 0.0F");

			ServerBossEvent raidEvent = readRaidEvent(raid);
			helper.assertTrue(Float.isFinite(raidEvent.getProgress()), "raid boss bar stored NaN after final removal");
			helper.assertValueEqual(raidEvent.getProgress(), 0.0F, "raid boss bar progress after final removal");
		} finally {
			pillager.discard();
			raid.stop();
			poiManager.remove(center);
		}
		helper.succeed();
	}

	private static ServerBossEvent readRaidEvent(Raid raid) {
		try {
			Field field = Raid.class.getDeclaredField("raidEvent");
			field.setAccessible(true);
			return (ServerBossEvent) field.get(raid);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError("Could not inspect Raid#raidEvent", e);
		}
	}
}
