package lampas2overrides.client.clientprojectiles;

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
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Contract tests for the Client Projectiles 1.1.2+26.2 client entity ID fix. The Client Projectiles classes and
 * {@code fabric.mod.json} are read with ASM and Gson from the test runtime classpath and never loaded, so none of its
 * classes are initialized.
 */
class ClientProjectilesContractTest {

	private static final String MIXIN_CONFIG = "lampas2-overrides.clientprojectiles.mixins.json";
	private static final String FABRIC_MOD_JSON = "fabric.mod.json";
	private static final String MIXIN = "lampas2overrides/client/clientprojectiles/mixin/ProjectileBuilderIdMixin";
	private static final String HANDLER = "lampas2$assignClientEntityId";
	private static final String HANDLER_DESC = "(Lnet/minecraft/world/entity/projectile/Projectile;"
		+ "Lnet/minecraft/client/multiplayer/ClientLevel;"
		+ "Lnet/minecraft/world/item/ItemStack;"
		+ "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";

	private static final String FACTORY = "walksy/clientprojectiles/factory/ProjectileFactory";
	private static final String BUILDER = "walksy/clientprojectiles/factory/ProjectileFactory$ProjectileBuilder";
	private static final String BUILDER_NAME = "walksy.clientprojectiles.factory.ProjectileFactory$ProjectileBuilder";
	private static final String BUILDER_INIT_DESC = "(Lnet/minecraft/world/entity/projectile/Projectile;"
		+ "Lnet/minecraft/client/multiplayer/ClientLevel;"
		+ "Lnet/minecraft/world/item/ItemStack;)V";
	private static final String BUILDER_SPAWN_DESC = "(Lwalksy/clientprojectiles/EventBuffer;)"
		+ "Lnet/minecraft/world/entity/projectile/Projectile;";

	private static final String CLIENT_PROJECTILES = "walksy/clientprojectiles/ClientProjectiles";
	private static final String SERVER_PROJECTILE_SYNC = "walksy/clientprojectiles/ServerProjectileSync";
	private static final String EVENT_BUFFER = "walksy/clientprojectiles/EventBuffer";
	private static final String CLIENT_LEVEL = "net/minecraft/client/multiplayer/ClientLevel";
	private static final String ENTITY = "net/minecraft/world/entity/Entity";
	private static final String PROJECTILE = "net/minecraft/world/entity/projectile/Projectile";

	private static final List<String> ITEM_MIXINS = List.of(
		"walksy/clientprojectiles/mixin/BowItemMixin",
		"walksy/clientprojectiles/mixin/CrossbowItemMixin",
		"walksy/clientprojectiles/mixin/EnderPearlItemMixin",
		"walksy/clientprojectiles/mixin/ExperienceBottleItemMixin",
		"walksy/clientprojectiles/mixin/ThrowablePotionItemMixin",
		"walksy/clientprojectiles/mixin/WindChargeItemMixin"
	);

	private static final String MIXIN_ANNOTATION = "Lorg/spongepowered/asm/mixin/Mixin;";
	private static final String INJECT_ANNOTATION = "Lorg/spongepowered/asm/mixin/injection/Inject;";

	@Test
	void registersTheFeatureAsClientOnlyAndRequired() throws IOException {
		JsonObject config = readJson(MIXIN_CONFIG);
		assertTrue(config.get("required").getAsBoolean());
		assertEquals("lampas2overrides.client.clientprojectiles.mixin", config.get("package").getAsString());
		assertEquals("lampas2overrides.client.clientprojectiles.ClientProjectilesMixinPlugin", config.get("plugin").getAsString());
		assertEquals(List.of("ProjectileBuilderIdMixin"), jsonStrings(config.getAsJsonArray("client")));
		assertFalse(config.has("mixins"), "the Client Projectiles mixin must not be common");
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
		assertFalse(metadata.getAsJsonObject("depends").has("clientprojectiles"), "clientprojectiles must stay optional");
		assertEquals("1.1.2+26.2", metadata.getAsJsonObject("suggests").get("clientprojectiles").getAsString());
	}

	/** The gate compares the installed mod ID and version with these constants, so the jar must declare the same pair. */
	@Test
	void clientProjectilesJarDeclaresTheGatedIdAndVersion() throws IOException {
		JsonObject metadata = readVendorMetadata();
		assertEquals("clientprojectiles", metadata.get("id").getAsString());
		assertEquals("1.1.2+26.2", metadata.get("version").getAsString());
		assertEquals("client", metadata.get("environment").getAsString());
		assertEquals(metadata.get("id").getAsString(), ClientProjectilesMixinPlugin.MOD_ID);
		assertEquals(metadata.get("version").getAsString(), ClientProjectilesMixinPlugin.AUDITED_VERSION);
	}

	/**
	 * {@code ProjectileBuilder} must have one constructor with the exact signature our mixin injects into, must not assign
	 * an entity ID itself, and its {@code spawn} method must hand the entity to {@code EventBuffer#addEntity} and
	 * {@code ClientLevel#addEntity}.
	 */
	@Test
	void projectileBuilderConstructorAndSpawnMatchAssumedContract() throws IOException {
		ClassNode builder = read(BUILDER);

		List<MethodNode> constructors = builder.methods.stream().filter(m -> "<init>".equals(m.name)).toList();
		assertEquals(1, constructors.size(), "ProjectileBuilder must declare a single constructor");
		MethodNode init = constructors.get(0);
		assertEquals(BUILDER_INIT_DESC, init.desc);
		assertFalse(callsMethod(init, ENTITY, "setId", "(I)V") || callsMethod(init, PROJECTILE, "setId", "(I)V"),
			"ProjectileBuilder.<init> must not already assign an entity ID");

		MethodNode spawn = method(builder, "spawn", BUILDER_SPAWN_DESC);
		assertTrue(callsMethod(spawn, EVENT_BUFFER, "addEntity", "(Lnet/minecraft/world/entity/projectile/Projectile;)V"),
			"ProjectileBuilder#spawn must pass the entity to EventBuffer#addEntity");
		assertTrue(callsMethod(spawn, CLIENT_LEVEL, "addEntity", "(Lnet/minecraft/world/entity/Entity;)V"),
			"ProjectileBuilder#spawn must add the entity to ClientLevel");
	}

	/**
	 * Every client projectile path in the audited jar must pass through {@code ProjectileBuilder.<init>} (or use
	 * {@code Entity#recreateFromPacket} for server-replayed projectiles), and no class in the jar may call
	 * {@code setId(I)V} already.
	 */
	@Test
	void everyClientProjectilePathRoutesThroughProjectileBuilderAndNoUpstreamSetIdExists() throws IOException {
		ClassNode factory = read(FACTORY);
		List<MethodNode> createOverloads = factory.methods.stream()
			.filter(m -> "createProjectile".equals(m.name))
			.toList();
		assertEquals(3, createOverloads.size(), "ProjectileFactory must declare 3 createProjectile overloads");
		for (MethodNode overload : createOverloads) {
			assertTrue(callsMethod(overload, BUILDER, "<init>", BUILDER_INIT_DESC),
				"createProjectile" + overload.desc + " must invoke ProjectileBuilder.<init>");
		}

		MethodNode shootAll = factory.methods.stream()
			.filter(m -> "shootAll".equals(m.name))
			.findFirst()
			.orElseThrow(() -> new AssertionError("ProjectileFactory#shootAll is missing"));
		assertTrue(callsAnyMethodOn(shootAll, FACTORY, "createProjectile"),
			"ProjectileFactory#shootAll must route through createProjectile");

		for (String itemMixin : ITEM_MIXINS) {
			ClassNode mixinNode = read(itemMixin);
			boolean usesFactory = mixinNode.methods.stream().anyMatch(m -> callsAnyMethodOn(m, FACTORY));
			assertTrue(usesFactory, itemMixin + " must route projectile creation through ProjectileFactory");
		}

		Set<String> addEntityCallers = new HashSet<>();
		List<String> setIdCallers = new ArrayList<>();
		boolean serverArrowRecreatesFromPacket = false;
		boolean syncTrackRecreatesFromPacket = false;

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
					for (AbstractInsnNode insn : m.instructions) {
						if (!(insn instanceof MethodInsnNode call)) {
							continue;
						}
						if ("setId".equals(call.name) && "(I)V".equals(call.desc)) {
							setIdCallers.add(node.name + "#" + m.name + m.desc);
						}
						if (CLIENT_LEVEL.equals(call.owner) && "addEntity".equals(call.name)
							&& "(Lnet/minecraft/world/entity/Entity;)V".equals(call.desc)) {
							addEntityCallers.add(node.name + "#" + m.name);
						}
						if (ENTITY.equals(call.owner) && "recreateFromPacket".equals(call.name)) {
							if (CLIENT_PROJECTILES.equals(node.name) && "addServerArrowToWorld".equals(m.name)) {
								serverArrowRecreatesFromPacket = true;
							}
							if (SERVER_PROJECTILE_SYNC.equals(node.name) && "track".equals(m.name)) {
								syncTrackRecreatesFromPacket = true;
							}
						}
					}
				}
			}
		}

		assertTrue(setIdCallers.isEmpty(), "Upstream jar must not already call setId(I)V: " + setIdCallers);
		assertEquals(
			Set.of(
				BUILDER + "#spawn",
				CLIENT_PROJECTILES + "#addServerArrowToWorld",
				SERVER_PROJECTILE_SYNC + "#handOver"
			),
			addEntityCallers,
			"Only ProjectileBuilder#spawn and the two server-packet replay paths may call ClientLevel#addEntity"
		);
		assertTrue(serverArrowRecreatesFromPacket,
			"ClientProjectiles#addServerArrowToWorld must assign the server ID via Entity#recreateFromPacket");
		assertTrue(syncTrackRecreatesFromPacket,
			"ServerProjectileSync#track must assign the server ID via Entity#recreateFromPacket");
	}

	/** The mixin must target ProjectileBuilder.<init> at TAIL with remap=false and assign a client-only ID. */
	@Test
	void mixinTargetsProjectileBuilderConstructorAtTail() throws IOException {
		ClassNode mixin = read(MIXIN);
		AnnotationNode mixinAnnotation = annotation(mixin.visibleAnnotations, mixin.invisibleAnnotations, MIXIN_ANNOTATION);
		assertNotNull(mixinAnnotation, mixin.name + " must carry @Mixin");
		assertEquals(List.of(BUILDER_NAME), listOf(value(mixinAnnotation, "targets")));
		assertEquals(Boolean.FALSE, value(mixinAnnotation, "remap"));

		MethodNode handler = method(mixin, HANDLER, HANDLER_DESC);
		assertEquals(0, handler.access & Opcodes.ACC_STATIC, HANDLER + " must be an instance method");
		AnnotationNode inject = annotation(handler.visibleAnnotations, handler.invisibleAnnotations, INJECT_ANNOTATION);
		assertNotNull(inject, HANDLER + " must carry @Inject");
		assertEquals(List.of("<init>" + BUILDER_INIT_DESC), listOf(value(inject, "method")));

		List<?> ats = (List<?>) value(inject, "at");
		assertNotNull(ats, HANDLER + " must set @At");
		assertEquals(1, ats.size(), HANDLER + " must have one @At");
		AnnotationNode at = (AnnotationNode) ats.get(0);
		assertEquals("TAIL", value(at, "value"));

		assertTrue(callsMethod(handler, "lampas2overrides/client/clientprojectiles/ClientProjectilesIdAllocator",
			"allocate", "(Ljava/util/function/IntPredicate;)I"),
			HANDLER + " must allocate IDs via ClientProjectilesIdAllocator#allocate");
		assertTrue(callsMethod(handler, PROJECTILE, "setId", "(I)V") || callsMethod(handler, ENTITY, "setId", "(I)V"),
			HANDLER + " must assign the allocated ID via Entity#setId");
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

	private static boolean callsAnyMethodOn(MethodNode method, String owner) {
		for (AbstractInsnNode insn : method.instructions) {
			if (insn instanceof MethodInsnNode call && owner.equals(call.owner)) {
				return true;
			}
		}
		return false;
	}

	private static boolean callsAnyMethodOn(MethodNode method, String owner, String name) {
		for (AbstractInsnNode insn : method.instructions) {
			if (insn instanceof MethodInsnNode call && owner.equals(call.owner) && name.equals(call.name)) {
				return true;
			}
		}
		return false;
	}

	/** Opens the Client Projectiles jar that holds ProjectileBuilder. Caching is off, so the caller owns and closes it. */
	private static JarFile vendorJar() throws IOException {
		URL url = ClientProjectilesContractTest.class.getClassLoader().getResource(BUILDER + ".class");
		assertNotNull(url, "Client Projectiles must be on the test classpath");
		assertEquals("jar", url.getProtocol(), "the vendor class must come from a jar");
		JarURLConnection connection = (JarURLConnection) url.openConnection();
		connection.setUseCaches(false);
		return connection.getJarFile();
	}

	private static JsonObject readVendorMetadata() throws IOException {
		try (JarFile jar = vendorJar()) {
			ZipEntry entry = jar.getEntry(FABRIC_MOD_JSON);
			assertNotNull(entry, "the Client Projectiles jar must declare " + FABRIC_MOD_JSON);
			try (InputStream in = jar.getInputStream(entry)) {
				return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			}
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

	private static List<String> listOf(Object value) {
		List<String> found = new ArrayList<>();
		for (Object item : (List<?>) value) {
			found.add((String) item);
		}
		return found;
	}

	private static AnnotationNode annotation(List<AnnotationNode> visible, List<AnnotationNode> invisible, String descriptor) {
		AnnotationNode found = find(visible, descriptor);
		return found != null ? found : find(invisible, descriptor);
	}

	private static AnnotationNode find(List<AnnotationNode> annotations, String descriptor) {
		if (annotations == null) {
			return null;
		}
		for (AnnotationNode annotation : annotations) {
			if (annotation.desc.equals(descriptor)) {
				return annotation;
			}
		}
		return null;
	}

	private static List<String> jsonStrings(JsonArray array) {
		List<String> found = new ArrayList<>();
		for (JsonElement element : array) {
			found.add(element.getAsString());
		}
		return found;
	}

	private static ClassNode read(String internalName) throws IOException {
		try (InputStream input = ClientProjectilesContractTest.class.getClassLoader().getResourceAsStream(internalName + ".class")) {
			assertNotNull(input, internalName + " must be on the test classpath");
			ClassNode node = new ClassNode();
			new ClassReader(input.readAllBytes()).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
			return node;
		}
	}

	private static JsonObject readJson(String resource) throws IOException {
		try (InputStream in = ClientProjectilesContractTest.class.getClassLoader().getResourceAsStream(resource)) {
			assertNotNull(in, "Missing " + resource + " on the test classpath");
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		}
	}
}
