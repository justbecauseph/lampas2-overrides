package lampas2overrides.betterendknockback.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.bawnorton.mixinsquared.TargetHandler;

import net.minecraft.world.entity.LivingEntity;

/**
 * Stops BetterEnd 26.201.6 adding the attacker's held weapon's Attack Knockback to the base knockback of every hit.
 * <p>
 * BetterEnd's {@code org.betterx.betterend.mixin.common.LivingEntityMixin#be_increaseKnockback} is a {@code @ModifyArg}
 * (priority 200) on the {@code knockback} call in {@code LivingEntity#dealDefaultKnockback}. It returns the vanilla 0.4 plus
 * the amount of the last {@code minecraft:attack_knockback} modifier on the attacker's main-hand item, which includes
 * Apotheosis affixes and gems. That value is not halved and goes around Apothic Attributes' "Max Melee Knockback" cap on
 * {@code LivingEntity#getKnockback}. It also counts a BetterEnd hammer's Attack Knockback twice, since vanilla's
 * {@code getKnockback} already reads the attribute. This handler returns the argument BetterEnd received, so the base
 * knockback is what vanilla passes and the weapon's knockback counts once, through {@code getKnockback}. BetterEnd's other
 * injections in that mixin are untouched.
 * <p>
 * Priority 1500 applies this after BetterEnd's mixin has merged its handler, which MixinSquared requires.
 */
@Mixin(value = LivingEntity.class, priority = 1500, remap = false)
public abstract class BetterEndKnockbackMixin {

	@TargetHandler(mixin = "org.betterx.betterend.mixin.common.LivingEntityMixin", name = "be_increaseKnockback", prefix = "modify")
	@Inject(method = "@MixinSquared:Handler", at = @At("HEAD"), cancellable = true)
	private void lampas2$keepBaseKnockback(double knockback, CallbackInfoReturnable<Double> cir) {
		cir.setReturnValue(knockback);
	}
}
