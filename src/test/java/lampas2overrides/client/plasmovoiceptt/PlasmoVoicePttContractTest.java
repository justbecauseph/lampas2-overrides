package lampas2overrides.client.plasmovoiceptt;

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
import java.util.Optional;
import java.util.jar.JarFile;
import java.util.zip.ZipEntry;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Contract tests for the Plasmo Voice {@code 2.2.2} default Push-to-Talk keybind override. The pinned Plasmo Voice jar
 * is read with ASM and Gson from the test runtime classpath and never loaded.
 */
class PlasmoVoicePttContractTest {

	private static final String MIXIN_CONFIG = "lampas2-overrides.plasmovoiceptt.mixins.json";
	private static final String FABRIC_MOD_JSON = "fabric.mod.json";
	private static final String OWN_MIXIN = "lampas2overrides/client/plasmovoiceptt/mixin/ConfigHotkeysMixin";
	private static final String OWN_HANDLER = "lampas2$defaultPttToV";
	private static final String OWN_HANDLER_DESC = "(I)I";
	private static final String OWN_HELPER = "lampas2overrides/client/plasmovoiceptt/PlasmoVoicePttDefault";

	private static final String VENDOR_CONFIG_HOTKEYS = "su/plo/voice/client/config/hotkey/ConfigHotkeys";
	private static final String VENDOR_CONFIG_HOTKEYS_NAME = "su.plo.voice.client.config.hotkey.ConfigHotkeys";
	private static final String VENDOR_HOTKEY_TYPE = "su/plo/voice/api/client/config/hotkey/Hotkey$Type";
	private static final String VENDOR_GET_OR_CREATE_DESC = "(I)Lsu/plo/voice/api/client/config/hotkey/Hotkey$Key;";
	private static final String VENDOR_REGISTER_DESC =
		"(Ljava/lang/String;Ljava/util/List;Ljava/lang/String;Z)Lsu/plo/voice/api/client/config/hotkey/Hotkey;";

	private static final String PTT_KEY_NAME = "key.plasmovoice.proximity.ptt";
	private static final String MUTE_MIC_KEY_NAME = "key.plasmovoice.general.mute_microphone";
	private static final int UPSTREAM_PTT_KEYCODE = 342;
	private static final int UPSTREAM_MUTE_KEYCODE = 77;
	private static final int EXPECTED_PTT_KEYCODE = 86;

	private static final String MIXIN_ANNOTATION = "Lorg/spongepowered/asm/mixin/Mixin;";
	private static final String MODIFY_CONSTANT_ANNOTATION = "Lorg/spongepowered/asm/mixin/injection/ModifyConstant;";

	@Test
	void registersTheFeatureAsClientOnlyAndRequired() throws IOException {
		JsonObject config = readJson(MIXIN_CONFIG);
		assertTrue(config.get("required").getAsBoolean());
		assertEquals("lampas2overrides.client.plasmovoiceptt.mixin", config.get("package").getAsString());
		assertEquals("lampas2overrides.client.plasmovoiceptt.PlasmoVoicePttMixinPlugin",
			config.get("plugin").getAsString());
		assertEquals(List.of("ConfigHotkeysMixin"), jsonStrings(config.getAsJsonArray("client")));
		assertFalse(config.has("mixins"), "the Plasmo Voice PTT mixin must not be common");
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
		assertFalse(metadata.getAsJsonObject("depends").has("plasmovoice"),
			"plasmovoice must stay optional");
		assertEquals("*", metadata.getAsJsonObject("suggests").get("plasmovoice").getAsString());
	}

	@Test
	void mixinPluginAppliesForAnyInstalledVersionAndStaysInertWhenAbsent() {
		PlasmoVoicePttMixinPlugin plugin = new PlasmoVoicePttMixinPlugin();
		assertFalse(plugin.resolve(Optional.empty()));
		assertFalse(plugin.shouldApplyMixin(VENDOR_CONFIG_HOTKEYS_NAME, OWN_MIXIN));

		assertTrue(plugin.resolve(Optional.of(PlasmoVoicePttMixinPlugin.AUDITED_VERSION)));
		assertTrue(plugin.shouldApplyMixin(VENDOR_CONFIG_HOTKEYS_NAME, OWN_MIXIN));

		assertTrue(plugin.resolve(Optional.of("2.3.0")));
		assertTrue(plugin.shouldApplyMixin(VENDOR_CONFIG_HOTKEYS_NAME, OWN_MIXIN));
	}

	@Test
	void defaultKeyCodeResolverRemapsOnlyLeftAltToV() {
		assertEquals(EXPECTED_PTT_KEYCODE, PlasmoVoicePttDefault.resolveDefaultKeyCode(UPSTREAM_PTT_KEYCODE));
		assertEquals(UPSTREAM_MUTE_KEYCODE, PlasmoVoicePttDefault.resolveDefaultKeyCode(UPSTREAM_MUTE_KEYCODE));
		assertEquals(EXPECTED_PTT_KEYCODE, PlasmoVoicePttDefault.resolveDefaultKeyCode(EXPECTED_PTT_KEYCODE));
		assertEquals(0, PlasmoVoicePttDefault.resolveDefaultKeyCode(0));
	}

	@Test
	void plasmoVoiceJarDeclaresTheAuditedIdAndVersion() throws IOException {
		JsonObject metadata = readVendorMetadata();
		assertEquals("plasmovoice", metadata.get("id").getAsString());
		assertEquals("2.2.2", metadata.get("version").getAsString());
		assertEquals(metadata.get("id").getAsString(), PlasmoVoicePttMixinPlugin.MOD_ID);
		assertEquals(metadata.get("version").getAsString(), PlasmoVoicePttMixinPlugin.AUDITED_VERSION);
	}

	@Test
	void vendorConfigHotkeysConstructorRegistersPttWith342OnceAndLeavesMuteAt77() throws IOException {
		ClassNode configHotkeys = readClass(VENDOR_CONFIG_HOTKEYS);
		assertEquals(0, configHotkeys.access & Opcodes.ACC_INTERFACE, VENDOR_CONFIG_HOTKEYS + " must be a class");

		MethodNode init = method(configHotkeys, "<init>", "()V");

		int count342 = 0;
		int count77 = 0;
		boolean sawPtt342 = false;
		boolean sawMute77 = false;
		String currentKeyName = null;

		for (AbstractInsnNode insn : init.instructions) {
			if (insn instanceof LdcInsnNode ldc && ldc.cst instanceof String s && s.startsWith("key.plasmovoice.")) {
				currentKeyName = s;
			} else if (insn instanceof IntInsnNode intInsn) {
				if (intInsn.getOpcode() == Opcodes.SIPUSH && intInsn.operand == UPSTREAM_PTT_KEYCODE) {
					count342++;
					if (PTT_KEY_NAME.equals(currentKeyName)) {
						sawPtt342 = true;
					}
				} else if (intInsn.getOpcode() == Opcodes.BIPUSH && intInsn.operand == UPSTREAM_MUTE_KEYCODE) {
					count77++;
					if (MUTE_MIC_KEY_NAME.equals(currentKeyName)) {
						sawMute77 = true;
					}
				}
			}
		}

		assertEquals(1, count342, "ConfigHotkeys#<init> must push constant 342 exactly once");
		assertTrue(sawPtt342, "constant 342 must belong to " + PTT_KEY_NAME);
		assertEquals(1, count77, "ConfigHotkeys#<init> must keep mute_microphone at 77");
		assertTrue(sawMute77, "constant 77 must belong to " + MUTE_MIC_KEY_NAME);

		assertTrue(callsMethod(init, VENDOR_HOTKEY_TYPE, "getOrCreate", VENDOR_GET_OR_CREATE_DESC),
			"ConfigHotkeys#<init> must resolve default keys through Hotkey$Type#getOrCreate");
		assertTrue(callsMethod(init, VENDOR_CONFIG_HOTKEYS, "register", VENDOR_REGISTER_DESC),
			"ConfigHotkeys#<init> must register default hotkeys through ConfigHotkeys#register");

		// User overrides from config/plasmovoice/client.toml are applied afterward via deserialize(Object).
		MethodNode deserialize = method(configHotkeys, "deserialize", "(Ljava/lang/Object;)V");
		assertNotNull(deserialize);
	}

	@Test
	void ownMixinTargetsConfigHotkeysInitConstant342AndDelegatesToHelper() throws IOException {
		ClassNode own = readClass(OWN_MIXIN);
		AnnotationNode mixinAnn = annotation(own.visibleAnnotations, own.invisibleAnnotations, MIXIN_ANNOTATION);
		assertNotNull(mixinAnn, OWN_MIXIN + " must carry @Mixin");
		assertEquals(List.of(VENDOR_CONFIG_HOTKEYS_NAME), listOf(value(mixinAnn, "targets")));
		assertEquals(Boolean.FALSE, value(mixinAnn, "remap"));

		MethodNode handler = method(own, OWN_HANDLER, OWN_HANDLER_DESC);
		assertTrue((handler.access & Opcodes.ACC_STATIC) != 0, OWN_HANDLER + " must be static");

		AnnotationNode modifyConstant = annotation(
			handler.visibleAnnotations, handler.invisibleAnnotations, MODIFY_CONSTANT_ANNOTATION);
		assertNotNull(modifyConstant, OWN_HANDLER + " must carry @ModifyConstant");
		assertEquals(List.of("<init>()V"), listOf(value(modifyConstant, "method")));

		List<?> constants = listOf(value(modifyConstant, "constant"));
		assertEquals(1, constants.size(), OWN_HANDLER + " must specify one @Constant");
		assertEquals(UPSTREAM_PTT_KEYCODE, value((AnnotationNode) constants.get(0), "intValue"));

		assertTrue(callsMethod(handler, OWN_HELPER, "resolveDefaultKeyCode", "(I)I"),
			OWN_HANDLER + " must delegate to PlasmoVoicePttDefault#resolveDefaultKeyCode");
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

	private static JarFile vendorJar() throws IOException {
		URL url = PlasmoVoicePttContractTest.class.getClassLoader()
			.getResource(VENDOR_CONFIG_HOTKEYS + ".class");
		assertNotNull(url, "Plasmo Voice must be on the test classpath");
		assertEquals("jar", url.getProtocol(), "the vendor class must come from a jar");
		JarURLConnection connection = (JarURLConnection) url.openConnection();
		connection.setUseCaches(false);
		return connection.getJarFile();
	}

	private static JsonObject readVendorMetadata() throws IOException {
		try (JarFile jar = vendorJar()) {
			ZipEntry entry = jar.getEntry(FABRIC_MOD_JSON);
			assertNotNull(entry, "the Plasmo Voice jar must declare " + FABRIC_MOD_JSON);
			try (InputStream in = jar.getInputStream(entry)) {
				return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			}
		}
	}

	private static ClassNode readClass(String internalName) throws IOException {
		try (InputStream in = PlasmoVoicePttContractTest.class.getClassLoader()
			.getResourceAsStream(internalName + ".class")) {
			assertNotNull(in, internalName + " is not on the test classpath");
			ClassNode node = new ClassNode();
			new ClassReader(in.readAllBytes()).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
			return node;
		}
	}

	private static JsonObject readJson(String resource) throws IOException {
		try (InputStream in = PlasmoVoicePttContractTest.class.getClassLoader().getResourceAsStream(resource)) {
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
