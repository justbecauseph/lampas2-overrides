package lampas2overrides.pvptoggle.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import lampas2overrides.pvptoggle.PvPToggleTameableGuard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Excludes hostile {@code Enemy} mobs (such as Evoker-summoned Vexes and Invoker-summoned Surrendered) and non-player
 * mob-owned {@code OwnableEntity} instances from PvP Toggle's tameable protection and combat-flagging checks.
 */
@Mixin(targets = "vilantious.pvptoggle.PvPToggleCore", remap = false)
public abstract class PvPToggleCoreMixin {

	@Inject(
		method = "isNotValidTameable(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/server/level/ServerPlayer;)Z",
		at = @At("HEAD"),
		cancellable = true
	)
	private static void lampas2$allowHostileAndMobOwnedEntities(
		Entity entity,
		ServerPlayer attacker,
		CallbackInfoReturnable<Boolean> cir
	) {
		if (PvPToggleTameableGuard.isNotPlayerTameable(entity)) {
			cir.setReturnValue(true);
		}
	}
}
