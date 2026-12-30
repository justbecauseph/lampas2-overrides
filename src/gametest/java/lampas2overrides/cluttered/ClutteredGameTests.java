package lampas2overrides.cluttered;

import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Server GameTests exercising Cluttered's real {@code HandDrillItem}, {@code ChairBlock}, and {@code ChairEntity}
 * under {@code lampas2-overrides.cluttered.mixins.json}.
 */
public final class ClutteredGameTests {

	private static final Identifier HAND_DRILL_ID = Identifier.fromNamespaceAndPath("cluttered", "hand_drill");
	private static final Identifier APPLE_CHAIR_ID = Identifier.fromNamespaceAndPath("cluttered", "apple_chair");
	private static final Identifier CHAIR_ENTITY_ID = Identifier.fromNamespaceAndPath("cluttered", "chair_entity");

	@GameTest(maxTicks = 20)
	public void handDrillBlocksAdventureModeAndProtectedBlockTypesButAllowsSurvivalStairRotation(GameTestHelper helper) {
		Item handDrill = BuiltInRegistries.ITEM.getValue(HAND_DRILL_ID);
		helper.assertTrue(handDrill != Blocks.AIR.asItem(), "cluttered:hand_drill must be registered");

		ServerLevel level = helper.getLevel();
		BlockPos stairRel = new BlockPos(1, 2, 1);
		BlockPos chestRel = new BlockPos(2, 2, 1);
		BlockPos bedrockRel = new BlockPos(3, 2, 1);
		BlockPos stairPos = helper.absolutePos(stairRel);
		BlockPos chestPos = helper.absolutePos(chestRel);
		BlockPos bedrockPos = helper.absolutePos(bedrockRel);

		helper.setBlock(stairRel, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
		helper.setBlock(chestRel, Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
		helper.setBlock(bedrockRel, Blocks.BEDROCK.defaultBlockState());

		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setShiftKeyDown(true);
		player.setPose(Pose.CROUCHING);
		helper.assertTrue(player.isCrouching(), "Mock player must be crouching to exercise HandDrill rotation");
		ItemStack drillStack = new ItemStack(handDrill);

		// Adventure mode must be blocked even on an ordinary rotatable block.
		player.setGameMode(GameType.ADVENTURE);
		InteractionResult advResult = useItemOn(handDrill, level, player, drillStack, stairPos);
		helper.assertTrue(advResult == InteractionResult.PASS, "HandDrill must return PASS in Adventure mode");
		helper.assertTrue(level.getBlockState(stairPos).getValue(StairBlock.FACING) == Direction.NORTH,
			"Adventure mode HandDrill must not rotate oak stairs");

		// Survival mode: non-Cluttered block entities (vanilla chest) and unbreakable blocks (bedrock) stay blocked.
		player.setGameMode(GameType.SURVIVAL);
		InteractionResult chestResult = useItemOn(handDrill, level, player, drillStack, chestPos);
		helper.assertTrue(chestResult == InteractionResult.PASS, "HandDrill must refuse rotating a vanilla chest");
		helper.assertTrue(level.getBlockState(chestPos).getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.NORTH,
			"Vanilla chest facing must remain unchanged");

		InteractionResult bedrockResult = useItemOn(handDrill, level, player, drillStack, bedrockPos);
		helper.assertTrue(bedrockResult == InteractionResult.PASS, "HandDrill must refuse unbreakable blocks");

		// Survival mode on an ordinary rotatable block still rotates clockwise (NORTH -> EAST).
		InteractionResult survivalResult = useItemOn(handDrill, level, player, drillStack, stairPos);
		helper.assertTrue(survivalResult.consumesAction(), "Survival HandDrill should still rotate oak stairs");
		helper.assertTrue(level.getBlockState(stairPos).getValue(StairBlock.FACING) == Direction.EAST,
			"Oak stairs should rotate clockwise from NORTH to EAST");

		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void chairSelfHealsStaleOccupiedAndCleansOrphanEntities(GameTestHelper helper) {
		Block appleChair = BuiltInRegistries.BLOCK.getValue(APPLE_CHAIR_ID);
		EntityType<?> chairEntityType = BuiltInRegistries.ENTITY_TYPE.getValue(CHAIR_ENTITY_ID);
		helper.assertTrue(appleChair != Blocks.AIR, "cluttered:apple_chair must be registered");
		helper.assertTrue(chairEntityType != null, "cluttered:chair_entity must be registered");

		ServerLevel level = helper.getLevel();
		BlockPos chairRel = new BlockPos(1, 2, 1);
		BlockPos chairPos = helper.absolutePos(chairRel);
		BlockPos orphanChairRel = new BlockPos(3, 2, 1);
		BlockPos orphanChairPos = helper.absolutePos(orphanChairRel);

		// Case 1: Stale OCCUPIED=true with no ChairEntity must self-heal on right-click and seat the player.
		helper.setBlock(chairRel, appleChair.defaultBlockState().setValue(BlockStateProperties.OCCUPIED, true));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(chairPos), Direction.UP, chairPos, false);
		BlockState current = level.getBlockState(chairPos);
		InteractionResult sitResult = current.useItemOn(ItemStack.EMPTY, level, player, InteractionHand.MAIN_HAND, hit);
		helper.assertTrue(sitResult.consumesAction(), "Stale occupied chair must self-heal and accept sitting");
		helper.assertTrue(player.isPassenger(), "Player must be seated after right-clicking stale occupied chair");

		// Case 2: Spawn an orphan ChairEntity with no passenger on a second OCCUPIED chair; tick cleanup must clear & discard.
		helper.setBlock(orphanChairRel, appleChair.defaultBlockState().setValue(BlockStateProperties.OCCUPIED, true));
		Entity orphan = chairEntityType.create(level, EntitySpawnReason.COMMAND);
		helper.assertTrue(orphan != null, "Failed to create ChairEntity");
		orphan.setPos(orphanChairPos.getX() + 0.5, orphanChairPos.getY() - 0.5, orphanChairPos.getZ() + 0.5);
		level.addFreshEntity(orphan);

		// Dismount seated player after 3 ticks and verify both chairs end unoccupied with zero ChairEntities left.
		helper.runAfterDelay(5, () -> {
			helper.assertTrue(orphan.isRemoved(), "Orphan ChairEntity with no passenger must be discarded on server tick");
			player.stopRiding();
		});
		helper.runAfterDelay(10, () -> {
			helper.assertFalse(level.getBlockState(chairPos).getValue(BlockStateProperties.OCCUPIED),
				"Seated chair must clear OCCUPIED after player dismounts");
			List<Entity> remaining = level.getEntitiesOfClass(
				Entity.class,
				new AABB(chairPos).inflate(5.0),
				e -> e.getType() == chairEntityType
			);
			helper.assertTrue(remaining.isEmpty(), "No ChairEntity instances should remain after dismount and orphan cleanup");
			helper.succeed();
		});
	}

	private static InteractionResult useItemOn(Item item, ServerLevel level, ServerPlayer player, ItemStack stack, BlockPos pos) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
		UseOnContext context = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
		return item.useOn(context);
	}
}
