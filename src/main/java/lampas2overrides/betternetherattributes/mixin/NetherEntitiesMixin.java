package lampas2overrides.betternetherattributes.mixin;

import java.util.Map;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;

/**
 * Routes BetterNether 26.201.7's {@code NetherEntities#registerEntity} through {@link FabricDefaultAttributeRegistry#register}
 * instead of BetterNether's private {@code NetherEntities.ATTRIBUTES} map.
 * <p>
 * BetterNether registers its six regular mobs via {@code FabricDefaultAttributeRegistry.register}, which inserts into
 * {@code DefaultAttributes.SUPPLIERS}. {@code betternether:naga_projectile} ({@code EntityNagaProjectile extends Mob}) instead
 * goes through {@code NetherEntities.registerEntity("naga_projectile", NAGA_PROJECTILE)}, which stores
 * {@code Mob.createMobAttributes().build()} in {@code NetherEntities.ATTRIBUTES} while {@code DefaultAttributeRegistryMixin}
 * intercepts {@code DefaultAttributes#getSupplier} at HEAD. Because {@code NetherEntities.ATTRIBUTES} sits outside
 * {@code DefaultAttributes.SUPPLIERS}, {@code FabricDefaultAttributeRegistry.MODIFY} callbacks (such as Apothic Attributes
 * and Apothic Enchanting) never run on {@code betternether:naga_projectile}, leaving it without {@code apothic_attributes:*}
 * attributes and crashing projectile-impact dodge checks when another projectile hits it.
 */
@Mixin(targets = "org.betterx.betternether.registry.NetherEntities", remap = false)
public abstract class NetherEntitiesMixin {

	@Redirect(
		method = "registerEntity(Ljava/lang/String;Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/entity/ai/attributes/AttributeSupplier;)V",
		at = @At(value = "INVOKE", target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"),
		remap = false
	)
	private static Object lampas2$registerInDefaultAttributes(Map<?, ?> attributes, Object key, Object value) {
		if (value instanceof AttributeSupplier supplier) {
			@SuppressWarnings("unchecked")
			EntityType<? extends LivingEntity> entityType = (EntityType<? extends LivingEntity>) key;
			FabricDefaultAttributeRegistry.register(entityType, supplier);
		}
		return null;
	}
}
