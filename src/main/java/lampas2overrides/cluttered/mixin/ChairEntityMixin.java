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

import lampas2overrides.cluttered.ClutteredChairSeat;
import lampas2overrides.cluttered.ClutteredChairSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Fixes lifecycle defects in Cluttered's {@code ChairEntity}:
 *
 * <ol>
 *   <li>Defaults {@code CHAIR_POS} to {@code null} in the 2-arg deserialization/client constructor instead of
 *       {@code (0, 0, 0)}, and cancels {@code clearChair()} on the client, when {@code CHAIR_POS} is distant or no
 *       longer a Cluttered chair block, or when another seated {@code ChairEntity} owns the seat.</li>
 *   <li>Persists {@code CHAIR_POS} in {@code addAdditionalSaveData}/{@code readAdditionalSaveData}
 *       ({@code lampas2_chair_x/y/z}, also reading {@code chair_x/y/z}) with a nearby-chair fallback using
 *       {@code Math.floor(getY() + 0.625)}.</li>
 *   <li>Handles server ticks: re-marks {@code OCCUPIED=true} on relog/reopen (both halves on {@code ArmchairBlock})
 *       when a seated player reloads onto an unoccupied chair, ejects a lower-priority duplicate seat if another
 *       player already took the chair, and clears/discards unseated or broken chairs once {@code tickCount >= 2}.</li>
 * </ol>
 */
@Mixin(
	targets = "net.redchujelly.cluttered.entity.ChairEntity",
	remap = false
)
public abstract class ChairEntityMixin extends Entity implements ClutteredChairSeat {

	@Unique
	private static final String TAG_CHAIR_X = "lampas2_chair_x";
	@Unique
	private static final String TAG_CHAIR_Y = "lampas2_chair_y";
	@Unique
	private static final String TAG_CHAIR_Z = "lampas2_chair_z";
	@Unique
	private static final String UPSTREAM_TAG_CHAIR_X = "chair_x";
	@Unique
	private static final String UPSTREAM_TAG_CHAIR_Y = "chair_y";
	@Unique
	private static final String UPSTREAM_TAG_CHAIR_Z = "chair_z";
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

	@Override
	public BlockPos lampas2$getChairPos() {
		return this.CHAIR_POS;
	}

	@Inject(
		method = "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;)V",
		at = @At("TAIL")
	)
	private void lampas2$clearDefaultOriginChairPos(EntityType<?> entityType, Level level, CallbackInfo ci) {
		this.CHAIR_POS = null;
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
		Optional<Integer> x = input.getInt(TAG_CHAIR_X).or(() -> input.getInt(UPSTREAM_TAG_CHAIR_X));
		Optional<Integer> y = input.getInt(TAG_CHAIR_Y).or(() -> input.getInt(UPSTREAM_TAG_CHAIR_Y));
		Optional<Integer> z = input.getInt(TAG_CHAIR_Z).or(() -> input.getInt(UPSTREAM_TAG_CHAIR_Z));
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
			return;
		}
		BlockState chair = this.level().getBlockState(this.CHAIR_POS);
		if (!ClutteredChairSupport.isChairState(chair)
				|| ClutteredChairSupport.hasMatchingSeatedChair(this.level(), this.CHAIR_POS, chair, this, false)) {
			ci.cancel();
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level().isClientSide()) {
			return;
		}
		BlockState chairState = lampas2$isPlausibleChairPos(this.CHAIR_POS)
			? this.level().getBlockState(this.CHAIR_POS)
			: null;
		boolean chairPresent = chairState != null && ClutteredChairSupport.isChairState(chairState);
		if (this.isVehicle() && chairPresent) {
			if (ClutteredChairSupport.hasMatchingSeatedChair(this.level(), this.CHAIR_POS, chairState, this, true)) {
				this.ejectPassengers();
				if (!this.isRemoved()) {
					this.discard();
				}
				return;
			}
			lampas2$ensureChairOccupied(this.CHAIR_POS, chairState);
			return;
		}
		if (this.tickCount < 2) {
			return;
		}
		if (this.isVehicle()) {
			this.ejectPassengers();
		}
		if (!this.isRemoved()) {
			this.clearChair();
			this.discard();
		}
	}

	@Unique
	private void lampas2$ensureChairOccupied(BlockPos pos, BlockState state) {
		if (!state.getValue(BlockStateProperties.OCCUPIED)) {
			this.level().setBlock(pos, state.setValue(BlockStateProperties.OCCUPIED, true), 2);
		}
		BlockPos otherHalf = ClutteredChairSupport.getLiveOtherArmchairHalf(this.level(), pos, state);
		if (otherHalf != null) {
			BlockState otherState = this.level().getBlockState(otherHalf);
			if (otherState.hasProperty(BlockStateProperties.OCCUPIED)
					&& !otherState.getValue(BlockStateProperties.OCCUPIED)) {
				this.level().setBlock(otherHalf, otherState.setValue(BlockStateProperties.OCCUPIED, true), 2);
			}
		}
	}

	@Unique
	private boolean lampas2$isPlausibleChairPos(BlockPos pos) {
		return pos != null && pos.distSqr(this.blockPosition()) <= MAX_CHAIR_DIST_SQR;
	}

	@Unique
	private BlockPos lampas2$inferNearbyChairPos() {
		BlockPos expected = BlockPos.containing(this.getX(), Math.floor(this.getY() + 0.625), this.getZ());
		if (ClutteredChairSupport.isChairState(this.level().getBlockState(expected))) {
			return expected;
		}
		BlockPos above = expected.above();
		if (ClutteredChairSupport.isChairState(this.level().getBlockState(above))) {
			return above;
		}
		return null;
	}
}
