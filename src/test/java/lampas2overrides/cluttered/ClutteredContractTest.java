package lampas2overrides.cluttered;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Contract tests for Cluttered (Unofficial Fabric Port) 3.0.3-26.2.x-0.1.2-fabric-unofficial fixes.
 *
 * <p>Reads the compiled mixin config, {@code fabric.mod.json}, and the pinned Cluttered jar via ASM to ensure every
 * targeted class, method descriptor, and shadowed field still matches upstream.
 */
public class ClutteredContractTest {

	private static final String MIXIN_CONFIG = "lampas2-overrides.cluttered.mixins.json";
	private static final String HAND_DRILL_CLASS = "net/redchujelly/cluttered/item/HandDrillItem.class";
	private static final String GARLAND_BLOCK_CLASS = "net/redchujelly/cluttered/block/custom/furniture/GarlandBlock.class";
	private static final String CHAIR_ENTITY_CLASS = "net/redchujelly/cluttered/entity/ChairEntity.class";
	private static final String CHAIR_BLOCK_CLASS = "net/redchujelly/cluttered/block/custom/furniture/ChairBlock.class";
	private static final String MULTIBLOCK_CHAIR_CLASS = "net/redchujelly/cluttered/block/multiblock/MultiblockChair.class";
	private static final String ARMCHAIR_BLOCK_CLASS = "net/redchujelly/cluttered/block/multiblock/ArmchairBlock.class";

	private static final String USE_ON_DESC =
		"(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;";
	private static final String ROTATION_DESC =
		"(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V";
	private static final String USE_ITEM_ON_DESC =
		"(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/block/state/BlockState;"
			+ "Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
			+ "Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;"
			+ "Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;";
	private static final String AFFECT_NEIGHBORS_DESC =
		"(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;"
			+ "Lnet/minecraft/core/BlockPos;Z)V";

	@Test
	void mixinConfigIsValidAndRegisteredCommonSide() throws IOException {
		String configText;
		try (InputStream is = resource(MIXIN_CONFIG)) {
			assertNotNull(is, MIXIN_CONFIG + " must exist on classpath");
			configText = new String(is.readAllBytes(), StandardCharsets.UTF_8);
		}
		assertTrue(configText.contains("lampas2overrides.cluttered.ClutteredMixinPlugin"));
		assertTrue(configText.contains("\"HandDrillItemMixin\""));
		assertTrue(configText.contains("\"GarlandBlockMixin\""));
		assertTrue(configText.contains("\"ChairEntityMixin\""));
		assertTrue(configText.contains("\"ChairBlockMixin\""));
		assertTrue(configText.contains("\"ArmchairBlockMixin\""));
		assertTrue(configText.contains("\"defaultRequire\": 1"));
		assertTrue(configText.contains("JAVA_25"));

		JsonObject fabric;
		try (InputStream is = resource("fabric.mod.json")) {
			assertNotNull(is);
			fabric = JsonParser.parseReader(new InputStreamReader(is, StandardCharsets.UTF_8)).getAsJsonObject();
		}
		JsonArray mixins = fabric.getAsJsonArray("mixins");
		boolean found = false;
		for (var element : mixins) {
			JsonObject obj = element.isJsonObject() ? element.getAsJsonObject() : null;
			if (obj != null && MIXIN_CONFIG.equals(obj.get("config").getAsString())) {
				found = true;
				assertFalse(obj.has("environment"), MIXIN_CONFIG + " must be common-side");
			}
		}
		assertTrue(found, MIXIN_CONFIG + " must be registered in fabric.mod.json");
		assertTrue(fabric.getAsJsonObject("suggests").has("cluttered"));
	}

	@Test
	void auditedVersionMatchesPluginConstant() {
		assertTrue(ClutteredMixinPlugin.isAudited("3.0.3-26.2.x-0.1.2-fabric-unofficial"));
		assertFalse(ClutteredMixinPlugin.isAudited("3.0.3-26.2.x-0.1.3-fabric-unofficial"));
		assertFalse(ClutteredMixinPlugin.isAudited(null));
	}

	@Test
	void handDrillAndGarlandContractsMatchPinnedJar() throws IOException {
		ClassMembers drill = readMembers(HAND_DRILL_CLASS);
		assertTrue(drill.methods.contains("useOn" + USE_ON_DESC),
			"HandDrillItem#useOn descriptor changed");
		assertTrue(drill.methods.contains("facingRotation" + ROTATION_DESC),
			"HandDrillItem#facingRotation descriptor changed");
		assertTrue(drill.methods.contains("horizontalFacingRotation" + ROTATION_DESC),
			"HandDrillItem#horizontalFacingRotation descriptor changed");

		ClassMembers garland = readMembers(GARLAND_BLOCK_CLASS);
		assertTrue(garland.methods.contains("useItemOn" + USE_ITEM_ON_DESC),
			"GarlandBlock#useItemOn descriptor changed");
	}

	@Test
	void chairEntityContractMatchesPinnedJar() throws IOException {
		ClassMembers members = readMembers(CHAIR_ENTITY_CLASS);
		assertEquals("net/minecraft/world/entity/Entity", members.superName);
		assertEquals("Lnet/minecraft/core/BlockPos;", members.fields.get("CHAIR_POS"),
			"ChairEntity#CHAIR_POS field missing or type changed");
		assertTrue(members.methods.contains("<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;)V"));
		assertTrue(members.methods.contains("addAdditionalSaveData(Lnet/minecraft/world/level/storage/ValueOutput;)V"));
		assertTrue(members.methods.contains("readAdditionalSaveData(Lnet/minecraft/world/level/storage/ValueInput;)V"));
		assertTrue(members.methods.contains("clearChair()V"));
		assertFalse(members.methods.contains("tick()V"),
			"ChairEntity now declares tick()V; ChairEntityMixin must switch from override to @Inject");
	}

	@Test
	void chairBlocksContractsMatchPinnedJar() throws IOException {
		ClassMembers chairBlock = readMembers(CHAIR_BLOCK_CLASS);
		assertTrue(chairBlock.methods.contains("useItemOn" + USE_ITEM_ON_DESC),
			"ChairBlock#useItemOn descriptor changed");
		assertTrue(chairBlock.methods.contains("affectNeighborsAfterRemoval" + AFFECT_NEIGHBORS_DESC),
			"ChairBlock#affectNeighborsAfterRemoval descriptor changed");

		ClassMembers multiblockChair = readMembers(MULTIBLOCK_CHAIR_CLASS);
		assertTrue(multiblockChair.methods.contains("useItemOn" + USE_ITEM_ON_DESC),
			"MultiblockChair#useItemOn descriptor changed");
		assertTrue(multiblockChair.methods.contains("affectNeighborsAfterRemoval" + AFFECT_NEIGHBORS_DESC),
			"MultiblockChair#affectNeighborsAfterRemoval descriptor changed");

		ClassMembers armchairBlock = readMembers(ARMCHAIR_BLOCK_CLASS);
		assertEquals("net/redchujelly/cluttered/block/multiblock/MultiblockChair", armchairBlock.superName);
		assertTrue(armchairBlock.methods.contains("useItemOn" + USE_ITEM_ON_DESC),
			"ArmchairBlock#useItemOn descriptor changed");
		assertFalse(armchairBlock.methods.contains("affectNeighborsAfterRemoval" + AFFECT_NEIGHBORS_DESC),
			"ArmchairBlock now overrides affectNeighborsAfterRemoval; ArmchairBlockMixin must target it too");
	}

	private static InputStream resource(String path) {
		return ClutteredContractTest.class.getClassLoader().getResourceAsStream(path);
	}

	private static ClassMembers readMembers(String classPath) throws IOException {
		try (InputStream is = resource(classPath)) {
			assertNotNull(is, "Missing pinned Cluttered class on test classpath: " + classPath);
			ClassReader reader = new ClassReader(is);
			ClassMembers members = new ClassMembers();
			reader.accept(new ClassVisitor(Opcodes.ASM9) {
				@Override
				public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
					members.superName = superName;
				}

				@Override
				public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
					members.fields.put(name, descriptor);
					return null;
				}

				@Override
				public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
					members.methods.add(name + descriptor);
					return null;
				}
			}, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
			return members;
		}
	}

	private static final class ClassMembers {
		String superName;
		final Map<String, String> fields = new HashMap<>();
		final Set<String> methods = new HashSet<>();
	}
}
