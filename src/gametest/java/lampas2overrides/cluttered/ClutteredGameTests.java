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
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Server GameTests exercising Cluttered's real {@code HandDrillItem}, {@code GarlandBlock}, {@code ChairBlock},
 * {@code ArmchairBlock}, and {@code ChairEntity} under {@code lampas2-overrides.cluttered.mixins.json}.
 */
public final class ClutteredGameTests {

	private static final Identifier HAND_DRILL_ID = Identifier.fromNamespaceAndPath("cluttered", "hand_drill");
	private static final Identifier GARLAND_ID = Identifier.fromNamespaceAndPath("cluttered", "garland_black_cat");
	private static final Identifier APPLE_CHAIR_ID = Identifier.fromNamespaceAndPath("cluttered", "apple_chair");
	private static final Identifier COTTAGE_ARMCHAIR_ID = Identifier.fromNamespaceAndPath("cluttered", "cottage_armchair");
	private static final Identifier CHAIR_ENTITY_ID = Identifier.fromNamespaceAndPath("cluttered", "chair_entity");

	@GameTest(maxTicks = 20)
	public void handDrillBlocksAdventureModeAndProtectedBlockTypesButAllowsSurvivalStairRotation(GameTestHelper helper) {
		Item handDrill = BuiltInRegistries.ITEM.getValue(HAND_DRILL_ID);
		Block garland = BuiltInRegistries.BLOCK.getValue(GARLAND_ID);
		helper.assertTrue(handDrill != Blocks.AIR.asItem(), "cluttered:hand_drill must be registered");
		helper.assertTrue(garland != Blocks.AIR, "cluttered:garland_black_cat must be registered");

		ServerLevel level = helper.getLevel();
		BlockPos stairRel = new BlockPos(1, 2, 1);
		BlockPos chestRel = new BlockPos(2, 2, 1);
		BlockPos bedrockRel = new BlockPos(3, 2, 1);
		BlockPos garlandRel = new BlockPos(4, 2, 1);
		BlockPos roseRel = new BlockPos(1, 2, 3);
		BlockPos wallSupportRel = new BlockPos(3, 2, 4);
		BlockPos singleTorchRel = new BlockPos(3, 2, 3);
		BlockPos cornerWall1Rel = new BlockPos(5, 2, 4);
		BlockPos cornerWall2Rel = new BlockPos(6, 2, 3);
		BlockPos cornerTorchRel = new BlockPos(5, 2, 3);

		BlockPos stairPos = helper.absolutePos(stairRel);
		BlockPos chestPos = helper.absolutePos(chestRel);
		BlockPos bedrockPos = helper.absolutePos(bedrockRel);
		BlockPos garlandPos = helper.absolutePos(garlandRel);
		BlockPos rosePos = helper.absolutePos(roseRel);
		BlockPos singleTorchPos = helper.absolutePos(singleTorchRel);
		BlockPos cornerTorchPos = helper.absolutePos(cornerTorchRel);

		helper.setBlock(stairRel, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
		helper.setBlock(chestRel, Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
		helper.setBlock(bedrockRel, Blocks.BEDROCK.defaultBlockState());
		helper.setBlock(garlandRel, garland.defaultBlockState());
		helper.setBlock(roseRel.below(), Blocks.GRASS_BLOCK.defaultBlockState());
		helper.setBlock(roseRel, Blocks.ROSE_BUSH.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER));
		helper.setBlock(roseRel.above(), Blocks.ROSE_BUSH.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
		helper.setBlock(wallSupportRel, Blocks.STONE.defaultBlockState());
		helper.setBlock(singleTorchRel, Blocks.WALL_TORCH.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
		helper.setBlock(cornerWall1Rel, Blocks.STONE.defaultBlockState());
		helper.setBlock(cornerWall2Rel, Blocks.STONE.defaultBlockState());
		helper.setBlock(cornerTorchRel, Blocks.WALL_TORCH.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));

		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		ItemStack drillStack = new ItemStack(handDrill);

		// GarlandBlock in Adventure mode (uncrouched) must be blocked; Survival mode must cycle offset.
		player.setShiftKeyDown(false);
		player.setPose(Pose.STANDING);
		player.setGameMode(GameType.ADVENTURE);
		String initialOffset = propertyValue(level.getBlockState(garlandPos), "offset");
		InteractionResult advGarland = useBlockWithItem(level, player, drillStack, garlandPos);
		helper.assertTrue(advGarland == InteractionResult.PASS, "GarlandBlock hand drill must return PASS in Adventure mode");
		helper.assertTrue(initialOffset.equals(propertyValue(level.getBlockState(garlandPos), "offset")),
			"GarlandBlock offset must not change in Adventure mode");

		player.setGameMode(GameType.SURVIVAL);
		InteractionResult survGarland = useBlockWithItem(level, player, drillStack, garlandPos);
		helper.assertTrue(survGarland.consumesAction(), "GarlandBlock hand drill must cycle in Survival mode");
		helper.assertFalse(initialOffset.equals(propertyValue(level.getBlockState(garlandPos), "offset")),
			"GarlandBlock offset should cycle in Survival mode");

		// Crouch rotation tests.
		player.setShiftKeyDown(true);
		player.setPose(Pose.CROUCHING);
		helper.assertTrue(player.isCrouching(), "Mock player must be crouching to exercise HandDrill rotation");

		// Adventure mode must be blocked even on an ordinary rotatable block.
		player.setGameMode(GameType.ADVENTURE);
		InteractionResult advResult = useItemOn(handDrill, level, player, drillStack, stairPos);
		helper.assertTrue(advResult == InteractionResult.PASS, "HandDrill must return PASS in Adventure mode");
		helper.assertTrue(level.getBlockState(stairPos).getValue(StairBlock.FACING) == Direction.NORTH,
			"Adventure mode HandDrill must not rotate oak stairs");

		// Survival mode: non-Cluttered block entities, unbreakable blocks, and DOUBLE_BLOCK_HALF stay blocked.
		player.setGameMode(GameType.SURVIVAL);
		InteractionResult chestResult = useItemOn(handDrill, level, player, drillStack, chestPos);
		helper.assertTrue(chestResult == InteractionResult.PASS, "HandDrill must refuse rotating a vanilla chest");
		helper.assertTrue(level.getBlockState(chestPos).getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.NORTH,
			"Vanilla chest facing must remain unchanged");

		InteractionResult bedrockResult = useItemOn(handDrill, level, player, drillStack, bedrockPos);
		helper.assertTrue(bedrockResult == InteractionResult.PASS, "HandDrill must refuse unbreakable blocks");

		InteractionResult roseResult = useItemOn(handDrill, level, player, drillStack, rosePos);
		helper.assertTrue(roseResult == InteractionResult.PASS, "HandDrill must refuse DOUBLE_BLOCK_HALF plants");
		helper.assertTrue(level.getBlockState(rosePos).is(Blocks.ROSE_BUSH), "Rose bush must stay intact");

		// Single-wall torch has no other valid facing; must return PASS and stay intact.
		InteractionResult singleTorchResult = useItemOn(handDrill, level, player, drillStack, singleTorchPos);
		helper.assertTrue(singleTorchResult == InteractionResult.PASS, "Wall torch with no other supporting wall must return PASS");
		helper.assertTrue(level.getBlockState(singleTorchPos).is(Blocks.WALL_TORCH)
			&& level.getBlockState(singleTorchPos).getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.NORTH,
			"Single-wall torch must stay facing NORTH");

		// Corner wall torch skips invalid EAST/SOUTH and lands on WEST.
		InteractionResult cornerTorchResult = useItemOn(handDrill, level, player, drillStack, cornerTorchPos);
		helper.assertTrue(cornerTorchResult.consumesAction(), "Corner wall torch should rotate to the other supporting wall");
		helper.assertTrue(level.getBlockState(cornerTorchPos).is(Blocks.WALL_TORCH)
			&& level.getBlockState(cornerTorchPos).getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.WEST,
			"Corner wall torch must skip invalid directions and face WEST");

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
		Block armchair = BuiltInRegistries.BLOCK.getValue(COTTAGE_ARMCHAIR_ID);
		EntityType<?> chairEntityType = BuiltInRegistries.ENTITY_TYPE.getValue(CHAIR_ENTITY_ID);
		helper.assertTrue(appleChair != Blocks.AIR, "cluttered:apple_chair must be registered");
		helper.assertTrue(armchair != Blocks.AIR, "cluttered:cottage_armchair must be registered");
		helper.assertTrue(chairEntityType != null, "cluttered:chair_entity must be registered");

		ServerLevel level = helper.getLevel();
		BlockPos chairRel = new BlockPos(1, 2, 1);
		BlockPos chairPos = helper.absolutePos(chairRel);
		BlockPos adjacentChairRel = new BlockPos(2, 2, 1);
		BlockPos adjacentChairPos = helper.absolutePos(adjacentChairRel);
		BlockPos orphanChairRel = new BlockPos(4, 2, 1);
		BlockPos orphanChairPos = helper.absolutePos(orphanChairRel);
		BlockPos armchairRel = new BlockPos(1, 2, 4);
		BlockPos armchairPos = helper.absolutePos(armchairRel);
		BlockPos armchairOtherPos = armchairPos.east();

		// Case 1: Stale OCCUPIED=true with no ChairEntity must self-heal on right-click and seat the player.
		helper.setBlock(chairRel, appleChair.defaultBlockState().setValue(BlockStateProperties.OCCUPIED, true));
		helper.setBlock(adjacentChairRel, appleChair.defaultBlockState());
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(chairPos), Direction.UP, chairPos, false);
		InteractionResult sitResult = level.getBlockState(chairPos).useItemOn(ItemStack.EMPTY, level, player, InteractionHand.MAIN_HAND, hit);
		helper.assertTrue(sitResult.consumesAction(), "Stale occupied chair must self-heal and accept sitting");
		helper.assertTrue(player.isPassenger(), "Player must be seated after right-clicking stale occupied chair");

		// Breaking an adjacent chair must not eject the seated player.
		level.destroyBlock(adjacentChairPos, false);
		helper.assertTrue(player.isPassenger(), "Breaking an adjacent chair must not eject the seated player");

		// Simulate relog state where chair block was reset to OCCUPIED=false while player is still seated; tick must re-mark true.
		level.setBlock(chairPos, level.getBlockState(chairPos).setValue(BlockStateProperties.OCCUPIED, false), 2);

		// Case 2: Spawn an orphan ChairEntity with no passenger on a second OCCUPIED chair; tick cleanup must clear & discard.
		helper.setBlock(orphanChairRel, appleChair.defaultBlockState().setValue(BlockStateProperties.OCCUPIED, true));
		Entity orphan = chairEntityType.create(level, EntitySpawnReason.COMMAND);
		helper.assertTrue(orphan != null, "Failed to create ChairEntity");
		orphan.setPos(orphanChairPos.getX() + 0.5, orphanChairPos.getY() - 0.5, orphanChairPos.getZ() + 0.5);
		level.addFreshEntity(orphan);

		// Case 3: Armchair with stale OCCUPIED=true on the OTHER half recovers on right-click, and breaking the other half ejects.
		helper.setBlock(armchairRel, armchair.defaultBlockState());
		helper.assertTrue(level.getBlockState(armchairOtherPos).is(armchair), "Armchair second half must be placed east");
		level.setBlock(armchairOtherPos, level.getBlockState(armchairOtherPos).setValue(BlockStateProperties.OCCUPIED, true), 2);

		helper.runAfterDelay(5, () -> {
			helper.assertTrue(level.getBlockState(chairPos).getValue(BlockStateProperties.OCCUPIED),
				"Seated ChairEntity tick must re-mark OCCUPIED=true after relog");
			helper.assertTrue(orphan.isRemoved(), "Orphan ChairEntity with no passenger must be discarded on server tick");
			player.stopRiding();

			// Now sit on armchairPos (stale OCCUPIED on armchairOtherPos) and verify breaking armchairOtherPos ejects immediately.
			BlockHitResult armHit = new BlockHitResult(Vec3.atCenterOf(armchairPos), Direction.UP, armchairPos, false);
			InteractionResult armSit = level.getBlockState(armchairPos).useItemOn(ItemStack.EMPTY, level, player, InteractionHand.MAIN_HAND, armHit);
			helper.assertTrue(armSit.consumesAction(), "Armchair with stale OCCUPIED on other half must self-heal and accept sitting");
			helper.assertTrue(player.isPassenger(), "Player must be seated on armchair");
			level.destroyBlock(armchairOtherPos, false);
			helper.assertFalse(player.isPassenger(), "Breaking the other half of an armchair must immediately eject the seated player");
		});
		helper.runAfterDelay(10, () -> {
			helper.assertFalse(level.getBlockState(chairPos).getValue(BlockStateProperties.OCCUPIED),
				"Seated chair must clear OCCUPIED after player dismounts");
			List<Entity> remaining = level.getEntitiesOfClass(
				Entity.class,
				new AABB(chairPos).inflate(6.0),
				e -> e.getType() == chairEntityType
			);
			helper.assertTrue(remaining.isEmpty(), "No ChairEntity instances should remain after dismount, break, and orphan cleanup");
			helper.succeed();
		});
	}

	private static InteractionResult useItemOn(Item item, ServerLevel level, ServerPlayer player, ItemStack stack, BlockPos pos) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
		UseOnContext context = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
		return item.useOn(context);
	}

	private static InteractionResult useBlockWithItem(ServerLevel level, ServerPlayer player, ItemStack stack, BlockPos pos) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
		return level.getBlockState(pos).useItemOn(stack, level, player, InteractionHand.MAIN_HAND, hit);
	}

	private static String propertyValue(BlockState state, String name) {
		for (Property<?> property : state.getProperties()) {
			if (name.equals(property.getName())) {
				return state.getValue(property).toString();
			}
		}
		throw new AssertionError("Missing property " + name + " on " + state);
	}
}
