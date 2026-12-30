package lampas2overrides.client.amecsdeprecation;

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
 * Contract tests for the Amecs Core Legacy API {@code 1.8.3+mc26.2-pre-2} deprecation-log suppression. The nested
 * {@code amecs-api-legacy} jar inside the pinned Amecs bundle is read with ASM and Gson from the test runtime classpath
 * and never loaded.
 */
class AmecsDeprecationContractTest {

	private static final String MIXIN_CONFIG = "lampas2-overrides.amecsdeprecation.mixins.json";
	private static final String FABRIC_MOD_JSON = "fabric.mod.json";
	private static final String OWN_MIXIN = "lampas2overrides/client/amecsdeprecation/mixin/AmecsLegacyDeprecationEmitterMixin";
	private static final String OWN_HANDLER = "lampas2$suppressDeprecationLog";
	private static final String OWN_HANDLER_DESC = "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";

	private static final String OUTER_MARKER_CLASS = "de/siphalor/amecs/Amecs.class";
	private static final String NESTED_LEGACY_JAR = "META-INF/jars/amecs-api-legacy-1.8.3+mc26.2-pre-2.jar";
	private static final String VENDOR_EMITTER = "de/siphalor/amecs/impl/AmecsLegacyDeprecationEmitter";
	private static final String VENDOR_EMITTER_NAME = "de.siphalor.amecs.impl.AmecsLegacyDeprecationEmitter";
	private static final String VENDOR_METHOD = "invoke";
	private static final String VENDOR_METHOD_DESC = "()V";

	private static final String LOG4J_LOGGER = "org/apache/logging/log4j/Logger";
	private static final String RUNTIME_EXCEPTION = "java/lang/RuntimeException";

	private static final String MIXIN_ANNOTATION = "Lorg/spongepowered/asm/mixin/Mixin;";
	private static final String INJECT_ANNOTATION = "Lorg/spongepowered/asm/mixin/injection/Inject;";

	@Test
	void registersTheFeatureAsClientOnlyAndRequired() throws IOException {
		JsonObject config = readJson(MIXIN_CONFIG);
		assertTrue(config.get("required").getAsBoolean());
		assertEquals("lampas2overrides.client.amecsdeprecation.mixin", config.get("package").getAsString());
		assertEquals("lampas2overrides.client.amecsdeprecation.AmecsDeprecationMixinPlugin",
			config.get("plugin").getAsString());
		assertEquals(List.of("AmecsLegacyDeprecationEmitterMixin"), jsonStrings(config.getAsJsonArray("client")));
		assertFalse(config.has("mixins"), "the Amecs deprecation mixin must not be common");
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
		assertFalse(metadata.getAsJsonObject("depends").has("amecsapi"), "amecsapi must stay optional");
		assertEquals("1.8.3+mc26.2-pre-2",
			metadata.getAsJsonObject("suggests").get("amecsapi").getAsString());
	}

	@Test
	void nestedAmecsApiLegacyJarDeclaresTheGatedIdAndVersion() throws IOException {
		Map<String, byte[]> entries = readNestedLegacyEntries(Set.of(FABRIC_MOD_JSON));
		JsonObject metadata = JsonParser.parseString(new String(entries.get(FABRIC_MOD_JSON), StandardCharsets.UTF_8))
			.getAsJsonObject();
		assertEquals("amecsapi", metadata.get("id").getAsString());
		assertEquals("1.8.3+mc26.2-pre-2", metadata.get("version").getAsString());
		assertEquals(metadata.get("id").getAsString(), AmecsDeprecationMixinPlugin.MOD_ID);
		assertEquals(metadata.get("version").getAsString(), AmecsDeprecationMixinPlugin.AUDITED_VERSION);
	}

	@Test
	void vendorEmitterInvokeLogsSyntheticRuntimeExceptionAtErrorAndWarn() throws IOException {
		ClassNode vendor = readVendorEmitter();
		assertEquals(0, vendor.access & Opcodes.ACC_INTERFACE, VENDOR_EMITTER + " must be a class");

		MethodNode invoke = method(vendor, VENDOR_METHOD, VENDOR_METHOD_DESC);
		assertTrue((invoke.access & Opcodes.ACC_STATIC) != 0, VENDOR_METHOD + " must be static");

		boolean allocatesRuntimeException = false;
		boolean logsError = false;
		boolean logsWarn = false;
		for (AbstractInsnNode insn : invoke.instructions) {
			if (insn instanceof TypeInsnNode typeInsn
				&& typeInsn.getOpcode() == Opcodes.NEW
				&& RUNTIME_EXCEPTION.equals(typeInsn.desc)) {
				allocatesRuntimeException = true;
			}
			if (insn instanceof MethodInsnNode call && LOG4J_LOGGER.equals(call.owner)) {
				if ("error".equals(call.name)) {
					logsError = true;
				}
				if ("warn".equals(call.name)) {
					logsWarn = true;
				}
			}
		}
		assertTrue(allocatesRuntimeException,
			VENDOR_EMITTER + "#" + VENDOR_METHOD + " no longer allocates RuntimeException; re-audit");
		assertTrue(logsError, VENDOR_EMITTER + "#" + VENDOR_METHOD + " no longer calls Logger#error; re-audit");
		assertTrue(logsWarn, VENDOR_EMITTER + "#" + VENDOR_METHOD + " no longer calls Logger#warn; re-audit");
	}

	@Test
	void ownMixinCancelsEmitterInvokeAtHead() throws IOException {
		ClassNode own = readClass(OWN_MIXIN);
		AnnotationNode mixinAnn = annotation(own.visibleAnnotations, own.invisibleAnnotations, MIXIN_ANNOTATION);
		assertNotNull(mixinAnn, OWN_MIXIN + " must carry @Mixin");
		assertEquals(List.of(VENDOR_EMITTER_NAME), listOf(value(mixinAnn, "targets")));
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
	}

	private static ClassNode readVendorEmitter() throws IOException {
		String entryName = VENDOR_EMITTER + ".class";
		Map<String, byte[]> entries = readNestedLegacyEntries(Set.of(entryName));
		byte[] bytecode = entries.get(entryName);
		assertNotNull(bytecode, NESTED_LEGACY_JAR + " must contain " + entryName);
		ClassNode node = new ClassNode();
		new ClassReader(bytecode).accept(node, 0);
		return node;
	}

	private static Map<String, byte[]> readNestedLegacyEntries(Set<String> wanted) throws IOException {
		URL url = AmecsDeprecationContractTest.class.getClassLoader().getResource(OUTER_MARKER_CLASS);
		assertNotNull(url, "Amecs bundle must be on the test classpath");
		assertEquals("jar", url.getProtocol(), "the vendor class must come from a jar");
		JarURLConnection connection = (JarURLConnection) url.openConnection();
		connection.setUseCaches(false);
		byte[] legacyBytes;
		try (var jar = connection.getJarFile()) {
			ZipEntry legacyEntry = jar.getEntry(NESTED_LEGACY_JAR);
			assertNotNull(legacyEntry, "the Amecs bundle must nest " + NESTED_LEGACY_JAR);
			try (InputStream in = jar.getInputStream(legacyEntry)) {
				legacyBytes = in.readAllBytes();
			}
		}

		Map<String, byte[]> found = new HashMap<>();
		try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(legacyBytes))) {
			ZipEntry entry;
			while ((entry = zis.getNextEntry()) != null) {
				if (wanted.contains(entry.getName())) {
					found.put(entry.getName(), zis.readAllBytes());
				}
			}
		}
		for (String name : wanted) {
			assertTrue(found.containsKey(name), NESTED_LEGACY_JAR + " must contain " + name);
		}
		return found;
	}

	private static ClassNode readClass(String internalName) throws IOException {
		try (InputStream in = AmecsDeprecationContractTest.class.getClassLoader()
			.getResourceAsStream(internalName + ".class")) {
			assertNotNull(in, internalName + " is not on the test classpath");
			ClassNode node = new ClassNode();
			new ClassReader(in).accept(node, 0);
			return node;
		}
	}

	private static JsonObject readJson(String resource) throws IOException {
		try (InputStream in = AmecsDeprecationContractTest.class.getClassLoader().getResourceAsStream(resource)) {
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
