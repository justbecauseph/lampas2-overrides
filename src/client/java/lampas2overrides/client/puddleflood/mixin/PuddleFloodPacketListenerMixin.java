package lampas2overrides.client.puddleflood.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.bawnorton.mixinsquared.TargetHandler;

import lampas2overrides.client.puddleflood.PuddleFloodBlockUpdateGuard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;

/**
 * Prevents Puddles &amp; Floods 1.1.6's {@code ClientPacketListenerMixin#suppressPuddleRemoval} from dereferencing
 * {@code Minecraft.getInstance().level} off the client main thread or while {@code level} is {@code null}.
 * <p>
 * Upstream injects at {@code @At("HEAD")} of {@code ClientPacketListener#handleBlockUpdate} — before vanilla calls
 * {@code PacketUtils.ensureRunningOnSameThread} — so on Netty IO threads during login (before {@code handleLogin} sets
 * {@code Minecraft.level}) any air-block update throws {@code NullPointerException} and drops the connection, and during
 * normal play air-block updates read {@code ClientLevel} off-thread. Cancelling only the merged handler lets vanilla
 * proceed to {@code ensureRunningOnSameThread}, which schedules the packet onto the render thread where
 * {@code suppressPuddleRemoval} runs normally once {@code level} is present.
 * <p>
 * Priority 1500 applies this after Puddles &amp; Floods' default-1000 mixin has merged its handler.
 */
@Mixin(value = ClientPacketListener.class, priority = 1500, remap = false)
public abstract class PuddleFloodPacketListenerMixin {

	@TargetHandler(
		mixin = "pigcart.puddleflood.mixin.client.ClientPacketListenerMixin",
		name = "suppressPuddleRemoval",
		prefix = "handler"
	)
	@Inject(method = "@MixinSquared:Handler", at = @At("HEAD"), cancellable = true)
	private void lampas2$skipOffThreadOrNullLevel(
			ClientboundBlockUpdatePacket packet,
			CallbackInfo originalCi,
			CallbackInfo ci) {
		Minecraft minecraft = Minecraft.getInstance();
		if (!PuddleFloodBlockUpdateGuard.shouldRun(
				minecraft != null,
				minecraft != null && minecraft.isSameThread(),
				minecraft != null && minecraft.level != null)) {
			ci.cancel();
		}
	}
}
