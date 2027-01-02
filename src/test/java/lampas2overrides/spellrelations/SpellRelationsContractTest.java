package lampas2overrides.spellrelations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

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
 * Contract tests for the Spell Engine hostile-ownable relation fix. The pinned Spell Engine jar is on the test runtime
 * classpath and is read with ASM and Gson, never loaded.
 */
class SpellRelationsContractTest {

	private static final String VENDOR_RELATIONS = "net/spell_engine/internals/target/EntityRelations";
	private static final String GET_RELATION_DESC =
		"(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/Entity;)Lnet/spell_engine/internals/target/EntityRelation;";
	private static final String OWNER_UUID_DESC =
		"(Lnet/minecraft/world/entity/OwnableEntity;)Ljava/util/UUID;";

	private static final String OWN_MIXIN = "lampas2overrides/spellrelations/mixin/EntityRelationsMixin";
	private static final String OWN_CONFIG = "lampas2-overrides.spellrelations.mixins.json";

	private static final String MIXIN_ANNOTATION = "Lorg/spongepowered/asm/mixin/Mixin;";
	private static final String WRAP_OPERATION_ANNOTATION =
		"Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;";

	@Test
	void vendorEntityRelationsMatchesAuditedContract() throws IOException {
		ClassNode relations = classNode(VENDOR_RELATIONS);
		MethodNode getRelation = method(relations, "getRelation", GET_RELATION_DESC);
		assertNotNull(getRelation, VENDOR_RELATIONS + " has no getRelation" + GET_RELATION_DESC);
		assertTrue((getRelation.access & Opcodes.ACC_STATIC) != 0, "getRelation must be static");
		assertEquals(1, countCalls(getRelation, VENDOR_RELATIONS, "ownerUuid", OWNER_UUID_DESC),
			"getRelation call count to EntityRelations#ownerUuid");
	}

	@Test
	void ownMixinTargetsAndRegistrationMatchContract() throws IOException {
		ClassNode own = classNode(OWN_MIXIN);
		AnnotationNode mixin = annotation(own.invisibleAnnotations, MIXIN_ANNOTATION);
		if (mixin == null) {
			mixin = annotation(own.visibleAnnotations, MIXIN_ANNOTATION);
		}
		assertNotNull(mixin, OWN_MIXIN + " has no @Mixin");
		assertEquals(List.of("net.spell_engine.internals.target.EntityRelations"), value(mixin, "targets"));

		MethodNode wrapHandler = own.methods.stream()
			.filter(m -> annotation(m.visibleAnnotations, WRAP_OPERATION_ANNOTATION) != null)
			.findFirst().orElse(null);
		assertNotNull(wrapHandler, OWN_MIXIN + " has no @WrapOperation method");
		assertTrue((wrapHandler.access & Opcodes.ACC_STATIC) != 0,
			"@WrapOperation handler on static target must be static");

		AnnotationNode wrapOp = annotation(wrapHandler.visibleAnnotations, WRAP_OPERATION_ANNOTATION);
		assertEquals(List.of("getRelation" + GET_RELATION_DESC), value(wrapOp, "method"));
		AnnotationNode wrapAt = singleAt(value(wrapOp, "at"));
		assertEquals("INVOKE", value(wrapAt, "value"));
		assertEquals("L" + VENDOR_RELATIONS + ";ownerUuid" + OWNER_UUID_DESC, value(wrapAt, "target"));

		JsonObject config = json(OWN_CONFIG);
		assertEquals("lampas2overrides.spellrelations.SpellRelationsMixinPlugin", config.get("plugin").getAsString());
		assertEquals("JAVA_25", config.get("compatibilityLevel").getAsString());
		assertTrue(config.getAsJsonArray("mixins").toString().contains("EntityRelationsMixin"));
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
