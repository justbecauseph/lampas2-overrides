package lampas2overrides.umbrellas;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkSource;

/**
 * Non-blocking chunk-residency checks for Umbrellas' {@code UmbrellaUtils} lookups.
 * <p>
 * Uses {@link ChunkSource#getChunkNow(int, int)} rather than {@link Level#isLoaded(BlockPos)} /
 * {@link ChunkSource#hasChunk(int, int)}. On {@code ServerChunkCache}, {@code hasChunk} checks only that a
 * {@code ChunkHolder} has ticket level {@code <= FULL} and returns {@code true} even while the chunk is still loading
 * or generating asynchronously; calling {@code Level#getBlockEntity} or {@code Level#getBlockState} in that window
 * still blocks the server thread in {@code getChunkBlocking} / {@code managedBlock}. {@code getChunkNow} returns a
 * non-null {@code LevelChunk} only when the chunk is already resident at {@code ChunkStatus.FULL} (and on the server
 * main thread) without creating tickets or blocking, and returns the loaded chunk or {@code null} on
 * {@code ClientChunkCache}.
 */
public final class UmbrellaChunkGuard {

	private UmbrellaChunkGuard() {
	}

	/**
	 * Whether {@code pos} is inside valid world bounds and its chunk is currently loaded at {@code ChunkStatus.FULL}
	 * without triggering synchronous chunk loading.
	 */
	public static boolean isBlockPosChunkLoaded(Level level, BlockPos pos) {
		if (level == null || pos == null || !level.isInValidBounds(pos)) {
			return false;
		}
		return isChunkNowPresent(level.getChunkSource(), pos);
	}

	/**
	 * Whether the horizontal chunk column containing {@code pos} is valid and currently loaded at
	 * {@code ChunkStatus.FULL}. Does not check vertical build height because {@code getHeightInSmoke} scans downward
	 * from {@code pos} ({@code pos.below(i)}) and an entity above max build height can still be above a lit campfire
	 * inside the same loaded chunk column.
	 */
	public static boolean isColumnChunkLoaded(Level level, BlockPos pos) {
		if (level == null || pos == null) {
			return false;
		}
		int chunkX = SectionPos.blockToSectionCoord(pos.getX());
		int chunkZ = SectionPos.blockToSectionCoord(pos.getZ());
		if (!ChunkPos.isValid(chunkX, chunkZ)) {
			return false;
		}
		ChunkSource chunkSource = level.getChunkSource();
		return chunkSource != null && chunkSource.getChunkNow(chunkX, chunkZ) != null;
	}

	private static boolean isChunkNowPresent(ChunkSource chunkSource, BlockPos pos) {
		if (chunkSource == null) {
			return false;
		}
		int chunkX = SectionPos.blockToSectionCoord(pos.getX());
		int chunkZ = SectionPos.blockToSectionCoord(pos.getZ());
		return chunkSource.getChunkNow(chunkX, chunkZ) != null;
	}
}
