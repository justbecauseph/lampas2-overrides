package lampas2overrides.client.amecskeyname.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;

import lampas2overrides.client.amecskeyname.AmecsKeyNameGuard;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FormattedText;

/**
 * Prevents Amecs Key Modifiers {@code 1.0.2+mc26.2-pre-2}'s {@code MixinKeyMapping#getLocalizedName} from calling
 * {@code Font#width(FormattedText)} off the render thread or when {@code Minecraft.font} is {@code null}.
 * <p>
 * Upstream injects at {@code @At("TAIL")} of {@code KeyMapping#getTranslatedKeyMessage} and always measures
 * {@code font.width(fullName) > 70} to pick a shorter modifier-prefix variation for the Controls screen. When
 * {@code SessionSearchTrees#updateCreativeTooltips} (or {@code updateRecipes}) builds search trees on
 * {@code ForkJoinPool.commonPool} and an item tooltip queries a keybind name (such as Rechiseled's
 * {@code ChiselItem}), any unbaked glyph causes {@code Font#width} to upload a font texture off-thread and throw
 * {@code IllegalStateException: Rendersystem called from wrong thread}, permanently failing the session's search tree.
 * Returning {@code 0} when off-thread ends the variation loop on the first ({@code WIDEST}) prefix without touching
 * {@code Font} or {@code RenderSystem}, while render-thread callers keep normal Controls-screen shrinking.
 * <p>
 * Priority 1500 applies this after Amecs Key Modifiers' default-1000 mixin has merged its handler.
 */
@Mixin(value = KeyMapping.class, priority = 1500, remap = false)
public abstract class AmecsKeyMappingMixin {

	@TargetHandler(
		mixin = "de.siphalor.amecs.key_modifiers.impl.mixin.MixinKeyMapping",
		name = "getLocalizedName",
		prefix = "handler"
	)
	@WrapOperation(
		method = "@MixinSquared:Handler",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/Font;width(Lnet/minecraft/network/chat/FormattedText;)I"
		)
	)
	private int lampas2$guardOffThreadFontWidth(Font instance, FormattedText text, Operation<Integer> original) {
		if (!AmecsKeyNameGuard.canMeasureWidth(instance != null, RenderSystem.isOnRenderThread())) {
			return 0;
		}
		return original.call(instance, text);
	}
}
