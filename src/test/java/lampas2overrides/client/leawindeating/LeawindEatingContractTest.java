package lampas2overrides.client.leawindeating;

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
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.zip.ZipEntry;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Contract tests for the Leawind's Third Person {@code 3.0.3-beta+fabric-26.2} consumable eating-check fix. The pinned
 * Leawind's Third Person jar is read with ASM and Gson from the test runtime classpath and never loaded.
 */
class LeawindEatingContractTest {

	private static final String MIXIN_CONFIG = "lampas2-overrides.leawindeating.mixins.json";
	private static final String FABRIC_MOD_JSON = "fabric.mod.json";
	private static final String OWN_MIXIN = "lampas2overrides/client/leawindeating/mixin/BridgeEatingMixin";
	private static final String OWN_HANDLER = "lampas2$treatConsumablesAsEating";
	private static final String OWN_HANDLER_DESC = "(Lnet/minecraft/client/player/LocalPlayer;"
		+ "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V";
	private static final String OWN_HELPER = "lampas2overrides/client/leawindeating/LeawindConsumableCheck";

	private static final String VENDOR_BRIDGE = "io/github/leawind/thirdperson/internal/bridge/Bridge";
	private static final String VENDOR_BRIDGE_NAME = "io.github.leawind.thirdperson.internal.bridge.Bridge";
	private static final String VENDOR_METHOD = "isEating";
	private static final String VENDOR_METHOD_DESC = "(Lnet/minecraft/client/player/LocalPlayer;)Z";

	private static final String VENDOR_SCHEDULER =
		"io/github/leawind/thirdperson/internal/logic/scheduler/MinecraftSchedulingIntegration";
	private static final String VENDOR_PLAYER_SETTINGS =
		"io/github/leawind/thirdperson/internal/logic/scheduler/rotation/PlayerSettings";
	private static final String SCHEDULE_PLAYER_ROTATION_DESC = "(Lnet/minecraft/client/Minecraft;"
		+ "Lio/github/leawind/thirdperson/internal/logic/scheduler/SchedulerRuntime;"
		+ "Lnet/minecraft/client/player/LocalPlayer;)"
		+ "Lio/github/leawind/thirdperson/internal/logic/base/rotation/PlayerRotationParameters;";
	private static final String BEFORE_INTERACTION_DESC = "(Ljava/util/Optional;)V";

	private static final String LOCAL_PLAYER = "net/minecraft/client/player/LocalPlayer";
	private static final String ITEM_STACK = "net/minecraft/world/item/ItemStack";
	private static final String DATA_COMPONENTS = "net/minecraft/core/component/DataComponents";
	private static final String CIR = "org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable";

	private static final String MIXIN_ANNOTATION = "Lorg/spongepowered/asm/mixin/Mixin;";
	private static final String INJECT_ANNOTATION = "Lorg/spongepowered/asm/mixin/injection/Inject;";

	@Test
	void registersTheFeatureAsClientOnlyAndRequired() throws IOException {
		JsonObject config = readJson(MIXIN_CONFIG);
		assertTrue(config.get("required").getAsBoolean());
		assertEquals("lampas2overrides.client.leawindeating.mixin", config.get("package").getAsString());
		assertEquals("lampas2overrides.client.leawindeating.LeawindEatingMixinPlugin",
			config.get("plugin").getAsString());
		assertEquals(List.of("BridgeEatingMixin"), jsonStrings(config.getAsJsonArray("client")));
		assertFalse(config.has("mixins"), "the Leawind eating mixin must not be common");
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
		assertFalse(metadata.getAsJsonObject("depends").has("leawind_third_person"),
			"leawind_third_person must stay optional");
		assertEquals("*",
			metadata.getAsJsonObject("suggests").get("leawind_third_person").getAsString());
	}

	@Test
	void mixinPluginAppliesForAnyInstalledVersionAndStaysInertWhenAbsent() {
		LeawindEatingMixinPlugin plugin = new LeawindEatingMixinPlugin();
		assertFalse(plugin.resolve(Optional.empty()));
		assertFalse(plugin.shouldApplyMixin(VENDOR_BRIDGE_NAME, OWN_MIXIN));

		assertTrue(plugin.resolve(Optional.of(LeawindEatingMixinPlugin.AUDITED_VERSION)));
		assertTrue(plugin.shouldApplyMixin(VENDOR_BRIDGE_NAME, OWN_MIXIN));

		assertTrue(plugin.resolve(Optional.of("3.1.0+fabric-26.2")));
		assertTrue(plugin.shouldApplyMixin(VENDOR_BRIDGE_NAME, OWN_MIXIN));
	}

	@Test
	void leawindJarDeclaresTheAuditedIdAndVersion() throws IOException {
		JsonObject metadata = readVendorMetadata();
		assertEquals("leawind_third_person", metadata.get("id").getAsString());
		assertEquals("3.0.3-beta+fabric-26.2", metadata.get("version").getAsString());
		assertEquals("client", metadata.get("environment").getAsString());
		assertEquals(metadata.get("id").getAsString(), LeawindEatingMixinPlugin.MOD_ID);
		assertEquals(metadata.get("version").getAsString(), LeawindEatingMixinPlugin.AUDITED_VERSION);
	}

	@Test
	void vendorBridgeIsEatingChecksOnlyFoodComponent() throws IOException {
		ClassNode bridge = readClass(VENDOR_BRIDGE);
		assertEquals(0, bridge.access & Opcodes.ACC_INTERFACE, VENDOR_BRIDGE + " must be a class");

		MethodNode isEating = method(bridge, VENDOR_METHOD, VENDOR_METHOD_DESC);
		assertTrue((isEating.access & Opcodes.ACC_PUBLIC) != 0, VENDOR_METHOD + " must be public");
		assertTrue((isEating.access & Opcodes.ACC_STATIC) != 0, VENDOR_METHOD + " must be static");

		assertTrue(callsMethod(isEating, LOCAL_PLAYER, "isUsingItem", "()Z"),
			VENDOR_METHOD + " must check LocalPlayer#isUsingItem");
		assertTrue(callsMethod(isEating, LOCAL_PLAYER, "getUseItem", "()Lnet/minecraft/world/item/ItemStack;"),
			VENDOR_METHOD + " must inspect LocalPlayer#getUseItem");
		assertTrue(readsStaticField(isEating, DATA_COMPONENTS, "FOOD"),
			VENDOR_METHOD + " must read DataComponents.FOOD");
		assertFalse(readsStaticField(isEating, DATA_COMPONENTS, "CONSUMABLE"),
			VENDOR_METHOD + " already reads DataComponents.CONSUMABLE; re-audit whether this patch is still needed");
		assertFalse(callsMethod(isEating, ITEM_STACK, "getUseAnimation", "()Lnet/minecraft/world/item/ItemUseAnimation;"),
			VENDOR_METHOD + " already calls ItemStack#getUseAnimation; re-audit whether this patch is still needed");
	}

	@Test
	void vendorSchedulingIntegrationCallSitesAreTheOnlyBridgeIsEatingCallers() throws IOException {
		ClassNode scheduler = readClass(VENDOR_SCHEDULER);

		MethodNode scheduleRotation = method(scheduler, "schedulePlayerRotation", SCHEDULE_PLAYER_ROTATION_DESC);
		assertTrue(callsMethod(scheduleRotation, VENDOR_PLAYER_SETTINGS, "doNotRotateWhenEating", "()Z"),
			"schedulePlayerRotation must gate on PlayerSettings#doNotRotateWhenEating");
		assertTrue(callsMethod(scheduleRotation, VENDOR_BRIDGE, VENDOR_METHOD, VENDOR_METHOD_DESC),
			"schedulePlayerRotation must call Bridge#isEating");

		MethodNode beforeInteraction = method(scheduler, "beforeInteraction", BEFORE_INTERACTION_DESC);
		assertTrue(callsMethod(beforeInteraction, VENDOR_PLAYER_SETTINGS, "doNotRotateWhenEating", "()Z"),
			"beforeInteraction must gate on PlayerSettings#doNotRotateWhenEating");
		assertTrue(callsMethod(beforeInteraction, VENDOR_BRIDGE, VENDOR_METHOD, VENDOR_METHOD_DESC),
			"beforeInteraction must call Bridge#isEating");

		Set<String> callers = new HashSet<>();
		try (JarFile jar = vendorJar()) {
			Enumeration<JarEntry> entries = jar.entries();
			while (entries.hasMoreElements()) {
				JarEntry entry = entries.nextElement();
				if (!entry.getName().endsWith(".class")) {
					continue;
				}
				ClassNode node = new ClassNode();
				try (InputStream in = jar.getInputStream(entry)) {
					new ClassReader(in.readAllBytes()).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
				}
				for (MethodNode m : node.methods) {
					if (callsMethod(m, VENDOR_BRIDGE, VENDOR_METHOD, VENDOR_METHOD_DESC)) {
						callers.add(node.name + "#" + m.name);
					}
				}
			}
		}

		assertEquals(
			Set.of(
				VENDOR_SCHEDULER + "#schedulePlayerRotation",
				VENDOR_SCHEDULER + "#beforeInteraction"
			),
			callers,
			"Bridge#isEating call sites changed; re-audit every caller"
		);
	}

	@Test
	void ownMixinTargetsBridgeIsEatingAtHeadAndDelegatesToHelper() throws IOException {
		ClassNode own = readClass(OWN_MIXIN);
		AnnotationNode mixinAnn = annotation(own.visibleAnnotations, own.invisibleAnnotations, MIXIN_ANNOTATION);
		assertNotNull(mixinAnn, OWN_MIXIN + " must carry @Mixin");
		assertEquals(List.of(VENDOR_BRIDGE_NAME), listOf(value(mixinAnn, "targets")));
		assertEquals(Boolean.FALSE, value(mixinAnn, "remap"));

		MethodNode handler = method(own, OWN_HANDLER, OWN_HANDLER_DESC);
		assertTrue((handler.access & Opcodes.ACC_STATIC) != 0,
			OWN_HANDLER + " must be static because " + VENDOR_METHOD + " is static");

		AnnotationNode inject = annotation(handler.visibleAnnotations, handler.invisibleAnnotations, INJECT_ANNOTATION);
		assertNotNull(inject, OWN_HANDLER + " must carry @Inject");
		assertEquals(List.of(VENDOR_METHOD + VENDOR_METHOD_DESC), listOf(value(inject, "method")));
		assertEquals(Boolean.TRUE, value(inject, "cancellable"));

		List<?> ats = (List<?>) value(inject, "at");
		assertNotNull(ats, OWN_HANDLER + " must set @At");
		assertEquals(1, ats.size(), OWN_HANDLER + " must have one @At");
		assertEquals("HEAD", value((AnnotationNode) ats.get(0), "value"));

		assertTrue(callsMethod(handler, OWN_HELPER, "isConsuming", VENDOR_METHOD_DESC),
			OWN_HANDLER + " must delegate to LeawindConsumableCheck#isConsuming");
		assertTrue(callsMethod(handler, CIR, "setReturnValue", "(Ljava/lang/Object;)V"),
			OWN_HANDLER + " must return through CallbackInfoReturnable#setReturnValue");
	}

	private static boolean callsMethod(MethodNode method, String owner, String name, String desc) {
		for (AbstractInsnNode insn : method.instructions) {
			if (insn instanceof MethodInsnNode call
				&& owner.equals(call.owner) && name.equals(call.name) && desc.equals(call.desc)) {
				return true;
			}
		}
		return false;
	}

	private static boolean readsStaticField(MethodNode method, String owner, String name) {
		for (AbstractInsnNode insn : method.instructions) {
			if (insn instanceof FieldInsnNode field
				&& field.getOpcode() == Opcodes.GETSTATIC
				&& owner.equals(field.owner)
				&& name.equals(field.name)) {
				return true;
			}
		}
		return false;
	}

	private static JarFile vendorJar() throws IOException {
		URL url = LeawindEatingContractTest.class.getClassLoader().getResource(VENDOR_BRIDGE + ".class");
		assertNotNull(url, "Leawind's Third Person must be on the test classpath");
		assertEquals("jar", url.getProtocol(), "the vendor class must come from a jar");
		JarURLConnection connection = (JarURLConnection) url.openConnection();
		connection.setUseCaches(false);
		return connection.getJarFile();
	}

	private static JsonObject readVendorMetadata() throws IOException {
		try (JarFile jar = vendorJar()) {
			ZipEntry entry = jar.getEntry(FABRIC_MOD_JSON);
			assertNotNull(entry, "the Leawind's Third Person jar must declare " + FABRIC_MOD_JSON);
			try (InputStream in = jar.getInputStream(entry)) {
				return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			}
		}
	}

	private static ClassNode readClass(String internalName) throws IOException {
		try (InputStream in = LeawindEatingContractTest.class.getClassLoader()
			.getResourceAsStream(internalName + ".class")) {
			assertNotNull(in, internalName + " is not on the test classpath");
			ClassNode node = new ClassNode();
			new ClassReader(in.readAllBytes()).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
			return node;
		}
	}

	private static JsonObject readJson(String resource) throws IOException {
		try (InputStream in = LeawindEatingContractTest.class.getClassLoader().getResourceAsStream(resource)) {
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
