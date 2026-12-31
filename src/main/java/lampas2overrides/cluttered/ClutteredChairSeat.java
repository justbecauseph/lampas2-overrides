package lampas2overrides.cluttered;

import net.minecraft.core.BlockPos;

/**
 * Duck interface implemented by {@code ChairEntityMixin} so chair block mixins can read a {@code ChairEntity}'s bound
 * block position without reflection or a compile-time dependency on Cluttered.
 */
public interface ClutteredChairSeat {

	BlockPos lampas2$getChairPos();
}
