package lampas2overrides.client.clientprojectiles.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import lampas2overrides.client.clientprojectiles.ClientProjectilesIdAllocator;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;

/**
 * Client Projectiles 1.1.2+26.2 constructs every client-side projectile on {@link ClientLevel} and wraps it in
 * {@code ProjectileFactory$ProjectileBuilder} without calling {@code Entity#setId(int)}. In Minecraft 26.2,
 * {@code Level#getNextEntityId()} returns {@code 0} on {@code ClientLevel} and {@code Entity#getId()} throws
 * {@code IllegalStateException("Tried to access entity ID before ID assignment")} as soon as
 * {@code EventBuffer#addEntity} or {@code ClientLevel#addEntity} reads the ID. Assigning a unique negative client-only
 * ID at the tail of {@code ProjectileBuilder.<init>} covers every client projectile type before configuration or spawn.
 */
@Mixin(targets = "walksy.clientprojectiles.factory.ProjectileFactory$ProjectileBuilder", remap = false)
abstract class ProjectileBuilderIdMixin {

	@Inject(
		method = "<init>(Lnet/minecraft/world/entity/projectile/Projectile;Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/world/item/ItemStack;)V",
		at = @At("TAIL")
	)
	private void lampas2$assignClientEntityId(Projectile entity, ClientLevel world, ItemStack stack, CallbackInfo ci) {
		if (entity != null && world != null) {
			entity.setId(ClientProjectilesIdAllocator.allocate(id -> world.getEntity(id) != null));
		}
	}
}
