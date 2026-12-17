package lampas2overrides.client.puddleflood;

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
import java.util.zip.ZipEntry;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Contract tests for the Puddles &amp; Floods 1.1.6 block-update packet guard. The Puddles &amp; Floods classes and
 * metadata are read with ASM and Gson from the test runtime classpath and never loaded.
 */
class PuddleFloodContractTest {

	private static final String MIXIN_CONFIG = "lampas2-overrides.puddleflood.mixins.json";
	private static final String FABRIC_MOD_JSON = "fabric.mod.json";
	private static final String OWN_MIXIN = "lampas2overrides/client/puddleflood/mixin/PuddleFloodPacketListenerMixin";
	private static final String OWN_HANDLER = "lampas2$skipOffThreadOrNullLevel";
	private static final String OWN_HANDLER_DESC = "(Lnet/minecraft/network/protocol/game/ClientboundBlockUpdatePacket;"
		+ "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;"
		+ "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";
	private static final String GUARD = "lampas2overrides/client/puddleflood/PuddleFloodBlockUpdateGuard";

	private static final String VENDOR_MIXIN_CONFIG = "puddleflood.mixins.json";
	private static final String VENDOR_MIXIN = "pigcart/puddleflood/mixin/client/ClientPacketListenerMixin";
	private static final String VENDOR_MIXIN_NAME = "pigcart.puddleflood.mixin.client.ClientPacketListenerMixin";
	private static final String VENDOR_HANDLER = "suppressPuddleRemoval";
	private static final String VENDOR_HANDLER_DESC = "(Lnet/minecraft/network/protocol/game/ClientboundBlockUpdatePacket;"
		+ "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";

	private static final String MINECRAFT = "net/minecraft/client/Minecraft";
	private static final String CLIENT_LEVEL = "net/minecraft/client/multiplayer/ClientLevel";
	private static final String CLIENT_PACKET_LISTENER = "net/minecraft/client/multiplayer/ClientPacketListener";
	private static final String CALLBACK_INFO = "org/spongepowered/asm/mixin/injection/callback/CallbackInfo";

	private static final String MIXIN_ANNOTATION = "Lorg/spongepowered/asm/mixin/Mixin;";
	private static final String INJECT_ANNOTATION = "Lorg/spongepowered/asm/mixin/injection/Inject;";
	private static final String TARGET_HANDLER_ANNOTATION = "Lcom/bawnorton/mixinsquared/TargetHandler;";

	@Test
	void registersTheFeatureAsClientOnlyAndRequired() throws IOException {
		JsonObject config = readJson(MIXIN_CONFIG);
		assertTrue(config.get("required").getAsBoolean());
		assertEquals("lampas2overrides.client.puddleflood.mixin", config.get("package").getAsString());
		assertEquals("lampas2overrides.client.puddleflood.PuddleFloodMixinPlugin", config.get("plugin").getAsString());
		assertEquals(List.of("PuddleFloodPacketListenerMixin"), jsonStrings(config.getAsJsonArray("client")));
		assertFalse(config.has("mixins"), "the Puddles & Floods mixin must not be common");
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
		assertFalse(metadata.getAsJsonObject("depends").has("puddleflood"), "puddleflood must stay optional");
		assertEquals("1.1.6", metadata.getAsJsonObject("suggests").get("puddleflood").getAsString());
	}

	@Test
	void puddleFloodJarDeclaresTheGatedIdAndVersion() throws IOException {
		JsonObject metadata = readVendorJson(FABRIC_MOD_JSON);
		assertEquals("puddleflood", metadata.get("id").getAsString());
		assertEquals("1.1.6", metadata.get("version").getAsString());
		assertEquals(metadata.get("id").getAsString(), PuddleFloodMixinPlugin.MOD_ID);
		assertEquals(metadata.get("version").getAsString(), PuddleFloodMixinPlugin.AUDITED_VERSION);
	}

	@Test
	void vendorMixinIsClientAndListed() throws IOException {
		JsonObject config = readVendorJson(VENDOR_MIXIN_CONFIG);
		assertEquals("pigcart.puddleflood.mixin", config.get("package").getAsString());
		List<String> client = jsonStrings(config.getAsJsonArray("client"));
		assertTrue(client.contains("client.ClientPacketListenerMixin"),
			VENDOR_MIXIN_CONFIG + " no longer lists client.ClientPacketListenerMixin: " + client);
	}

	/**
	 * Upstream injects at HEAD of {@code ClientPacketListener#handleBlockUpdate} (before
	 * {@code PacketUtils.ensureRunningOnSameThread}) and reads {@code Minecraft.getInstance().level.getBlockState(...)}
	 * without a null check.
	 */
	@Test
	void vendorHandlerInjectsAtHeadAndReadsMinecraftLevelWithoutNullCheck() throws IOException {
		ClassNode vendor = read(VENDOR_MIXIN);
		AnnotationNode mixin = annotation(vendor.visibleAnnotations, vendor.invisibleAnnotations, MIXIN_ANNOTATION);
		assertNotNull(mixin, VENDOR_MIXIN + " must carry @Mixin");
		assertEquals(List.of(Type.getObjectType(CLIENT_PACKET_LISTENER)), (List<?>) value(mixin, "value"));

		MethodNode handler = method(vendor, VENDOR_HANDLER, VENDOR_HANDLER_DESC);
		assertEquals(0, handler.access & Opcodes.ACC_STATIC, VENDOR_HANDLER + " became static");

		AnnotationNode inject = annotation(handler.visibleAnnotations, handler.invisibleAnnotations, INJECT_ANNOTATION);
		assertNotNull(inject, VENDOR_HANDLER + " is no longer an @Inject");
		assertEquals(List.of("handleBlockUpdate"), listOf(value(inject, "method")));
		assertEquals(Boolean.TRUE, value(inject, "cancellable"));

		List<?> ats = (List<?>) value(inject, "at");
		assertNotNull(ats, VENDOR_HANDLER + " must set @At");
		assertEquals(1, ats.size(), VENDOR_HANDLER + " must have one @At");
		AnnotationNode at = (AnnotationNode) ats.get(0);
		assertEquals("HEAD", value(at, "value"));

		boolean readsMinecraftLevel = false;
		boolean callsGetBlockState = false;
		boolean checksNull = false;
		for (AbstractInsnNode insn : handler.instructions) {
			if (insn instanceof FieldInsnNode field
				&& insn.getOpcode() == Opcodes.GETFIELD
				&& MINECRAFT.equals(field.owner)
				&& "level".equals(field.name)
				&& ("L" + CLIENT_LEVEL + ";").equals(field.desc)) {
				readsMinecraftLevel = true;
			}
			if (insn instanceof MethodInsnNode call
				&& CLIENT_LEVEL.equals(call.owner)
				&& "getBlockState".equals(call.name)
				&& "(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;".equals(call.desc)) {
				callsGetBlockState = true;
			}
			if (insn instanceof JumpInsnNode
				&& (insn.getOpcode() == Opcodes.IFNULL || insn.getOpcode() == Opcodes.IFNONNULL)) {
				checksNull = true;
			}
		}
		assertTrue(readsMinecraftLevel, VENDOR_HANDLER + " no longer reads Minecraft.level");
		assertTrue(callsGetBlockState, VENDOR_HANDLER + " no longer calls ClientLevel#getBlockState");
		assertFalse(checksNull, VENDOR_HANDLER + " appears to perform a null check; re-audit whether this guard is needed");
	}

	@Test
	void ownMixinTargetsTheVendorHandlerAfterItIsMerged() throws IOException {
		ClassNode vendor = read(VENDOR_MIXIN);
		int vendorPriority = priority(vendor);

		ClassNode own = read(OWN_MIXIN);
		int ownPriority = priority(own);
		assertTrue(ownPriority > vendorPriority,
			"MixinSquared needs this mixin to apply after Puddles & Floods': priority " + ownPriority + " vs " + vendorPriority);

		AnnotationNode ownMixinAnn = annotation(own.visibleAnnotations, own.invisibleAnnotations, MIXIN_ANNOTATION);
		assertEquals(Boolean.FALSE, value(ownMixinAnn, "remap"));

		MethodNode handler = method(own, OWN_HANDLER, OWN_HANDLER_DESC);
		assertEquals(0, handler.access & Opcodes.ACC_STATIC, OWN_HANDLER + " must be an instance method");

		AnnotationNode target = annotation(handler.visibleAnnotations, handler.invisibleAnnotations, TARGET_HANDLER_ANNOTATION);
		assertNotNull(target, OWN_HANDLER + " must carry @TargetHandler");
		assertEquals(VENDOR_MIXIN_NAME, value(target, "mixin"));
		assertEquals(VENDOR_HANDLER, value(target, "name"));
		assertEquals("handler", value(target, "prefix"), "an @Inject handler is merged with the handler prefix");

		AnnotationNode inject = annotation(handler.visibleAnnotations, handler.invisibleAnnotations, INJECT_ANNOTATION);
		assertNotNull(inject, OWN_HANDLER + " must carry @Inject");
		assertEquals(List.of("@MixinSquared:Handler"), listOf(value(inject, "method")));
		assertEquals(Boolean.TRUE, value(inject, "cancellable"));

		List<?> ats = (List<?>) value(inject, "at");
		assertNotNull(ats, OWN_HANDLER + " must set @At");
		assertEquals(1, ats.size(), OWN_HANDLER + " must have one @At");
		assertEquals("HEAD", value((AnnotationNode) ats.get(0), "value"));

		assertTrue(callsMethod(handler, GUARD, "shouldRun", "(ZZZ)Z"),
			OWN_HANDLER + " must check PuddleFloodBlockUpdateGuard#shouldRun");
		assertTrue(callsMethod(handler, CALLBACK_INFO, "cancel", "()V"),
			OWN_HANDLER + " must cancel the merged vendor handler's CallbackInfo when guarded");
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

	private static JsonObject readVendorJson(String entryName) throws IOException {
		URL url = PuddleFloodContractTest.class.getClassLoader().getResource(VENDOR_MIXIN + ".class");
		assertNotNull(url, "Puddles & Floods must be on the test classpath");
		assertEquals("jar", url.getProtocol(), "the vendor class must come from a jar");
		JarURLConnection connection = (JarURLConnection) url.openConnection();
		connection.setUseCaches(false);
		try (var jar = connection.getJarFile()) {
			ZipEntry entry = jar.getEntry(entryName);
			assertNotNull(entry, "the Puddles & Floods jar must declare " + entryName);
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
		try (InputStream input = PuddleFloodContractTest.class.getClassLoader().getResourceAsStream(internalName + ".class")) {
			assertNotNull(input, internalName + " must be on the test classpath");
			ClassNode node = new ClassNode();
			new ClassReader(input.readAllBytes()).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
			return node;
		}
	}

	private static JsonObject readJson(String resource) throws IOException {
		try (InputStream in = PuddleFloodContractTest.class.getClassLoader().getResourceAsStream(resource)) {
			assertNotNull(in, "Missing " + resource + " on the test classpath");
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		}
	}
}
