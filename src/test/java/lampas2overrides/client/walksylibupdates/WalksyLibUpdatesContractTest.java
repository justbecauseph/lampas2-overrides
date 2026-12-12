package lampas2overrides.client.walksylibupdates;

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
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.zip.ZipEntry;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Contract tests for the WalksyLib update-check suppression. WalksyLib 2.0.10+26.2, the build the pack runs, is read with
 * ASM and Gson from the test runtime classpath and never loaded, so none of its classes are initialized.
 */
class WalksyLibUpdatesContractTest {

	private static final String MIXIN_CONFIG = "lampas2-overrides.walksylibupdates.mixins.json";
	private static final String FABRIC_MOD_JSON = "fabric.mod.json";
	private static final String MIXIN = "lampas2overrides/client/walksylibupdates/mixin/WalksyLibMixin";
	private static final String HANDLER = "lampas2$neverCheckForUpdates";
	private static final String HANDLER_DESC = "(Z)Z";

	private static final String INSPECTED_VERSION = "2.0.10+26.2";
	private static final String VENDOR_PACKAGE = "main/walksy/";
	private static final String APPEARANCE = "main/walksy/lib/core/config/internal/AppearanceConfig";
	private static final String CHECKS_FOR_UPDATES = "checksForUpdates";
	private static final String CHECKS_FOR_UPDATES_DESC = "()Z";
	private static final String WALKSYLIB = "main/walksy/lib/core/WalksyLib";
	private static final String WALKSYLIB_NAME = "main.walksy.lib.core.WalksyLib";
	private static final String APPLY_UPDATE_CHECKS = "applyUpdateChecks";
	private static final String MOD_UPDATES = "main/walksy/lib/core/mods/remote/ModUpdates";
	private static final String CHECK_ALL = "checkAll";
	private static final String CHECK_ALL_DESC = "(Ljava/util/function/Consumer;)V";
	private static final String STOP_CHECKING = "stopChecking";
	private static final String MOD_UPDATE = "main/walksy/lib/core/mods/remote/ModUpdate";
	private static final String CHANGELOG = "main/walksy/lib/core/mods/remote/Changelog";
	private static final String CHECKS_FOR_UPDATES_TARGET = "L" + APPEARANCE + ";" + CHECKS_FOR_UPDATES + CHECKS_FOR_UPDATES_DESC;
	private static final String APPLY_UPDATE_CHECKS_REF = WALKSYLIB + "." + APPLY_UPDATE_CHECKS + "()V";

	private static final String MIXIN_ANNOTATION = "Lorg/spongepowered/asm/mixin/Mixin;";
	private static final String MODIFY_EXPRESSION_VALUE_ANNOTATION = "Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue;";

	@Test
	void registersTheFeatureAsClientOnlyAndRequired() throws IOException {
		JsonObject config = readResourceJson(MIXIN_CONFIG);
		assertTrue(config.get("required").getAsBoolean());
		assertEquals("lampas2overrides.client.walksylibupdates.mixin", config.get("package").getAsString());
		assertEquals("lampas2overrides.client.walksylibupdates.WalksyLibUpdatesMixinPlugin", config.get("plugin").getAsString());
		assertEquals(List.of("WalksyLibMixin"), jsonStrings(config.getAsJsonArray("client")));
		assertFalse(config.has("mixins"), "the WalksyLib mixin must not be common");
		assertEquals(1, config.getAsJsonObject("injectors").get("defaultRequire").getAsInt());

		JsonObject metadata = readResourceJson(FABRIC_MOD_JSON);
		JsonObject registered = null;
		for (JsonElement entry : metadata.getAsJsonArray("mixins")) {
			if (MIXIN_CONFIG.equals(entry.getAsJsonObject().get("config").getAsString())) {
				registered = entry.getAsJsonObject();
			}
		}
		assertNotNull(registered, "fabric.mod.json must register " + MIXIN_CONFIG);
		assertEquals("client", registered.get("environment").getAsString());
		assertFalse(metadata.getAsJsonObject("depends").has(WalksyLibUpdatesMixinPlugin.MOD_ID), "WalksyLib must stay optional");
	}

	/** The gate checks this mod ID, and the contract below was read from this build. */
	@Test
	void walksyLibJarIsTheInspectedBuild() throws IOException {
		JsonObject metadata = readVendorMetadata();
		assertEquals(WalksyLibUpdatesMixinPlugin.MOD_ID, metadata.get("id").getAsString());
		assertEquals(INSPECTED_VERSION, metadata.get("version").getAsString());
	}

	@Test
	void appearanceConfigDeclaresTheUpdateToggleReader() throws IOException {
		MethodNode reader = method(read(APPEARANCE), CHECKS_FOR_UPDATES, CHECKS_FOR_UPDATES_DESC);
		assertTrue((reader.access & Opcodes.ACC_PUBLIC) != 0, CHECKS_FOR_UPDATES + " must be public");
		assertEquals(0, reader.access & Opcodes.ACC_STATIC, CHECKS_FOR_UPDATES + " must be an instance method");
	}

	/**
	 * The option's getter has two users, and the mixin must touch only the first: the read in {@code applyUpdateChecks},
	 * which gates the update check, and the method reference that {@code AppearanceConfig#config} passes as the option's
	 * getter, which WalksyLib's screen shows and its serializer writes to the per-user file.
	 */
	@Test
	void theGetterIsReadByApplyUpdateChecksAndAsTheOptionGetter() throws IOException {
		List<String> references = references(APPEARANCE, CHECKS_FOR_UPDATES);
		assertEquals(List.of(APPLY_UPDATE_CHECKS_REF, APPEARANCE + ".config()Lmain/walksy/lib/api/config/Config; (handle)"),
			references);

		MethodNode apply = method(read(WALKSYLIB), APPLY_UPDATE_CHECKS, "()V");
		int reads = 0;
		for (AbstractInsnNode insn : apply.instructions) {
			if (insn instanceof MethodInsnNode call && call.owner.equals(APPEARANCE) && call.name.equals(CHECKS_FOR_UPDATES)
				&& call.desc.equals(CHECKS_FOR_UPDATES_DESC)) {
				reads++;
			}
		}
		assertEquals(1, reads, APPLY_UPDATE_CHECKS + " must read the option exactly once, the call the mixin replaces");
	}

	/**
	 * Every Modrinth request this feature stops starts from {@code applyUpdateChecks}: the update check thread
	 * ({@code ModUpdates#checkAll}, which alone runs {@code ModUpdate#check}) and the startup changelog request. The other
	 * changelog callers run only when the player opens the changelog pane, clicks its refresh, or clicks its "Try Again"
	 * button ({@code ChangelogConfig#build} passes {@code Changelog::refresh} to it); {@code ensureLoaded} itself calls
	 * {@code refresh}.
	 */
	@Test
	void updateRequestsStartOnlyFromApplyUpdateChecks() throws IOException {
		assertEquals(List.of(APPLY_UPDATE_CHECKS_REF), references(MOD_UPDATES, CHECK_ALL));
		assertEquals(List.of(MOD_UPDATES + ".lambda$checkAll$0(Ljava/util/function/Consumer;)V"), references(MOD_UPDATE, "check"));
		assertEquals(List.of(APPLY_UPDATE_CHECKS_REF,
			"main/walksy/lib/core/config/internal/ChangelogConfig.config()Lmain/walksy/lib/api/config/Config;"),
			references(CHANGELOG, "ensureLoaded"));
		assertEquals(List.of(
			"main/walksy/lib/core/config/internal/ChangelogConfig.build()Lmain/walksy/lib/api/config/Config; (handle)",
			"main/walksy/lib/core/gui/widget/options/ChangelogPaneWidget.lambda$mouseClicked$2()V",
			CHANGELOG + ".ensureLoaded()V"), references(CHANGELOG, "refresh"));
	}

	/**
	 * {@code applyUpdateChecks} branches on the toggle: true falls through into {@code ModUpdates#checkAll}, false jumps
	 * to {@code ModUpdates#stopChecking}.
	 */
	@Test
	void falseToggleTakesTheStopCheckingBranch() throws IOException {
		MethodNode apply = method(read(WALKSYLIB), APPLY_UPDATE_CHECKS, "()V");
		MethodInsnNode toggle = null;
		for (AbstractInsnNode insn : apply.instructions) {
			if (insn instanceof MethodInsnNode call && call.owner.equals(APPEARANCE) && call.name.equals(CHECKS_FOR_UPDATES)) {
				toggle = call;
			}
		}
		assertNotNull(toggle, APPLY_UPDATE_CHECKS + " must read " + CHECKS_FOR_UPDATES);
		AbstractInsnNode branch = nextInstruction(toggle);
		assertEquals(Opcodes.IFEQ, branch.getOpcode(), "the toggle must be followed by IFEQ");

		MethodInsnNode onTrue = nextModUpdatesCall(branch);
		assertNotNull(onTrue, "the true branch must call ModUpdates");
		assertEquals(CHECK_ALL, onTrue.name);
		assertEquals(CHECK_ALL_DESC, onTrue.desc);

		MethodInsnNode onFalse = nextModUpdatesCall(((JumpInsnNode) branch).label);
		assertNotNull(onFalse, "the false branch must call ModUpdates");
		assertEquals(STOP_CHECKING, onFalse.name);
		assertEquals("()V", onFalse.desc);
	}

	@Test
	void mixinReplacesTheReadInApplyUpdateChecks() throws IOException {
		ClassNode mixin = read(MIXIN);
		AnnotationNode mixinAnnotation = annotation(mixin.visibleAnnotations, mixin.invisibleAnnotations, MIXIN_ANNOTATION);
		assertNotNull(mixinAnnotation, mixin.name + " must carry @Mixin");
		assertEquals(List.of(WALKSYLIB_NAME), listOf(value(mixinAnnotation, "targets")));
		assertEquals(Boolean.FALSE, value(mixinAnnotation, "remap"));

		MethodNode handler = method(mixin, HANDLER, HANDLER_DESC);
		assertEquals(0, handler.access & Opcodes.ACC_STATIC, HANDLER + " must be an instance method, as the target is");
		AnnotationNode modify = annotation(handler.visibleAnnotations, handler.invisibleAnnotations,
			MODIFY_EXPRESSION_VALUE_ANNOTATION);
		assertNotNull(modify, HANDLER + " must carry @ModifyExpressionValue");
		assertEquals(List.of(APPLY_UPDATE_CHECKS + "()V"), listOf(value(modify, "method")));
		List<?> ats = (List<?>) value(modify, "at");
		assertNotNull(ats, HANDLER + " must set @At");
		assertEquals(1, ats.size());
		AnnotationNode at = (AnnotationNode) ats.get(0);
		assertEquals("INVOKE", value(at, "value"));
		assertEquals(CHECKS_FOR_UPDATES_TARGET, value(at, "target"));
	}

	/**
	 * Lists every method in the WalksyLib jar that calls {@code owner.name} or passes it as a method handle (a method
	 * reference compiles to an invokedynamic whose bootstrap arguments hold the handle), sorted. Handle users are
	 * suffixed " (handle)".
	 */
	private static List<String> references(String owner, String name) throws IOException {
		List<String> found = new ArrayList<>();
		for (ClassNode node : vendorClasses()) {
			for (MethodNode method : node.methods) {
				String user = node.name + "." + method.name + method.desc;
				for (AbstractInsnNode insn : method.instructions) {
					if (insn instanceof MethodInsnNode call && call.owner.equals(owner) && call.name.equals(name)) {
						found.add(user);
					} else if (insn instanceof InvokeDynamicInsnNode indy) {
						for (Object arg : indy.bsmArgs) {
							if (arg instanceof Handle handle && handle.getOwner().equals(owner) && handle.getName().equals(name)) {
								found.add(user + " (handle)");
							}
						}
					}
				}
			}
		}
		found.sort(null);
		return found;
	}

	/** Returns the first ModUpdates call at or after the given node, in instruction order. */
	private static MethodInsnNode nextModUpdatesCall(AbstractInsnNode from) {
		for (AbstractInsnNode insn = from; insn != null; insn = insn.getNext()) {
			if (insn instanceof MethodInsnNode call && call.owner.equals(MOD_UPDATES)) {
				return call;
			}
		}
		return null;
	}

	/** Returns the nearest following instruction with an opcode, skipping labels, line numbers and frames (opcode -1). */
	private static AbstractInsnNode nextInstruction(AbstractInsnNode insn) {
		AbstractInsnNode next = insn.getNext();
		while (next != null && next.getOpcode() == -1) {
			next = next.getNext();
		}
		return next;
	}

	/** Opens the WalksyLib jar that holds AppearanceConfig. Caching is off, so the caller owns and closes the JarFile. */
	private static JarFile vendorJar() throws IOException {
		URL url = WalksyLibUpdatesContractTest.class.getClassLoader().getResource(APPEARANCE + ".class");
		assertNotNull(url, "WalksyLib must be on the test classpath");
		assertEquals("jar", url.getProtocol(), "the WalksyLib classes must come from a jar");
		JarURLConnection connection = (JarURLConnection) url.openConnection();
		connection.setUseCaches(false);
		return connection.getJarFile();
	}

	private static List<ClassNode> vendorClasses() throws IOException {
		List<ClassNode> classes = new ArrayList<>();
		try (JarFile jar = vendorJar()) {
			Enumeration<JarEntry> entries = jar.entries();
			while (entries.hasMoreElements()) {
				JarEntry entry = entries.nextElement();
				if (entry.getName().startsWith(VENDOR_PACKAGE) && entry.getName().endsWith(".class")) {
					try (InputStream in = jar.getInputStream(entry)) {
						classes.add(parse(in.readAllBytes()));
					}
				}
			}
		}
		assertFalse(classes.isEmpty(), "the WalksyLib jar must hold classes under " + VENDOR_PACKAGE);
		return classes;
	}

	private static JsonObject readVendorMetadata() throws IOException {
		try (JarFile jar = vendorJar()) {
			ZipEntry entry = jar.getEntry(FABRIC_MOD_JSON);
			assertNotNull(entry, "the WalksyLib jar must declare " + FABRIC_MOD_JSON);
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

	/** Returns the element value the source sets, or null when it keeps the default. */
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

	/** ASM stores every array-valued annotation element as a List. */
	private static List<String> listOf(Object value) {
		List<String> found = new ArrayList<>();
		for (Object item : (List<?>) value) {
			found.add((String) item);
		}
		return found;
	}

	/** Mixin's annotations are CLASS retention, so ASM keeps them in the invisible list. Both lists are searched. */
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
		try (InputStream input = WalksyLibUpdatesContractTest.class.getClassLoader().getResourceAsStream(internalName + ".class")) {
			assertNotNull(input, internalName + " must be on the test classpath");
			return parse(input.readAllBytes());
		}
	}

	private static ClassNode parse(byte[] bytes) {
		ClassNode node = new ClassNode();
		new ClassReader(bytes).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
		return node;
	}

	private static JsonObject readResourceJson(String resource) throws IOException {
		try (InputStream in = WalksyLibUpdatesContractTest.class.getClassLoader().getResourceAsStream(resource)) {
			assertNotNull(in, "Missing " + resource + " on the test classpath");
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		}
	}
}
