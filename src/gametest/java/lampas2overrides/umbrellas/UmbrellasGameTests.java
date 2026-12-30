package lampas2overrides.umbrellas;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.pneumono.umbrellas.content.block.UmbrellaStandBlockEntity;
import net.pneumono.umbrellas.registry.UmbrellasBlocks;
import net.pneumono.umbrellas.registry.UmbrellasItems;
import net.pneumono.umbrellas.util.UmbrellaUtils;

/**
 * Server GameTests exercising Umbrellas 1.4.4's real {@code UmbrellaUtils} under
 * {@code lampas2-overrides.umbrellas.mixins.json}.
 */
public final class UmbrellasGameTests {

	@GameTest(maxTicks = 20)
	public void unloadedChunksDoNotSyncLoad(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerChunkCache chunkSource = level.getChunkSource();

		// Far unloaded chunk (1000, 1000) and its neighbors around (16000, 64, 16000).
		int targetChunkX = 1000;
		int targetChunkZ = 1000;
		BlockPos unloadedCenter = new BlockPos((targetChunkX << 4) + 8, 64, (targetChunkZ << 4) + 8);
		// Position on the corner of chunk (1000, 1000) whose +/-2 search spans chunks (999..1000, 999..1000).
		BlockPos unloadedEdge = new BlockPos(targetChunkX << 4, 64, targetChunkZ << 4);

		for (int cx = targetChunkX - 1; cx <= targetChunkX + 1; cx++) {
			for (int cz = targetChunkZ - 1; cz <= targetChunkZ + 1; cz++) {
				helper.assertTrue(chunkSource.getChunkNow(cx, cz) == null,
					"Precondition failed: chunk (" + cx + ", " + cz + ") must start unloaded");
				helper.assertFalse(chunkSource.hasChunk(cx, cz),
					"Precondition failed: chunk (" + cx + ", " + cz + ") must not have a FULL ticket");
			}
		}

		helper.assertFalse(UmbrellaUtils.isUnderUmbrella(level, unloadedCenter, false),
			"isUnderUmbrella must return false on unloaded chunk");
		helper.assertFalse(UmbrellaUtils.isUnderUmbrella(level, unloadedEdge, false),
			"isUnderUmbrella must return false across unloaded chunk edges");
		helper.assertTrue(UmbrellaUtils.getShelteredHeight(level, unloadedEdge.getX(), unloadedEdge.getY(), unloadedEdge.getZ()) == 64,
			"getShelteredHeight must return the input height on unloaded chunk");
		helper.assertTrue(UmbrellaUtils.getHeightInSmoke(level, unloadedCenter, 0, false) == -1,
			"getHeightInSmoke must return -1 on unloaded chunk");

		for (int cx = targetChunkX - 1; cx <= targetChunkX + 1; cx++) {
			for (int cz = targetChunkZ - 1; cz <= targetChunkZ + 1; cz++) {
				helper.assertTrue(chunkSource.getChunkNow(cx, cz) == null,
					"UmbrellaUtils must not synchronously load chunk (" + cx + ", " + cz + ")");
				helper.assertFalse(chunkSource.hasChunk(cx, cz),
					"UmbrellaUtils must not add a FULL chunk ticket for (" + cx + ", " + cz + ")");
			}
		}

		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void loadedChunkUmbrellaStandAndSmokeBehaviorPreserved(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos belowStandRel = new BlockPos(2, 2, 2);
		BlockPos standRel = new BlockPos(2, 4, 2);
		BlockPos belowStandPos = helper.absolutePos(belowStandRel);
		BlockPos standPos = helper.absolutePos(standRel);

		// Empty area in loaded chunk: not sheltered.
		helper.assertFalse(UmbrellaUtils.isUnderUmbrella(level, belowStandPos, false),
			"Loaded position without umbrella stand should not be under umbrella");
		helper.assertTrue(
			UmbrellaUtils.getShelteredHeight(level, belowStandPos.getX(), belowStandPos.getY(), belowStandPos.getZ()) == belowStandPos.getY(),
			"Loaded position without umbrella stand should keep base height");

		// Place an umbrella stand holding a red umbrella above the test position.
		helper.setBlock(standRel, UmbrellasBlocks.OAK_UMBRELLA_STAND.defaultBlockState());
		helper.assertTrue(level.getBlockEntity(standPos) instanceof UmbrellaStandBlockEntity,
			"UmbrellaStandBlockEntity must exist in loaded chunk");
		UmbrellaStandBlockEntity stand = (UmbrellaStandBlockEntity) level.getBlockEntity(standPos);
		stand.setTheItem(new ItemStack(UmbrellasItems.RED_UMBRELLA));

		helper.assertTrue(UmbrellaUtils.isUnderUmbrella(level, belowStandPos, false),
			"isUnderUmbrella must detect an occupied UmbrellaStandBlockEntity in a loaded chunk");
		helper.assertTrue(
			UmbrellaUtils.getShelteredHeight(level, belowStandPos.getX(), belowStandPos.getY(), belowStandPos.getZ()) == standPos.getY() + 4,
			"getShelteredHeight must return standY + 4 in a loaded chunk");

		// Place a lit campfire in a loaded chunk and verify getHeightInSmoke still detects it.
		BlockPos campfireRel = new BlockPos(4, 2, 2);
		BlockPos aboveCampfireRel = new BlockPos(4, 5, 2);
		helper.setBlock(campfireRel, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
		BlockPos aboveCampfirePos = helper.absolutePos(aboveCampfireRel);
		helper.assertTrue(UmbrellaUtils.getHeightInSmoke(level, aboveCampfirePos, 0, false) == 3,
			"getHeightInSmoke must return 3 blocks above a lit campfire in a loaded chunk");

		helper.succeed();
	}
}
