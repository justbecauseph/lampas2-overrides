package lampas2overrides.cluttered.mixin;

import java.util.Optional;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Fixes three lifecycle defects in Cluttered's {@code ChairEntity}:
 *
 * <ol>
 *   <li>{@code clearChair()} runs on both sides while the client constructor initializes {@code CHAIR_POS} to
 *       {@code (0, 0, 0)}, mutating unrelated blocks at origin on the client. Cancels {@code clearChair()} on the
 *       client and whenever {@code CHAIR_POS} is unset or more than 4 blocks away from the entity.</li>
 *   <li>{@code CHAIR_POS} is not persisted in {@code addAdditionalSaveData}/{@code readAdditionalSaveData}, so a
 *       chunk reload or restart loses the chair position. Persists {@code lampas2_chair_x/y/z} and falls back to
 *       probing the chair block near the entity for pre-existing entities.</li>
 *   <li>{@code ChairEntity} has no {@code tick()} cleanup, leaving invisible immortal entities and permanently
 *       {@code OCCUPIED=true} chairs when a player disconnects, teleports, or breaks a chair whose seat offset falls
 *       outside the block AABB. On server ticks after the initial mount tick ({@code tickCount >= 2}), ejects any
 *       passenger if the chair block is gone, clears {@code OCCUPIED}, and discards unseated or broken chairs.</li>
 * </ol>
 */
@Mixin(
	targets = "net.redchujelly.cluttered.entity.ChairEntity",
	remap = false
)
public abstract class ChairEntityMixin extends Entity {

	@Unique
	private static final String TAG_CHAIR_X = "lampas2_chair_x";
	@Unique
	private static final String TAG_CHAIR_Y = "lampas2_chair_y";
	@Unique
	private static final String TAG_CHAIR_Z = "lampas2_chair_z";
	@Unique
	private static final double MAX_CHAIR_DIST_SQR = 16.0;

	@Shadow
	@Final
	@Mutable
	private BlockPos CHAIR_POS;

	@Shadow
	private void clearChair() {
		throw new AssertionError();
	}

	protected ChairEntityMixin(EntityType<?> entityType, Level level) {
		super(entityType, level);
	}

	@Inject(
		method = "addAdditionalSaveData(Lnet/minecraft/world/level/storage/ValueOutput;)V",
		at = @At("TAIL")
	)
	private void lampas2$saveChairPos(ValueOutput output, CallbackInfo ci) {
		if (lampas2$isPlausibleChairPos(this.CHAIR_POS)) {
			output.putInt(TAG_CHAIR_X, this.CHAIR_POS.getX());
			output.putInt(TAG_CHAIR_Y, this.CHAIR_POS.getY());
			output.putInt(TAG_CHAIR_Z, this.CHAIR_POS.getZ());
		}
	}

	@Inject(
		method = "readAdditionalSaveData(Lnet/minecraft/world/level/storage/ValueInput;)V",
		at = @At("TAIL")
	)
	private void lampas2$loadChairPos(ValueInput input, CallbackInfo ci) {
		Optional<Integer> x = input.getInt(TAG_CHAIR_X);
		Optional<Integer> y = input.getInt(TAG_CHAIR_Y);
		Optional<Integer> z = input.getInt(TAG_CHAIR_Z);
		if (x.isPresent() && y.isPresent() && z.isPresent()) {
			this.CHAIR_POS = new BlockPos(x.get(), y.get(), z.get());
			return;
		}
		if (!lampas2$isPlausibleChairPos(this.CHAIR_POS)) {
			BlockPos inferred = lampas2$inferNearbyChairPos();
			if (inferred != null) {
				this.CHAIR_POS = inferred;
			}
		}
	}

	@Inject(
		method = "clearChair()V",
		at = @At("HEAD"),
		cancellable = true
	)
	private void lampas2$guardClearChair(CallbackInfo ci) {
		if (this.level().isClientSide() || !lampas2$isPlausibleChairPos(this.CHAIR_POS)) {
			ci.cancel();
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level().isClientSide() || this.tickCount < 2) {
			return;
		}
		boolean chairPresent = lampas2$isPlausibleChairPos(this.CHAIR_POS)
			&& this.level().getBlockState(this.CHAIR_POS).hasProperty(BlockStateProperties.OCCUPIED);
		if (!this.isVehicle() || !chairPresent) {
			if (this.isVehicle()) {
				this.ejectPassengers();
			}
			if (!this.isRemoved()) {
				this.clearChair();
				this.discard();
			}
		}
	}

	@Unique
	private boolean lampas2$isPlausibleChairPos(BlockPos pos) {
		return pos != null && pos.distSqr(this.blockPosition()) <= MAX_CHAIR_DIST_SQR;
	}

	@Unique
	private BlockPos lampas2$inferNearbyChairPos() {
		BlockPos base = BlockPos.containing(this.getX(), Math.floor(this.getY() + 0.5), this.getZ());
		if (this.level().getBlockState(base).hasProperty(BlockStateProperties.OCCUPIED)) {
			return base;
		}
		BlockPos above = base.above();
		if (this.level().getBlockState(above).hasProperty(BlockStateProperties.OCCUPIED)) {
			return above;
		}
		return null;
	}
}
