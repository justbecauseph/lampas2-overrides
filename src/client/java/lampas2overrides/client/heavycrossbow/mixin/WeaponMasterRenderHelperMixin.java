package lampas2overrides.client.heavycrossbow.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import lampas2overrides.client.heavycrossbow.HeavyCrossbowBackSlot;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Normalizes back-slot scale and pivot translation for {@code archers:*heavy_crossbow} items inside
 * WeaponMaster's {@code RenderHelper#renderCrossbowItem}, which already wraps the call in
 * {@code PoseStack#pushPose}/{@code popPose}.
 */
@Mixin(targets = "yourdailymodder.weaponmaster.itemlayers.RenderHelper", remap = false)
public abstract class WeaponMasterRenderHelperMixin {

	@Inject(
		method = "renderCrossbowItem(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/world/item/ItemDisplayContext;)V",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"
		)
	)
	private static void lampas2$normalizeHeavyCrossbowBackSlot(
		int slot,
		LivingEntity entity,
		ItemStack stack,
		PoseStack poseStack,
		SubmitNodeCollector submitNodeCollector,
		int packedLight,
		ItemDisplayContext displayContext,
		CallbackInfo ci
	) {
		if (HeavyCrossbowBackSlot.isHeavyCrossbow(stack)) {
			HeavyCrossbowBackSlot.applyBackSlotNormalization(poseStack);
		}
	}
}
