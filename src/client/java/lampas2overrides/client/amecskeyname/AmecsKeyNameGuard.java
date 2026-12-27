package lampas2overrides.client.amecskeyname;

/**
 * Pure guard deciding whether Amecs Key Modifiers' {@code KeyMapping#getTranslatedKeyMessage} injection may call
 * {@code Font#width(FormattedText)}. Kept free of Minecraft and mod classes so unit tests run directly.
 */
public final class AmecsKeyNameGuard {

	private AmecsKeyNameGuard() {
	}

	/**
	 * Returns {@code true} only when {@code Minecraft.font} is non-null and execution is on the render thread.
	 * <p>
	 * In Minecraft 26.2, {@code Font#width} lazily bakes and uploads uncached glyphs via
	 * {@code GlCommandEncoder#copyBufferToTexture}, which asserts {@code RenderSystem.isOnRenderThread()}. Calling it
	 * from background search-tree workers ({@code SessionSearchTrees#updateCreativeTooltips} or {@code updateRecipes})
	 * throws {@code IllegalStateException: Rendersystem called from wrong thread} and fails the search-tree future.
	 */
	public static boolean canMeasureWidth(boolean hasFont, boolean onRenderThread) {
		return hasFont && onRenderThread;
	}
}
