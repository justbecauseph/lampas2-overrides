package lampas2overrides.client.amecskeyname;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.JarURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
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
 * Contract tests for the Amecs Key Modifiers {@code 1.0.2+mc26.2-pre-2} off-thread {@code Font#width} guard. The
 * nested Amecs Key Modifiers jar inside the pinned Amecs bundle is read with ASM and Gson from the test runtime
 * classpath and never loaded.
 */
class AmecsKeyNameContractTest {

	private static final String MIXIN_CONFIG = "lampas2-overrides.amecskeyname.mixins.json";
	private static final String FABRIC_MOD_JSON = "fabric.mod.json";
	private static final String OWN_MIXIN = "lampas2overrides/client/amecskeyname/mixin/AmecsKeyMappingMixin";
	private static final String OWN_HANDLER = "lampas2$guardOffThreadFontWidth";
	private static final String OWN_HANDLER_DESC = "(Lnet/minecraft/client/gui/Font;"
		+ "Lnet/minecraft/network/chat/FormattedText;"
		+ "Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;)I";
	private static final String GUARD = "lampas2overrides/client/amecskeyname/AmecsKeyNameGuard";

	private static final String OUTER_MARKER_CLASS = "de/siphalor/amecs/Amecs.class";
	private static final String MIDDLE_NESTED_JAR = "META-INF/jars/amecs-api-legacy-1.8.3+mc26.2-pre-2.jar";
	private static final String INNER_NESTED_JAR = "META-INF/jars/amecs-key-modifiers-1.0.2+mc26.2-pre-2.jar";
	private static final String VENDOR_MIXIN_CONFIG = "amecs_key_modifiers.mixins.json";
	private static final String VENDOR_MIXIN = "de/siphalor/amecs/key_modifiers/impl/mixin/MixinKeyMapping";
	private static final String VENDOR_MIXIN_NAME = "de.siphalor.amecs.key_modifiers.impl.mixin.MixinKeyMapping";
	private static final String VENDOR_HANDLER = "getLocalizedName";
	private static final String VENDOR_HANDLER_DESC = "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V";

	private static final String KEY_MAPPING = "net/minecraft/client/KeyMapping";
	private static final String FONT = "net/minecraft/client/gui/Font";
	private static final String FONT_WIDTH_DESC = "(Lnet/minecraft/network/chat/FormattedText;)I";
	private static final String FONT_WIDTH_TARGET = "L" + FONT + ";width" + FONT_WIDTH_DESC;
	private static final String RENDER_SYSTEM = "com/mojang/blaze3d/systems/RenderSystem";

	private static final String MIXIN_ANNOTATION = "Lorg/spongepowered/asm/mixin/Mixin;";
	private static final String INJECT_ANNOTATION = "Lorg/spongepowered/asm/mixin/injection/Inject;";
	private static final String WRAP_OPERATION_ANNOTATION = "Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;";
	private static final String TARGET_HANDLER_ANNOTATION = "Lcom/bawnorton/mixinsquared/TargetHandler;";

	@Test
	void registersTheFeatureAsClientOnlyAndRequired() throws IOException {
		JsonObject config = readJson(MIXIN_CONFIG);
		assertTrue(config.get("required").getAsBoolean());
		assertEquals("lampas2overrides.client.amecskeyname.mixin", config.get("package").getAsString());
		assertEquals("lampas2overrides.client.amecskeyname.AmecsKeyNameMixinPlugin", config.get("plugin").getAsString());
		assertEquals(List.of("AmecsKeyMappingMixin"), jsonStrings(config.getAsJsonArray("client")));
		assertFalse(config.has("mixins"), "the Amecs key name mixin must not be common");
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
		assertFalse(metadata.getAsJsonObject("depends").has("amecs"), "amecs must stay optional");
		assertFalse(metadata.getAsJsonObject("depends").has("amecs_key_modifiers"),
			"amecs_key_modifiers must stay optional");
		assertEquals("1.0.2+mc26.2-pre-2",
			metadata.getAsJsonObject("suggests").get("amecs_key_modifiers").getAsString());
	}

	@Test
	void nestedAmecsKeyModifiersJarDeclaresTheGatedIdAndVersion() throws IOException {
		Map<String, byte[]> entries = readNestedKeyModifiersEntries(Set.of(FABRIC_MOD_JSON));
		JsonObject metadata = JsonParser.parseString(new String(entries.get(FABRIC_MOD_JSON), StandardCharsets.UTF_8))
			.getAsJsonObject();
		assertEquals("amecs_key_modifiers", metadata.get("id").getAsString());
		assertEquals("1.0.2+mc26.2-pre-2", metadata.get("version").getAsString());
		assertEquals(metadata.get("id").getAsString(), AmecsKeyNameMixinPlugin.MOD_ID);
		assertEquals(metadata.get("version").getAsString(), AmecsKeyNameMixinPlugin.AUDITED_VERSION);
	}

	@Test
	void vendorMixinIsClientAndListed() throws IOException {
		Map<String, byte[]> entries = readNestedKeyModifiersEntries(Set.of(VENDOR_MIXIN_CONFIG));
		JsonObject config = JsonParser.parseString(new String(entries.get(VENDOR_MIXIN_CONFIG), StandardCharsets.UTF_8))
			.getAsJsonObject();
		assertEquals("de.siphalor.amecs.key_modifiers.impl.mixin", config.get("package").getAsString());
		List<String> client = jsonStrings(config.getAsJsonArray("client"));
		assertTrue(client.contains("MixinKeyMapping"),
			VENDOR_MIXIN_CONFIG + " no longer lists MixinKeyMapping: " + client);
	}

	/**
	 * Upstream injects at TAIL of {@code KeyMapping#getTranslatedKeyMessage} and calls
	 * {@code Font#width(FormattedText)} once without checking {@code RenderSystem#isOnRenderThread}.
	 */
	@Test
	void vendorHandlerInjectsAtTailAndCallsFontWidthWithoutRenderThreadCheck() throws IOException {
		ClassNode vendor = readVendorMixin();
		AnnotationNode mixin = annotation(vendor.visibleAnnotations, vendor.invisibleAnnotations, MIXIN_ANNOTATION);
		assertNotNull(mixin, VENDOR_MIXIN + " must carry @Mixin");
		assertEquals(List.of(Type.getObjectType(KEY_MAPPING)), (List<?>) value(mixin, "value"));

		MethodNode handler = method(vendor, VENDOR_HANDLER, VENDOR_HANDLER_DESC);
		assertEquals(0, handler.access & Opcodes.ACC_STATIC, VENDOR_HANDLER + " became static");

		AnnotationNode inject = annotation(handler.visibleAnnotations, handler.invisibleAnnotations, INJECT_ANNOTATION);
		assertNotNull(inject, VENDOR_HANDLER + " is no longer an @Inject");
		assertEquals(List.of("getTranslatedKeyMessage"), listOf(value(inject, "method")));
		assertEquals(Boolean.TRUE, value(inject, "cancellable"));

		List<?> ats = (List<?>) value(inject, "at");
		assertNotNull(ats, VENDOR_HANDLER + " must set @At");
		assertEquals(1, ats.size(), VENDOR_HANDLER + " must have one @At");
		assertEquals("TAIL", value((AnnotationNode) ats.get(0), "value"));

		int fontWidthCalls = 0;
		boolean checksRenderThread = false;
		for (AbstractInsnNode insn : handler.instructions) {
			if (insn instanceof MethodInsnNode call) {
				if (FONT.equals(call.owner) && "width".equals(call.name) && FONT_WIDTH_DESC.equals(call.desc)) {
					fontWidthCalls++;
				}
				if (RENDER_SYSTEM.equals(call.owner) && "isOnRenderThread".equals(call.name)) {
					checksRenderThread = true;
				}
			}
		}
		assertEquals(1, fontWidthCalls, VENDOR_HANDLER + " must call Font#width(FormattedText)I exactly once");
		assertFalse(checksRenderThread,
			VENDOR_HANDLER + " appears to check RenderSystem.isOnRenderThread; re-audit whether this guard is needed");
	}

	@Test
	void ownMixinWrapsFontWidthInTheVendorHandlerAfterItIsMerged() throws IOException {
		ClassNode vendor = readVendorMixin();
		int vendorPriority = priority(vendor);

		ClassNode own = readClass(OWN_MIXIN);
		int ownPriority = priority(own);
		assertTrue(ownPriority > vendorPriority,
			"MixinSquared needs this mixin to apply after Amecs Key Modifiers': priority "
				+ ownPriority + " vs " + vendorPriority);

		AnnotationNode ownMixinAnn = annotation(own.visibleAnnotations, own.invisibleAnnotations, MIXIN_ANNOTATION);
		assertEquals(List.of(Type.getObjectType(KEY_MAPPING)), (List<?>) value(ownMixinAnn, "value"));
		assertEquals(Boolean.FALSE, value(ownMixinAnn, "remap"));

		MethodNode handler = method(own, OWN_HANDLER, OWN_HANDLER_DESC);
		assertEquals(0, handler.access & Opcodes.ACC_STATIC, OWN_HANDLER + " must be an instance method");

		AnnotationNode target = annotation(handler.visibleAnnotations, handler.invisibleAnnotations, TARGET_HANDLER_ANNOTATION);
		assertNotNull(target, OWN_HANDLER + " must carry @TargetHandler");
		assertEquals(VENDOR_MIXIN_NAME, value(target, "mixin"));
		assertEquals(VENDOR_HANDLER, value(target, "name"));
		assertEquals("handler", value(target, "prefix"), "an @Inject handler is merged with the handler prefix");

		AnnotationNode wrap = annotation(handler.visibleAnnotations, handler.invisibleAnnotations, WRAP_OPERATION_ANNOTATION);
		assertNotNull(wrap, OWN_HANDLER + " must carry @WrapOperation");
		assertEquals(List.of("@MixinSquared:Handler"), listOf(value(wrap, "method")));

		List<?> ats = (List<?>) value(wrap, "at");
		assertNotNull(ats, OWN_HANDLER + " must set @At");
		assertEquals(1, ats.size(), OWN_HANDLER + " must have one @At");
		AnnotationNode at = (AnnotationNode) ats.get(0);
		assertEquals("INVOKE", value(at, "value"));
		assertEquals(FONT_WIDTH_TARGET, value(at, "target"));

		assertTrue(callsMethod(handler, RENDER_SYSTEM, "isOnRenderThread", "()Z"),
			OWN_HANDLER + " must check RenderSystem#isOnRenderThread");
		assertTrue(callsMethod(handler, GUARD, "canMeasureWidth", "(ZZ)Z"),
			OWN_HANDLER + " must check AmecsKeyNameGuard#canMeasureWidth");
	}

	private static ClassNode readVendorMixin() throws IOException {
		String entryName = VENDOR_MIXIN + ".class";
		Map<String, byte[]> entries = readNestedKeyModifiersEntries(Set.of(entryName));
		byte[] bytecode = entries.get(entryName);
		assertNotNull(bytecode, INNER_NESTED_JAR + " must contain " + entryName);
		ClassNode node = new ClassNode();
		new ClassReader(bytecode).accept(node, 0);
		return node;
	}

	private static Map<String, byte[]> readNestedKeyModifiersEntries(Set<String> wanted) throws IOException {
		URL url = AmecsKeyNameContractTest.class.getClassLoader().getResource(OUTER_MARKER_CLASS);
		assertNotNull(url, "Amecs bundle must be on the test classpath");
		assertEquals("jar", url.getProtocol(), "the vendor class must come from a jar");
		JarURLConnection connection = (JarURLConnection) url.openConnection();
		connection.setUseCaches(false);
		byte[] middleBytes;
		try (var jar = connection.getJarFile()) {
			ZipEntry middleEntry = jar.getEntry(MIDDLE_NESTED_JAR);
			assertNotNull(middleEntry, "the Amecs bundle must nest " + MIDDLE_NESTED_JAR);
			try (InputStream in = jar.getInputStream(middleEntry)) {
				middleBytes = in.readAllBytes();
			}
		}

		byte[] innerBytes = extractZipEntry(middleBytes, INNER_NESTED_JAR);
		assertNotNull(innerBytes, MIDDLE_NESTED_JAR + " must nest " + INNER_NESTED_JAR);

		Map<String, byte[]> found = new HashMap<>();
		try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(innerBytes))) {
			ZipEntry entry;
			while ((entry = zis.getNextEntry()) != null) {
				if (wanted.contains(entry.getName())) {
					found.put(entry.getName(), zis.readAllBytes());
				}
			}
		}
		for (String name : wanted) {
			assertTrue(found.containsKey(name), INNER_NESTED_JAR + " must contain " + name);
		}
		return found;
	}

	private static byte[] extractZipEntry(byte[] zipBytes, String entryName) throws IOException {
		try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(zipBytes))) {
			ZipEntry entry;
			while ((entry = zis.getNextEntry()) != null) {
				if (entryName.equals(entry.getName())) {
					return zis.readAllBytes();
				}
			}
		}
		return null;
	}

	private static int priority(ClassNode node) {
		AnnotationNode mixin = annotation(node.visibleAnnotations, node.invisibleAnnotations, MIXIN_ANNOTATION);
		assertNotNull(mixin, node.name + " has no @Mixin");
		Object priority = value(mixin, "priority");
		return priority == null ? 1000 : (Integer) priority;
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

	private static ClassNode readClass(String internalName) throws IOException {
		try (InputStream in = AmecsKeyNameContractTest.class.getClassLoader().getResourceAsStream(internalName + ".class")) {
			assertNotNull(in, internalName + " is not on the test classpath");
			ClassNode node = new ClassNode();
			new ClassReader(in).accept(node, 0);
			return node;
		}
	}

	private static JsonObject readJson(String resource) throws IOException {
		try (InputStream in = AmecsKeyNameContractTest.class.getClassLoader().getResourceAsStream(resource)) {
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
