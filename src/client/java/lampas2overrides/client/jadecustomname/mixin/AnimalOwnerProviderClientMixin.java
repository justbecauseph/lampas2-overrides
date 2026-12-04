package lampas2overrides.client.jadecustomname.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import lampas2overrides.client.jadecustomname.JadeCustomNameResolver;

/**
 * Replaces the owner name in Jade's {@code jade.owner} line with the owner's synced tab-list name.
 *
 * <p>Jade 26.2.11 resolves a tamed animal's owner on the client first ({@code ClientProxy.lookupPlayerName}) and
 * asks the server only when that fails. The client lookup yields the bare profile name as a literal, so the owner's
 * Custom Name and lampas-addons decorations are lost whenever the client already knows the name. This swaps that
 * literal for the owner's {@code PlayerInfo} tab-list name when the owner is online; a name the server already
 * decorated matches no profile name and is left alone.
 */
@Mixin(
	targets = "snownee.jade.addon.vanilla.AnimalOwnerProvider$Client",
	remap = false
)
public abstract class AnimalOwnerProviderClientMixin {

	@ModifyArg(
		method = "appendTooltip(Lsnownee/jade/api/ITooltip;Lsnownee/jade/api/EntityAccessor;Lsnownee/jade/api/config/IPluginConfig;)V",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"
		),
		index = 1
	)
	private Object[] lampas2$useCustomOwnerName(Object[] args) {
		return JadeCustomNameResolver.resolveOwnerArgs(args);
	}
}
