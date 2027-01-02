package lampas2overrides.spellrelations.mixin;

import java.util.UUID;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;

/**
 * Prevents Spell Engine's {@code EntityRelations#getRelation} from treating hostile {@link Enemy} mobs that implement
 * {@link OwnableEntity} (such as {@code Vex} and {@code Surrendered}) as absent-owner pets ({@code FRIENDLY}) after
 * their summoning Evoker/Invoker dies.
 */
@Mixin(targets = "net.spell_engine.internals.target.EntityRelations", remap = false)
public abstract class EntityRelationsMixin {

	@WrapOperation(
		method = "getRelation(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/Entity;)Lnet/spell_engine/internals/target/EntityRelation;",
		at = @At(
			value = "INVOKE",
			target = "Lnet/spell_engine/internals/target/EntityRelations;ownerUuid(Lnet/minecraft/world/entity/OwnableEntity;)Ljava/util/UUID;"
		)
	)
	private static UUID lampas2$ignoreHostileOwnableOwner(OwnableEntity ownable, Operation<UUID> original) {
		if (ownable instanceof Enemy) {
			return null;
		}
		return original.call(ownable);
	}
}
