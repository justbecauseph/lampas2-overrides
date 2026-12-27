package lampas2overrides.raidbossbar.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import lampas2overrides.raidbossbar.BossBarProgressSanitizer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;

/**
 * Keeps {@link Raid#totalHealth} non-negative and synchronized with living raider health when mods such as
 * LevelledMobs or Apotheosis raise raider max health after {@code Raid#addWaveMob} recorded the unbuffed base health.
 *
 * <p>Uses priority 900 so {@code lampas2$syncTotalHealth} runs at {@code Raid#tick} HEAD before Lithium's
 * {@code RaidMixin#onTick} (default priority 1000) flushes the dirty boss bar.
 */
@Mixin(value = Raid.class, priority = 900)
public abstract class RaidBossBarMixin {

	@Shadow
	private float totalHealth;

	@Shadow
	public abstract float getHealthOfLivingRaiders();

	@Shadow
	public abstract int getTotalRaidersAlive();

	@Shadow
	public abstract void updateBossbar();

	@Shadow
	public abstract boolean isStopped();

	@Shadow
	public abstract boolean isOver();

	@Inject(method = "tick(Lnet/minecraft/server/level/ServerLevel;)V", at = @At("HEAD"))
	private void lampas2$syncTotalHealth(ServerLevel level, CallbackInfo ci) {
		if (this.isStopped() || this.isOver()) {
			return;
		}
		this.totalHealth = BossBarProgressSanitizer.sanitizeTotalHealth(this.totalHealth);
		if (this.getTotalRaidersAlive() > 0) {
			float livingHealth = this.getHealthOfLivingRaiders();
			if (Float.isFinite(livingHealth) && livingHealth > this.totalHealth) {
				this.totalHealth = livingHealth;
				this.updateBossbar();
			}
		}
	}

	@Inject(
		method = "removeFromRaid(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/raid/Raider;Z)V",
		at = @At("RETURN")
	)
	private void lampas2$clampTotalHealthOnRemove(
		ServerLevel level,
		Raider raider,
		boolean removeFromTotalHealth,
		CallbackInfo ci
	) {
		this.totalHealth = BossBarProgressSanitizer.sanitizeTotalHealth(this.totalHealth);
	}
}
