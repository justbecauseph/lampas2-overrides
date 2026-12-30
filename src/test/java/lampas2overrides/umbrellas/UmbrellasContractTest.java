package lampas2overrides.umbrellas;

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
import java.util.Set;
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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Contract tests for the Umbrellas 1.4.4 unloaded-chunk guard. The pinned Umbrellas jar is on the test runtime
 * classpath and is read with ASM and Gson, never loaded.
 */
class UmbrellasContractTest {

	private static final String VENDOR_UTILS = "net/pneumono/umbrellas/util/UmbrellaUtils";
	private static final String VENDOR_SKYLIGHT_MIXIN = "net/pneumono/umbrellas/mixin/UmbrellaSkylightMixin";
	private static final String VENDOR_CONFIG = "umbrellas.mixins.json";

	private static final String IS_UNDER_UMBRELLA_DESC =
		"(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Z)Z";
	private static final String GET_SHELTERED_HEIGHT_DESC =
		"(Lnet/minecraft/world/level/Level;III)I";
	private static final String GET_HEIGHT_IN_SMOKE_DESC =
		"(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;IZ)I";

	private static final String LEVEL_OWNER = "net/minecraft/world/level/Level";
	private static final String GET_BLOCK_ENTITY_DESC =
		"(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;";
	private static final String GET_BLOCK_STATE_DESC =
		"(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;";

	private static final String OWN_MIXIN = "lampas2overrides/umbrellas/mixin/UmbrellaUtilsMixin";
	private static final String OWN_CONFIG = "lampas2-overrides.umbrellas.mixins.json";

	private static final String MIXIN_ANNOTATION = "Lorg/spongepowered/asm/mixin/Mixin;";
	private static final String WRAP_OPERATION_ANNOTATION =
		"Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;";
	private static final String INJECT_ANNOTATION = "Lorg/spongepowered/asm/mixin/injection/Inject;";

	private static final Set<String> CHUNK_GUARD_METHODS = Set.of(
		"isLoaded", "hasChunk", "hasChunkAt", "hasChunksAt", "getChunkNow"
	);
	private static final Set<String> CHUNK_ACCESS_METHODS = Set.of(
		"getBlockEntity", "getBlockState", "getFluidState", "getChunk", "getChunkAt"
	);

	@Test
	void auditedVersionIsTheJarOnTheClasspath() throws IOException {
		Pattern id = Pattern.compile("\"id\"\\s*:\\s*\"umbrellas\"");
		Pattern version = Pattern.compile("\"version\"\\s*:\\s*\"([^\"]+)\"");
		Enumeration<URL> mods = getClass().getClassLoader().getResources("fabric.mod.json");
		List<String> versions = new ArrayList<>();
		while (mods.hasMoreElements()) {
			try (InputStream in = mods.nextElement().openStream()) {
				String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
				if (id.matcher(text).find()) {
					Matcher m = version.matcher(text);
					assertTrue(m.find(), "Umbrellas fabric.mod.json has no version");
					versions.add(m.group(1));
				}
			}
		}
		assertEquals(List.of(UmbrellasMixinPlugin.AUDITED_VERSION), versions,
			"Umbrellas versions on the test classpath");
	}

	@Test
	void auditedVersionMatcherIsExact() {
		assertTrue(UmbrellasMixinPlugin.isAudited("1.4.4"));
		assertFalse(UmbrellasMixinPlugin.isAudited("1.4.5"));
		assertFalse(UmbrellasMixinPlugin.isAudited("1.4.4+26.2+A"));
		assertFalse(UmbrellasMixinPlugin.isAudited(null));
	}

	@Test
	void umbrellaUtilsChunkAccessSitesMatchAuditedContract() throws IOException {
		ClassNode utils = classNode(VENDOR_UTILS);

		MethodNode isUnder = method(utils, "isUnderUmbrella", IS_UNDER_UMBRELLA_DESC);
		assertNotNull(isUnder, VENDOR_UTILS + " has no isUnderUmbrella" + IS_UNDER_UMBRELLA_DESC);
		assertTrue((isUnder.access & Opcodes.ACC_STATIC) != 0, "isUnderUmbrella must be static");
		assertEquals(1, countCalls(isUnder, LEVEL_OWNER, "getBlockEntity", GET_BLOCK_ENTITY_DESC),
			"isUnderUmbrella Level#getBlockEntity call count");
		assertEquals(0, countCalls(isUnder, LEVEL_OWNER, "getBlockState", GET_BLOCK_STATE_DESC),
			"isUnderUmbrella now calls Level#getBlockState; re-audit chunk guard");
		assertFalse(callsAnyChunkGuard(isUnder),
			"isUnderUmbrella now checks chunk residency upstream; re-audit whether this guard is still needed");

		MethodNode shelteredHeight = method(utils, "getShelteredHeight", GET_SHELTERED_HEIGHT_DESC);
		assertNotNull(shelteredHeight, VENDOR_UTILS + " has no getShelteredHeight" + GET_SHELTERED_HEIGHT_DESC);
		assertTrue((shelteredHeight.access & Opcodes.ACC_STATIC) != 0, "getShelteredHeight must be static");
		assertEquals(1, countCalls(shelteredHeight, LEVEL_OWNER, "getBlockEntity", GET_BLOCK_ENTITY_DESC),
			"getShelteredHeight Level#getBlockEntity call count");
		assertEquals(0, countCalls(shelteredHeight, LEVEL_OWNER, "getBlockState", GET_BLOCK_STATE_DESC),
			"getShelteredHeight now calls Level#getBlockState; re-audit chunk guard");
		assertFalse(callsAnyChunkGuard(shelteredHeight),
			"getShelteredHeight now checks chunk residency upstream; re-audit whether this guard is still needed");

		MethodNode heightInSmoke = method(utils, "getHeightInSmoke", GET_HEIGHT_IN_SMOKE_DESC);
		assertNotNull(heightInSmoke, VENDOR_UTILS + " has no getHeightInSmoke" + GET_HEIGHT_IN_SMOKE_DESC);
		assertTrue((heightInSmoke.access & Opcodes.ACC_STATIC) != 0, "getHeightInSmoke must be static");
		assertEquals(1, countCalls(heightInSmoke, LEVEL_OWNER, "getBlockState", GET_BLOCK_STATE_DESC),
			"getHeightInSmoke Level#getBlockState call count");
		assertEquals(0, countCalls(heightInSmoke, LEVEL_OWNER, "getBlockEntity", GET_BLOCK_ENTITY_DESC),
			"getHeightInSmoke now calls Level#getBlockEntity; re-audit chunk guard");
		assertFalse(callsAnyChunkGuard(heightInSmoke),
			"getHeightInSmoke now checks chunk residency upstream; re-audit whether this guard is still needed");

		// Confirm no sibling method in UmbrellaUtils gained an unguarded chunk-loading Level access.
		Set<String> guardedMethods = Set.of(
			"isUnderUmbrella" + IS_UNDER_UMBRELLA_DESC,
			"getShelteredHeight" + GET_SHELTERED_HEIGHT_DESC,
			"getHeightInSmoke" + GET_HEIGHT_IN_SMOKE_DESC
		);
		for (MethodNode m : utils.methods) {
			String sig = m.name + m.desc;
			if (guardedMethods.contains(sig)) {
				continue;
			}
			for (AbstractInsnNode insn : m.instructions) {
				if (insn instanceof MethodInsnNode call
					&& LEVEL_OWNER.equals(call.owner)
					&& CHUNK_ACCESS_METHODS.contains(call.name)) {
					throw new AssertionError(
						"Unexpected Level#" + call.name + " call in UmbrellaUtils#" + sig + "; re-audit chunk guard");
				}
			}
		}
	}

	@Test
	void vendorSkylightMixinStillRoutesCanSeeSkyToIsUnderUmbrella() throws IOException {
		JsonObject config = json(VENDOR_CONFIG);
		List<String> mixins = new ArrayList<>();
		for (JsonElement e : config.getAsJsonArray("mixins")) {
			mixins.add(e.getAsString());
		}
		assertTrue(mixins.contains("UmbrellaSkylightMixin"),
			VENDOR_CONFIG + " no longer lists UmbrellaSkylightMixin: " + mixins);

		ClassNode skylight = classNode(VENDOR_SKYLIGHT_MIXIN);
		MethodNode canSeeSky = method(skylight, "canSeeSky", "(Lnet/minecraft/core/BlockPos;)Z");
		assertNotNull(canSeeSky, VENDOR_SKYLIGHT_MIXIN + " has no canSeeSky(BlockPos)Z");
		assertEquals(1, countCalls(canSeeSky, VENDOR_UTILS, "isUnderUmbrella", IS_UNDER_UMBRELLA_DESC),
			"UmbrellaSkylightMixin#canSeeSky call count to UmbrellaUtils#isUnderUmbrella");
	}

	@Test
	void ownMixinTargetsAndRegistrationMatchContract() throws IOException {
		ClassNode own = classNode(OWN_MIXIN);
		AnnotationNode mixin = annotation(own.invisibleAnnotations, MIXIN_ANNOTATION);
		if (mixin == null) {
			mixin = annotation(own.visibleAnnotations, MIXIN_ANNOTATION);
		}
		assertNotNull(mixin, OWN_MIXIN + " has no @Mixin");
		assertEquals(List.of("net.pneumono.umbrellas.util.UmbrellaUtils"), value(mixin, "targets"));

		MethodNode wrapHandler = own.methods.stream()
			.filter(m -> annotation(m.visibleAnnotations, WRAP_OPERATION_ANNOTATION) != null)
			.findFirst().orElse(null);
		assertNotNull(wrapHandler, OWN_MIXIN + " has no @WrapOperation method");
		assertTrue((wrapHandler.access & Opcodes.ACC_STATIC) != 0,
			"@WrapOperation handler on static targets must be static");

		AnnotationNode wrapOp = annotation(wrapHandler.visibleAnnotations, WRAP_OPERATION_ANNOTATION);
		assertEquals(
			List.of("isUnderUmbrella" + IS_UNDER_UMBRELLA_DESC, "getShelteredHeight" + GET_SHELTERED_HEIGHT_DESC),
			value(wrapOp, "method"));
		AnnotationNode wrapAt = singleAt(value(wrapOp, "at"));
		assertEquals("INVOKE", value(wrapAt, "value"));
		assertEquals("Lnet/minecraft/world/level/Level;getBlockEntity" + GET_BLOCK_ENTITY_DESC,
			value(wrapAt, "target"));

		MethodNode injectHandler = own.methods.stream()
			.filter(m -> annotation(m.visibleAnnotations, INJECT_ANNOTATION) != null)
			.findFirst().orElse(null);
		assertNotNull(injectHandler, OWN_MIXIN + " has no @Inject method");
		assertTrue((injectHandler.access & Opcodes.ACC_STATIC) != 0,
			"@Inject handler on a static target must be static");

		AnnotationNode inject = annotation(injectHandler.visibleAnnotations, INJECT_ANNOTATION);
		assertEquals(List.of("getHeightInSmoke" + GET_HEIGHT_IN_SMOKE_DESC), value(inject, "method"));
		assertEquals(Boolean.TRUE, value(inject, "cancellable"));
		AnnotationNode injectAt = singleAt(value(inject, "at"));
		assertEquals("HEAD", value(injectAt, "value"));

		JsonObject config = json(OWN_CONFIG);
		assertEquals("lampas2overrides.umbrellas.UmbrellasMixinPlugin", config.get("plugin").getAsString());
		assertEquals("JAVA_25", config.get("compatibilityLevel").getAsString());
		assertTrue(config.getAsJsonArray("mixins").toString().contains("UmbrellaUtilsMixin"));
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
		assertEquals(UmbrellasMixinPlugin.AUDITED_VERSION,
			fabric.getAsJsonObject("suggests").get("umbrellas").getAsString());
	}

	@Test
	void chunkGuardHandlesNullInputsSafely() {
		assertFalse(UmbrellaChunkGuard.isBlockPosChunkLoaded(null, null));
		assertFalse(UmbrellaChunkGuard.isColumnChunkLoaded(null, null));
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

	private static boolean callsAnyChunkGuard(MethodNode method) {
		for (AbstractInsnNode insn : method.instructions) {
			if (insn instanceof MethodInsnNode call && CHUNK_GUARD_METHODS.contains(call.name)) {
				return true;
			}
		}
		return false;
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
