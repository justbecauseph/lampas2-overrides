package lampas2overrides.client.chatheads.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import lampas2overrides.client.chatheads.ChatPlayerResolver;
import lampas2overrides.client.chatheads.ChattingHeadContract;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

/** Resolves custom/TAB display names before Chatting's token-based sender detector runs. */
@Mixin(targets = "org.polyfrost.chatting.chat.ChatHeads", remap = false)
public class ChatHeadsMixin {

	@Inject(
			method = ChattingHeadContract.DETECT_METHOD,
			at = @At("HEAD"),
			cancellable = true)
	private void lampas2$detectDisplayName(
			ClientPacketListener connection,
			String message,
			CallbackInfoReturnable<PlayerInfo> cir) {
		ChatPlayerResolver.Resolution result = ChatPlayerResolver.resolve(
				connection == null ? null : connection.getOnlinePlayers(),
				message);
		switch (result.type()) {
			case MATCH -> cir.setReturnValue(result.player());
			case AMBIGUOUS -> cir.setReturnValue(null);
			case NO_MATCH -> {}
		}
	}
}

