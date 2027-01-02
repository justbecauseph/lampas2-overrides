package lampas2overrides.client.heavycrossbow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.JarURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Contract tests for the WeaponMaster heavy crossbow back-slot normalization mixin. The pinned
 * {@code weaponmaster_ydm-fabric-26.2-4.4.4.jar} (which declares {@code "version": "4.4.3"} in
 * {@code fabric.mod.json}) is inspected with ASM and Gson from the test runtime classpath and never
 * loaded.
 */
class HeavyCrossbowContractTest {

	private static final String MIXIN_CONFIG = "lampas2-overrides.heavycrossbow.mixins.json";
	private static final String FABRIC_MOD_JSON = "fabric.mod.json";
	private static final String OWN_MIXIN = "lampas2overrides/client/heavycrossbow/mixin/WeaponMasterRenderHelperMixin";
	private static final String OWN_HANDLER = "lampas2$normalizeHeavyCrossbowBackSlot";
	private static final String OWN_HANDLER_DESC = "(ILnet/minecraft/world/entity/LivingEntity;"
		+ "Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;"
		+ "Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/world/item/ItemDisplayContext;"
		+ "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";

	private static final String RENDER_HELPER = "yourdailymodder/weaponmaster/itemlayers/RenderHelper";
	private static final String RENDER_HELPER_DOT = "yourdailymodder.weaponmaster.itemlayers.RenderHelper";
	private static final String RENDER_CROSSBOW_METHOD = "renderCrossbowItem";
	private static final String RENDER_CROSSBOW_DESC = "(ILnet/minecraft/world/entity/LivingEntity;"
		+ "Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;"
		+ "Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/world/item/ItemDisplayContext;)V";

	private static final String ITEM_IN_HAND_RENDERER = "net/minecraft/client/renderer/ItemInHandRenderer";
	private static final String RENDER_ITEM_DESC = "(Lnet/minecraft/world/entity/LivingEntity;"
		+ "Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;"
		+ "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V";
	private static final String RENDER_ITEM_TARGET = "L" + ITEM_IN_HAND_RENDERER + ";renderItem" + RENDER_ITEM_DESC;

	private static final String POSE_STACK = "com/mojang/blaze3d/vertex/PoseStack";
	private static final String MIXIN_ANNOTATION = "Lorg/spongepowered/asm/mixin/Mixin;";
	private static final String INJECT_ANNOTATION = "Lorg/spongepowered/asm/mixin/injection/Inject;";

	@Test
	void registersTheFeatureAsClientOnlyAndRequired() throws IOException {
		JsonObject config = readJson(MIXIN_CONFIG);
		assertTrue(config.get("required").getAsBoolean());
		assertEquals("lampas2overrides.client.heavycrossbow.mixin", config.get("package").getAsString());
		assertEquals("lampas2overrides.client.heavycrossbow.HeavyCrossbowMixinPlugin", config.get("plugin").getAsString());
		assertEquals(List.of("WeaponMasterRenderHelperMixin"), jsonStrings(config.getAsJsonArray("client")));
		assertFalse(config.has("mixins"), "the heavy crossbow mixin must not be common");
		assertEquals(1, config.getAsJsonObject("injectors").get("defaultRequire").getAsInt());

		JsonObject metadata = readJson(FABRIC_MOD_JSON);
		JsonObject registered = null;
		for (JsonElement entry : metadata.getAsJsonArray("mixins")) {
			if (MIXIN_CONFIG.equals(entry.getAsJsonObject().get("config").getAsString())) {
				registered = entry.getAsJsonObject();
			}
		}
		assertNotNull(registered, "fabric.mod.json must register " + MIXIN_CONFIG);
		assertEquals("client", registered.get("environment").getAsString());
		assertFalse(metadata.getAsJsonObject("depends").has("weaponmaster_ydm"),
			"weaponmaster_ydm must stay optional");
		assertEquals(HeavyCrossbowMixinPlugin.AUDITED_VERSION,
			metadata.getAsJsonObject("suggests").get("weaponmaster_ydm").getAsString());
	}

	@Test
	void weaponMasterJarDeclaresTheGatedIdAndVersion() throws IOException {
		URL url = HeavyCrossbowContractTest.class.getClassLoader().getResource(RENDER_HELPER + ".class");
		assertNotNull(url, "weaponmaster_ydm jar must be on the test runtime classpath");
		assertEquals("jar", url.getProtocol(), "RenderHelper must come from a jar");
		JarURLConnection connection = (JarURLConnection) url.openConnection();
		connection.setUseCaches(false);
		try (var jar = connection.getJarFile()) {
			ZipEntry entry = jar.getEntry(FABRIC_MOD_JSON);
			assertNotNull(entry, "weaponmaster_ydm jar must contain fabric.mod.json");
			try (InputStream in = jar.getInputStream(entry)) {
				JsonObject metadata = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
					.getAsJsonObject();
				assertEquals(HeavyCrossbowMixinPlugin.MOD_ID, metadata.get("id").getAsString());
				assertEquals(HeavyCrossbowMixinPlugin.AUDITED_VERSION, metadata.get("version").getAsString());
			}
		}
	}

	@Test
	void renderCrossbowItemInvokesRenderItemOnceInsidePushAndPopPose() throws IOException {
		ClassNode helper = readClass(RENDER_HELPER);
		MethodNode method = method(helper, RENDER_CROSSBOW_METHOD, RENDER_CROSSBOW_DESC);
		assertTrue((method.access & Opcodes.ACC_STATIC) != 0, "renderCrossbowItem must be static");

		int pushIndex = -1;
		int renderIndex = -1;
		int popIndex = -1;
		int renderCalls = 0;
		int idx = 0;
		for (AbstractInsnNode insn : method.instructions) {
			if (insn instanceof MethodInsnNode call) {
				if (POSE_STACK.equals(call.owner) && "pushPose".equals(call.name) && "()V".equals(call.desc) && pushIndex < 0) {
					pushIndex = idx;
				}
				if (ITEM_IN_HAND_RENDERER.equals(call.owner) && "renderItem".equals(call.name) && RENDER_ITEM_DESC.equals(call.desc)) {
					renderIndex = idx;
					renderCalls++;
				}
				if (POSE_STACK.equals(call.owner) && "popPose".equals(call.name) && "()V".equals(call.desc)) {
					popIndex = idx;
				}
			}
			idx++;
		}
		assertEquals(1, renderCalls, "renderCrossbowItem must call ItemInHandRenderer#renderItem exactly once");
		assertTrue(pushIndex >= 0 && pushIndex < renderIndex && renderIndex < popIndex,
			"renderItem must be bracketed by PoseStack#pushPose and PoseStack#popPose");
	}

	@Test
	void ownMixinTargetsRenderCrossbowItemBeforeRenderItem() throws IOException {
		ClassNode own = readClass(OWN_MIXIN);
		AnnotationNode mixin = annotation(own.visibleAnnotations, own.invisibleAnnotations, MIXIN_ANNOTATION);
		assertNotNull(mixin, OWN_MIXIN + " must carry @Mixin");
		assertEquals(List.of(RENDER_HELPER_DOT), listOf(value(mixin, "targets")));
		assertEquals(Boolean.FALSE, value(mixin, "remap"));

		MethodNode handler = method(own, OWN_HANDLER, OWN_HANDLER_DESC);
		assertTrue((handler.access & Opcodes.ACC_STATIC) != 0, OWN_HANDLER + " must be static");

		AnnotationNode inject = annotation(handler.visibleAnnotations, handler.invisibleAnnotations, INJECT_ANNOTATION);
		assertNotNull(inject, OWN_HANDLER + " must carry @Inject");
		assertEquals(List.of(RENDER_CROSSBOW_METHOD + RENDER_CROSSBOW_DESC), listOf(value(inject, "method")));

		List<?> ats = (List<?>) value(inject, "at");
		assertNotNull(ats, OWN_HANDLER + " must set @At");
		assertEquals(1, ats.size(), OWN_HANDLER + " must have one @At");
		AnnotationNode at = (AnnotationNode) ats.get(0);
		assertEquals("INVOKE", value(at, "value"));
		assertEquals(RENDER_ITEM_TARGET, value(at, "target"));
	}

	@Test
	void matchesOnlyArchersHeavyCrossbows() {
		assertTrue(HeavyCrossbowBackSlot.isHeavyCrossbowId("archers", "heavy_crossbow"));
		assertTrue(HeavyCrossbowBackSlot.isHeavyCrossbowId("archers", "netherite_heavy_crossbow"));
		assertTrue(HeavyCrossbowBackSlot.isHeavyCrossbowId("archers", "ruby_heavy_crossbow"));
		assertTrue(HeavyCrossbowBackSlot.isHeavyCrossbowId("archers", "aether_heavy_crossbow"));

		assertFalse(HeavyCrossbowBackSlot.isHeavyCrossbowId("archers", "rapid_crossbow"));
		assertFalse(HeavyCrossbowBackSlot.isHeavyCrossbowId("archers", "netherite_rapid_crossbow"));
		assertFalse(HeavyCrossbowBackSlot.isHeavyCrossbowId("minecraft", "crossbow"));
		assertFalse(HeavyCrossbowBackSlot.isHeavyCrossbowId("other", "heavy_crossbow"));
	}

	private static ClassNode readClass(String internalName) throws IOException {
		try (InputStream in = HeavyCrossbowContractTest.class.getClassLoader().getResourceAsStream(internalName + ".class")) {
			assertNotNull(in, internalName + " is not on the test classpath");
			ClassNode node = new ClassNode();
			new ClassReader(in).accept(node, 0);
			return node;
		}
	}

	private static JsonObject readJson(String resource) throws IOException {
		try (InputStream in = HeavyCrossbowContractTest.class.getClassLoader().getResourceAsStream(resource)) {
			assertNotNull(in, resource + " is not on the test classpath");
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		}
	}

	private static MethodNode method(ClassNode owner, String name, String descriptor) {
		for (MethodNode method : owner.methods) {
			if (method.name.equals(name) && method.desc.equals(descriptor)) {
				return method;
			}
		}
		throw new AssertionError(owner.name + "." + name + descriptor + " is not declared");
	}

	private static Object value(AnnotationNode annotation, String name) {
		if (annotation.values == null) {
			return null;
		}
		for (int i = 0; i < annotation.values.size(); i += 2) {
			if (name.equals(annotation.values.get(i))) {
				return annotation.values.get(i + 1);
			}
		}
		return null;
	}

	private static List<?> listOf(Object annotationValue) {
		if (annotationValue instanceof List<?> list) {
			return list;
		}
		return annotationValue == null ? List.of() : List.of(annotationValue);
	}

	private static AnnotationNode annotation(List<AnnotationNode> visible, List<AnnotationNode> invisible, String desc) {
		for (List<AnnotationNode> list : List.of(
			visible == null ? List.<AnnotationNode>of() : visible,
			invisible == null ? List.<AnnotationNode>of() : invisible)) {
			for (AnnotationNode ann : list) {
				if (desc.equals(ann.desc)) {
					return ann;
				}
			}
		}
		return null;
	}

	private static List<String> jsonStrings(JsonArray array) {
		List<String> values = new ArrayList<>();
		for (JsonElement element : array) {
			values.add(element.getAsString());
		}
		return values;
	}
}
