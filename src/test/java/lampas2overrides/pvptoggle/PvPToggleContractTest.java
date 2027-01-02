package lampas2overrides.pvptoggle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Contract tests for the PvP Toggle tameable-protection guard. The pinned PvP Toggle jar is on the test runtime
 * classpath and is read with ASM and Gson, never loaded.
 */
class PvPToggleContractTest {

	private static final String VENDOR_CORE = "vilantious/pvptoggle/PvPToggleCore";
	private static final String VENDOR_LIVING_MIXIN = "vilantious/pvptoggle/mixin/LivingEntityMixin";
	private static final String IS_NOT_VALID_TAMEABLE_DESC =
		"(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/server/level/ServerPlayer;)Z";

	private static final String OWN_MIXIN = "lampas2overrides/pvptoggle/mixin/PvPToggleCoreMixin";
	private static final String OWN_CONFIG = "lampas2-overrides.pvptoggle.mixins.json";

	private static final String MIXIN_ANNOTATION = "Lorg/spongepowered/asm/mixin/Mixin;";
	private static final String INJECT_ANNOTATION = "Lorg/spongepowered/asm/mixin/injection/Inject;";

	@Test
	void auditedVersionIsTheJarOnTheClasspath() throws IOException {
		Pattern id = Pattern.compile("\"id\"\\s*:\\s*\"pvptoggle\"");
		Pattern version = Pattern.compile("\"version\"\\s*:\\s*\"([^\"]+)\"");
		Enumeration<URL> mods = getClass().getClassLoader().getResources("fabric.mod.json");
		List<String> versions = new ArrayList<>();
		while (mods.hasMoreElements()) {
			try (InputStream in = mods.nextElement().openStream()) {
				String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
				if (id.matcher(text).find()) {
					Matcher m = version.matcher(text);
					assertTrue(m.find(), "PvP Toggle fabric.mod.json has no version");
					versions.add(m.group(1));
				}
			}
		}
		assertEquals(List.of(PvPToggleMixinPlugin.AUDITED_VERSION), versions,
			"PvP Toggle versions on the test classpath");
	}

	@Test
	void vendorPvPToggleCoreAndLivingEntityMixinMatchAuditedContract() throws IOException {
		ClassNode core = classNode(VENDOR_CORE);
		MethodNode isNotValid = method(core, "isNotValidTameable", IS_NOT_VALID_TAMEABLE_DESC);
		assertNotNull(isNotValid, VENDOR_CORE + " has no isNotValidTameable" + IS_NOT_VALID_TAMEABLE_DESC);
		assertTrue((isNotValid.access & Opcodes.ACC_STATIC) != 0, "isNotValidTameable must be static");

		boolean checksOwnable = false;
		for (AbstractInsnNode insn : isNotValid.instructions) {
			if (insn instanceof TypeInsnNode type
				&& insn.getOpcode() == Opcodes.INSTANCEOF
				&& "net/minecraft/world/entity/OwnableEntity".equals(type.desc)) {
				checksOwnable = true;
			}
		}
		assertTrue(checksOwnable, "isNotValidTameable no longer checks instanceof OwnableEntity");

		ClassNode livingMixin = classNode(VENDOR_LIVING_MIXIN);
		MethodNode protect = livingMixin.methods.stream()
			.filter(m -> m.name.equals("protectTameables"))
			.findFirst().orElse(null);
		assertNotNull(protect, VENDOR_LIVING_MIXIN + " has no protectTameables");
		assertEquals(1, countCalls(protect, VENDOR_CORE, "isNotValidTameable", IS_NOT_VALID_TAMEABLE_DESC),
			"protectTameables call count to PvPToggleCore#isNotValidTameable");

		MethodNode flag = livingMixin.methods.stream()
			.filter(m -> m.name.equals("flagPlayer"))
			.findFirst().orElse(null);
		assertNotNull(flag, VENDOR_LIVING_MIXIN + " has no flagPlayer");
		assertEquals(1, countCalls(flag, VENDOR_CORE, "isNotValidTameable", IS_NOT_VALID_TAMEABLE_DESC),
			"flagPlayer call count to PvPToggleCore#isNotValidTameable");
	}

	@Test
	void ownMixinTargetsAndRegistrationMatchContract() throws IOException {
		ClassNode own = classNode(OWN_MIXIN);
		AnnotationNode mixin = annotation(own.invisibleAnnotations, MIXIN_ANNOTATION);
		if (mixin == null) {
			mixin = annotation(own.visibleAnnotations, MIXIN_ANNOTATION);
		}
		assertNotNull(mixin, OWN_MIXIN + " has no @Mixin");
		assertEquals(List.of("vilantious.pvptoggle.PvPToggleCore"), value(mixin, "targets"));

		MethodNode injectHandler = own.methods.stream()
			.filter(m -> annotation(m.visibleAnnotations, INJECT_ANNOTATION) != null)
			.findFirst().orElse(null);
		assertNotNull(injectHandler, OWN_MIXIN + " has no @Inject method");
		assertTrue((injectHandler.access & Opcodes.ACC_STATIC) != 0,
			"@Inject handler on a static target must be static");

		AnnotationNode inject = annotation(injectHandler.visibleAnnotations, INJECT_ANNOTATION);
		assertEquals(List.of("isNotValidTameable" + IS_NOT_VALID_TAMEABLE_DESC), value(inject, "method"));
		assertEquals(Boolean.TRUE, value(inject, "cancellable"));
		AnnotationNode injectAt = singleAt(value(inject, "at"));
		assertEquals("HEAD", value(injectAt, "value"));

		JsonObject config = json(OWN_CONFIG);
		assertEquals("lampas2overrides.pvptoggle.PvPToggleMixinPlugin", config.get("plugin").getAsString());
		assertEquals("JAVA_25", config.get("compatibilityLevel").getAsString());
		assertTrue(config.getAsJsonArray("mixins").toString().contains("PvPToggleCoreMixin"));
		assertEquals(1, config.getAsJsonObject("injectors").get("defaultRequire").getAsInt());

		JsonObject fabric = json("fabric.mod.json");
		JsonArray registeredMixins = fabric.getAsJsonArray("mixins");
		boolean found = false;
		for (JsonElement element : registeredMixins) {
			JsonObject obj = element.isJsonObject() ? element.getAsJsonObject() : null;
			if (obj != null && OWN_CONFIG.equals(obj.get("config").getAsString())) {
				found = true;
				assertFalse(obj.has("environment"), OWN_CONFIG + " must be common-side");
			}
		}
		assertTrue(found, OWN_CONFIG + " must be registered in fabric.mod.json");
		assertEquals("*", fabric.getAsJsonObject("suggests").get("pvptoggle").getAsString());
	}

	@Test
	void guardHandlesNullSafely() {
		assertFalse(PvPToggleTameableGuard.isNotPlayerTameable(null));
	}

	private static int countCalls(MethodNode method, String owner, String name, String desc) {
		int count = 0;
		for (AbstractInsnNode insn : method.instructions) {
			if (insn instanceof MethodInsnNode call
				&& owner.equals(call.owner)
				&& name.equals(call.name)
				&& desc.equals(call.desc)) {
				count++;
			}
		}
		return count;
	}

	private static AnnotationNode singleAt(Object rawAt) {
		if (rawAt instanceof List<?> list) {
			assertEquals(1, list.size(), "@At count");
			return (AnnotationNode) list.getFirst();
		}
		return (AnnotationNode) rawAt;
	}

	private ClassNode classNode(String internalName) throws IOException {
		try (InputStream in = getClass().getClassLoader().getResourceAsStream(internalName + ".class")) {
			assertNotNull(in, internalName + " is not on the test classpath");
			ClassNode node = new ClassNode();
			new ClassReader(in).accept(node, ClassReader.SKIP_FRAMES);
			return node;
		}
	}

	private JsonObject json(String resource) throws IOException {
		try (InputStream in = getClass().getClassLoader().getResourceAsStream(resource)) {
			assertNotNull(in, resource + " is not on the test classpath");
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		}
	}

	private static MethodNode method(ClassNode node, String name, String desc) {
		return node.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals(desc)).findFirst().orElse(null);
	}

	private static AnnotationNode annotation(List<AnnotationNode> annotations, String desc) {
		if (annotations == null) {
			return null;
		}
		return annotations.stream().filter(a -> a.desc.equals(desc)).findFirst().orElse(null);
	}

	private static Object value(AnnotationNode annotation, String key) {
		if (annotation.values == null) {
			return null;
		}
		for (int i = 0; i < annotation.values.size(); i += 2) {
			if (key.equals(annotation.values.get(i))) {
				return annotation.values.get(i + 1);
			}
		}
		return null;
	}
}
