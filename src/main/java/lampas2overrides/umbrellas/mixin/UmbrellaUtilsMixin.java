package lampas2overrides.umbrellas.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import lampas2overrides.umbrellas.UmbrellaChunkGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Prevents Umbrellas {@code 1.4.4}'s {@code UmbrellaUtils} from synchronously loading unloaded or still-generating
 * chunks.
 * <p>
 * Upstream {@code UmbrellaSkylightMixin} hooks {@code Level#canSeeSky(BlockPos)} and calls
 * {@code UmbrellaUtils#isUnderUmbrella}, which scans a 5x11x5 volume (275 positions) via unguarded
 * {@code Level#getBlockEntity(BlockPos)}. Near unloaded or still-loading chunk boundaries, that forces
 * {@code Level#getChunkAt} -> {@code ServerChunkCache#getChunkBlocking} on the server thread (observed stalling the
 * server thread for 224 ms in a single window during {@code ServerPlayer#doTick} -> {@code EnchantmentHelper#tickEffects}
 * -> {@code LocationPredicate#matches} -> {@code Level#canSeeSky}). The sibling methods
 * {@code UmbrellaUtils#getShelteredHeight} (3x12x3 {@code getBlockEntity} scan) and
 * {@code UmbrellaUtils#getHeightInSmoke} (vertical {@code getBlockState} scan along one chunk column) have the same
 * unguarded chunk access pattern.
 */
@Mixin(targets = "net.pneumono.umbrellas.util.UmbrellaUtils", remap = false)
public abstract class UmbrellaUtilsMixin {

	@WrapOperation(
		method = {
			"isUnderUmbrella(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Z)Z",
			"getShelteredHeight(Lnet/minecraft/world/level/Level;III)I"
		},
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/Level;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"
		),
		remap = false
	)
	private static BlockEntity lampas2$guardUnloadedBlockEntity(
		Level level,
		BlockPos pos,
		Operation<BlockEntity> original
	) {
		if (!UmbrellaChunkGuard.isBlockPosChunkLoaded(level, pos)) {
			return null;
		}
		return original.call(level, pos);
	}

	@Inject(
		method = "getHeightInSmoke(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;IZ)I",
		at = @At("HEAD"),
		cancellable = true,
		remap = false
	)
	private static void lampas2$skipUnloadedSmokeChunk(
		Level level,
		BlockPos pos,
		int extraHeight,
		boolean elytra,
		CallbackInfoReturnable<Integer> cir
	) {
		if (!UmbrellaChunkGuard.isColumnChunkLoaded(level, pos)) {
			cir.setReturnValue(-1);
		}
	}
}
