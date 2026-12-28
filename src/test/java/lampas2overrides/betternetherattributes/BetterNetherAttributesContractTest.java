package lampas2overrides.betternetherattributes;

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
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Contract tests for the BetterNether 26.201.7 entity attribute registration fix. The pinned BetterNether jar is on the test
 * runtime classpath and is read with ASM and Gson, never loaded.
 */
class BetterNetherAttributesContractTest {

	private static final String VENDOR_ENTITIES = "org/betterx/betternether/registry/NetherEntities";
	private static final String VENDOR_NAGA_PROJECTILE = "org/betterx/betternether/entity/EntityNagaProjectile";
	private static final String VENDOR_ATTR_MIXIN = "org/betterx/betternether/mixin/common/DefaultAttributeRegistryMixin";
	private static final String VENDOR_CONFIG = "betternether.mixins.common.json";

	private static final String REGISTER_DESC = "()V";
	private static final String REGISTER_LIVING_DESC =
		"(Ljava/lang/String;Lnet/minecraft/world/entity/EntityType;)V";
	private static final String REGISTER_SUPPLIER_DESC =
		"(Ljava/lang/String;Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/entity/ai/attributes/AttributeSupplier;)V";

	private static final String OWN_MIXIN = "lampas2overrides/betternetherattributes/mixin/NetherEntitiesMixin";
	private static final String OWN_CONFIG = "lampas2-overrides.betternetherattributes.mixins.json";

	private static final String MIXIN_ANNOTATION = "Lorg/spongepowered/asm/mixin/Mixin;";
	private static final String REDIRECT_ANNOTATION = "Lorg/spongepowered/asm/mixin/injection/Redirect;";

	@Test
	void auditedVersionIsTheJarOnTheClasspath() throws IOException {
		Pattern id = Pattern.compile("\"id\"\\s*:\\s*\"betternether\"");
		Pattern version = Pattern.compile("\"version\"\\s*:\\s*\"([^\"]+)\"");
		Enumeration<URL> mods = getClass().getClassLoader().getResources("fabric.mod.json");
		List<String> versions = new ArrayList<>();
		while (mods.hasMoreElements()) {
			try (InputStream in = mods.nextElement().openStream()) {
				String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
				if (id.matcher(text).find()) {
					Matcher m = version.matcher(text);
					assertTrue(m.find(), "BetterNether's fabric.mod.json has no version");
					versions.add(m.group(1));
				}
			}
		}
		assertEquals(List.of(BetterNetherAttributesMixinPlugin.AUDITED_VERSION), versions, "BetterNether versions on the test classpath");
	}

	@Test
	void nagaProjectileIsAMobRegisteredIntoPrivateAttributesMap() throws IOException {
		ClassNode projectile = classNode(VENDOR_NAGA_PROJECTILE);
		assertEquals("net/minecraft/world/entity/Mob", projectile.superName,
			"EntityNagaProjectile no longer extends Mob; re-audit whether it is still a LivingEntity");

		ClassNode entities = classNode(VENDOR_ENTITIES);

		MethodNode register = method(entities, "register", REGISTER_DESC);
		assertNotNull(register, VENDOR_ENTITIES + " has no register()V");
		boolean registersNagaProjectile = false;
		boolean sawNagaLiteral = false;
		for (AbstractInsnNode insn : register.instructions) {
			if (insn instanceof LdcInsnNode ldc && "naga_projectile".equals(ldc.cst)) {
				sawNagaLiteral = true;
			} else if (sawNagaLiteral && insn instanceof MethodInsnNode call
				&& VENDOR_ENTITIES.equals(call.owner)
				&& "registerEntity".equals(call.name)
				&& REGISTER_LIVING_DESC.equals(call.desc)) {
				registersNagaProjectile = true;
				break;
			}
		}
		assertTrue(registersNagaProjectile, "NetherEntities#register() no longer calls registerEntity(\"naga_projectile\", NAGA_PROJECTILE)");

		MethodNode registerLiving = method(entities, "registerEntity", REGISTER_LIVING_DESC);
		assertNotNull(registerLiving, VENDOR_ENTITIES + " has no registerEntity" + REGISTER_LIVING_DESC);
		boolean delegatesToThreeArg = false;
		for (AbstractInsnNode insn : registerLiving.instructions) {
			if (insn instanceof MethodInsnNode call
				&& VENDOR_ENTITIES.equals(call.owner)
				&& "registerEntity".equals(call.name)
				&& REGISTER_SUPPLIER_DESC.equals(call.desc)) {
				delegatesToThreeArg = true;
				break;
			}
		}
		assertTrue(delegatesToThreeArg, "registerEntity(String, EntityType) no longer delegates to registerEntity(String, EntityType, AttributeSupplier)");

		MethodNode registerSupplier = method(entities, "registerEntity", REGISTER_SUPPLIER_DESC);
		assertNotNull(registerSupplier, VENDOR_ENTITIES + " has no registerEntity" + REGISTER_SUPPLIER_DESC);
		assertTrue((registerSupplier.access & Opcodes.ACC_STATIC) != 0, "registerEntity became non-static");

		int attributesFieldReads = 0;
		int mapPuts = 0;
		boolean callsFabricRegistry = false;
		for (AbstractInsnNode insn : registerSupplier.instructions) {
			if (insn instanceof FieldInsnNode field
				&& field.getOpcode() == Opcodes.GETSTATIC
				&& VENDOR_ENTITIES.equals(field.owner)
				&& "ATTRIBUTES".equals(field.name)
				&& "Ljava/util/Map;".equals(field.desc)) {
				attributesFieldReads++;
			} else if (insn instanceof MethodInsnNode call) {
				if ("java/util/Map".equals(call.owner)
					&& "put".equals(call.name)
					&& "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;".equals(call.desc)) {
					mapPuts++;
				}
				if ("net/fabricmc/fabric/api/object/builder/v1/entity/FabricDefaultAttributeRegistry".equals(call.owner)) {
					callsFabricRegistry = true;
				}
			}
		}
		assertEquals(1, attributesFieldReads, "registerEntity(String, EntityType, AttributeSupplier) ATTRIBUTES field reads");
		assertEquals(1, mapPuts, "registerEntity(String, EntityType, AttributeSupplier) Map#put calls");
		assertFalse(callsFabricRegistry,
			"registerEntity(String, EntityType, AttributeSupplier) now calls FabricDefaultAttributeRegistry directly; re-audit whether this fix is still needed");
	}

	@Test
	void vendorDefaultAttributeMixinReadsPrivateAttributesMap() throws IOException {
		JsonObject config = json(VENDOR_CONFIG);
		List<String> common = new ArrayList<>();
		for (JsonElement e : config.getAsJsonArray("mixins")) {
			common.add(e.getAsString());
		}
		assertTrue(common.contains("DefaultAttributeRegistryMixin"),
			VENDOR_CONFIG + " no longer lists DefaultAttributeRegistryMixin in mixins: " + common);

		ClassNode attrMixin = classNode(VENDOR_ATTR_MIXIN);
		boolean readsAttributes = false;
		for (MethodNode m : attrMixin.methods) {
			for (AbstractInsnNode insn : m.instructions) {
				if (insn instanceof FieldInsnNode field
					&& VENDOR_ENTITIES.equals(field.owner)
					&& "ATTRIBUTES".equals(field.name)) {
					readsAttributes = true;
					break;
				}
			}
		}
		assertTrue(readsAttributes, VENDOR_ATTR_MIXIN + " no longer reads NetherEntities.ATTRIBUTES");
	}

	@Test
	void ownMixinRedirectsPrivateMapPutToFabricDefaultAttributeRegistry() throws IOException {
		ClassNode own = classNode(OWN_MIXIN);
		AnnotationNode mixin = annotation(own.invisibleAnnotations, MIXIN_ANNOTATION);
		if (mixin == null) {
			mixin = annotation(own.visibleAnnotations, MIXIN_ANNOTATION);
		}
		assertNotNull(mixin, OWN_MIXIN + " has no @Mixin");
		assertEquals(List.of("org.betterx.betternether.registry.NetherEntities"), value(mixin, "targets"));

		MethodNode handler = own.methods.stream()
			.filter(m -> annotation(m.visibleAnnotations, REDIRECT_ANNOTATION) != null)
			.findFirst().orElse(null);
		assertNotNull(handler, OWN_MIXIN + " has no @Redirect method");
		assertTrue((handler.access & Opcodes.ACC_STATIC) != 0, "Redirect handler on a static target must be static");

		AnnotationNode redirect = annotation(handler.visibleAnnotations, REDIRECT_ANNOTATION);
		assertEquals(List.of("registerEntity" + REGISTER_SUPPLIER_DESC), value(redirect, "method"));
		Object rawAt = value(redirect, "at");
		AnnotationNode at;
		if (rawAt instanceof List<?> list) {
			assertEquals(1, list.size(), "@Redirect @At count");
			at = (AnnotationNode) list.getFirst();
		} else {
			at = (AnnotationNode) rawAt;
		}
		assertEquals("INVOKE", value(at, "value"));
		assertEquals("Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", value(at, "target"));

		boolean registersInFabricApi = false;
		for (AbstractInsnNode insn : handler.instructions) {
			if (insn instanceof MethodInsnNode call
				&& "net/fabricmc/fabric/api/object/builder/v1/entity/FabricDefaultAttributeRegistry".equals(call.owner)
				&& "register".equals(call.name)
				&& "(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/entity/ai/attributes/AttributeSupplier;)V".equals(call.desc)) {
				registersInFabricApi = true;
				break;
			}
		}
		assertTrue(registersInFabricApi, OWN_MIXIN + " does not forward to FabricDefaultAttributeRegistry#register(EntityType, AttributeSupplier)");

		JsonObject config = json(OWN_CONFIG);
		assertEquals("lampas2overrides.betternetherattributes.BetterNetherAttributesMixinPlugin", config.get("plugin").getAsString());
		assertTrue(config.getAsJsonArray("mixins").toString().contains("NetherEntitiesMixin"));
		assertEquals(1, config.getAsJsonObject("injectors").get("defaultRequire").getAsInt());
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
