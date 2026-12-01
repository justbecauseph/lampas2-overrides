package lampas2overrides.client.trashslotsnap;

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

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Contract tests for the TrashSlot 26.2.0.3 snap re-resolution, read with ASM from the pinned TrashSlot jar on the test
 * classpath and from the compiled mixin.
 */
class TrashSlotSnapContractTest {

	private static final String MIXIN_CONFIG = "lampas2-overrides.trashslotsnap.mixins.json";
	private static final String MIXIN = "lampas2overrides/client/trashslotsnap/mixin/TrashSlotComponentMixin";
	private static final String COMPONENT = "net/blay09/mods/trashslot/client/gui/TrashSlotComponent";
	private static final String SETTINGS = "net/blay09/mods/trashslot/client/ContainerSettings";
	private static final String GET_X = "getAbsoluteSlotX";
	private static final String GET_Y = "getAbsoluteSlotY";

	@Test
	void registersTheFeatureAsClientOnlyAndRequired() throws IOException {
		JsonObject config = readJson(MIXIN_CONFIG);
		assertTrue(config.get("required").getAsBoolean());
		assertEquals("lampas2overrides.client.trashslotsnap.mixin", config.get("package").getAsString());
		assertEquals("lampas2overrides.client.trashslotsnap.TrashSlotSnapMixinPlugin", config.get("plugin").getAsString());
		assertEquals(List.of("TrashSlotComponentMixin"), strings(config.get("client")));
		assertFalse(config.has("mixins"), "the TrashSlot mixin must not be common");
		assertEquals(1, config.getAsJsonObject("injectors").get("defaultRequire").getAsInt());

		JsonObject registered = null;
		for (JsonElement entry : ownModJson().getAsJsonArray("mixins")) {
			if (entry.isJsonObject() && MIXIN_CONFIG.equals(entry.getAsJsonObject().get("config").getAsString())) {
				registered = entry.getAsJsonObject();
			}
		}
		assertNotNull(registered, MIXIN_CONFIG + " must be registered in fabric.mod.json");
		assertEquals("client", registered.get("environment").getAsString());
	}

	@Test
	void pinnedJarIsTheAuditedRelease() throws IOException {
		JsonObject metadata = modJson(TrashSlotSnapMixinPlugin.MOD_ID);
		assertEquals(TrashSlotSnapMixinPlugin.AUDITED_VERSION, metadata.get("version").getAsString());
	}

	@Test
	void componentReadsTheSavedPositionOnlyThroughTheTwoWrappedGetters() throws IOException {
		ClassNode component = readClass(COMPONENT);
		MethodNode getX = method(component, GET_X, "()I");
		MethodNode getY = method(component, GET_Y, "()I");
		assertTrue((getX.access & Opcodes.ACC_PRIVATE) != 0 && (getY.access & Opcodes.ACC_PRIVATE) != 0);
		assertEquals(List.of("getSlotX"), settingsReads(getX));
		assertEquals(List.of("getSlotY"), settingsReads(getY));
		// No other member reads the saved offset, so wrapping the two getters covers drawing, hit-testing and dragging.
		for (MethodNode method : component.methods) {
			if (method != getX && method != getY) {
				assertEquals(List.of(), settingsReads(method), method.name + method.desc + " reads the saved offset directly");
			}
		}
	}

	@Test
	void shadowedFieldsMatchTheComponent() throws IOException {
		ClassNode component = readClass(COMPONENT);
		assertField(component, "layout", "Lnet/blay09/mods/trashslot/api/layout/TrashContainerLayout;");
		assertField(component, "settings", "L" + SETTINGS + ";");
		assertField(component, "context", "Lnet/blay09/mods/trashslot/api/layout/TrashSlotContainerContext;");
	}

	@Test
	void mixinWrapsBothGettersOnTheComponent() throws IOException {
		ClassNode mixin = readClass(MIXIN);
		AnnotationNode target = annotation(mixin.invisibleAnnotations, "Lorg/spongepowered/asm/mixin/Mixin;");
		assertEquals(List.of(Type.getObjectType(COMPONENT)), annotationValue(target, "value"));
		assertEquals(Boolean.FALSE, annotationValue(target, "remap"));

		List<String> wrapped = new ArrayList<>();
		for (MethodNode method : mixin.methods) {
			String modifyReturnValue = "Lcom/llamalad7/mixinextras/injector/ModifyReturnValue;";
			AnnotationNode wrap = annotation(method.visibleAnnotations, modifyReturnValue);
			if (wrap == null) {
				wrap = annotation(method.invisibleAnnotations, modifyReturnValue);
			}
			if (wrap != null) {
				assertEquals("(I)I", method.desc);
				@SuppressWarnings("unchecked")
				List<String> targets = (List<String>) annotationValue(wrap, "method");
				wrapped.addAll(targets);
			}
		}
		assertEquals(List.of(GET_X, GET_Y), wrapped);
	}

	private static List<String> settingsReads(MethodNode method) {
		List<String> reads = new ArrayList<>();
		for (AbstractInsnNode insn : method.instructions) {
			if (insn instanceof MethodInsnNode call && call.owner.equals(SETTINGS)
				&& (call.name.equals("getSlotX") || call.name.equals("getSlotY"))) {
				reads.add(call.name);
			}
		}
		return reads;
	}

	private static void assertField(ClassNode owner, String name, String descriptor) {
		for (FieldNode field : owner.fields) {
			if (field.name.equals(name)) {
				assertEquals(descriptor, field.desc, owner.name + "." + name);
				assertTrue((field.access & Opcodes.ACC_FINAL) != 0, owner.name + "." + name + " must be final for @Final");
				return;
			}
		}
		throw new AssertionError(owner.name + "." + name + " is not declared");
	}

	private static MethodNode method(ClassNode owner, String name, String descriptor) {
		for (MethodNode method : owner.methods) {
			if (method.name.equals(name) && method.desc.equals(descriptor)) {
				return method;
			}
		}
		throw new AssertionError(owner.name + "." + name + descriptor + " is not declared");
	}

	private static AnnotationNode annotation(List<AnnotationNode> annotations, String descriptor) {
		if (annotations != null) {
			for (AnnotationNode annotation : annotations) {
				if (annotation.desc.equals(descriptor)) {
					return annotation;
				}
			}
		}
		return null;
	}

	private static Object annotationValue(AnnotationNode annotation, String key) {
		assertNotNull(annotation);
		for (int i = 0; i < annotation.values.size(); i += 2) {
			if (annotation.values.get(i).equals(key)) {
				return annotation.values.get(i + 1);
			}
		}
		throw new AssertionError(annotation.desc + " has no " + key);
	}

	private static List<String> strings(JsonElement array) {
		List<String> found = new ArrayList<>();
		for (JsonElement element : array.getAsJsonArray()) {
			found.add(element.getAsString());
		}
		return found;
	}

	private static ClassNode readClass(String internalName) throws IOException {
		try (InputStream input = TrashSlotSnapContractTest.class.getClassLoader()
			.getResourceAsStream(internalName + ".class")) {
			assertNotNull(input, internalName + " must be on the test classpath");
			ClassNode node = new ClassNode();
			new ClassReader(input.readAllBytes()).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
			return node;
		}
	}

	private static JsonObject ownModJson() throws IOException {
		return modJson("lampas2-overrides");
	}

	/** The fabric.mod.json on the test classpath whose id is {@code modId}; several jars carry one. */
	private static JsonObject modJson(String modId) throws IOException {
		Enumeration<URL> resources = TrashSlotSnapContractTest.class.getClassLoader().getResources("fabric.mod.json");
		while (resources.hasMoreElements()) {
			try (InputStream in = resources.nextElement().openStream()) {
				JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
				if (json.has("id") && modId.equals(json.get("id").getAsString())) {
					return json;
				}
			}
		}
		throw new AssertionError("no fabric.mod.json with id " + modId + " on the test classpath");
	}

	private static JsonObject readJson(String resource) throws IOException {
		try (InputStream in = TrashSlotSnapContractTest.class.getClassLoader().getResourceAsStream(resource)) {
			assertNotNull(in, "Missing " + resource + " on the test classpath");
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		}
	}
}
