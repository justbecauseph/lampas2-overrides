package lampas2overrides.betterendknockback;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Contract tests for the BetterEnd 26.201.6 knockback fix. The pinned BetterEnd jar is on the test runtime classpath and is
 * read with ASM and Gson, never loaded. The fix targets BetterEnd's handler by name through MixinSquared, so a renamed or
 * retyped handler, a moved injection point, or a priority that no longer applies BetterEnd's mixin first would fail at
 * startup or silently stop matching; these tests catch that before a release.
 */
class BetterEndKnockbackContractTest {

	private static final String VENDOR_MIXIN = "org/betterx/betterend/mixin/common/LivingEntityMixin";
	private static final String VENDOR_MIXIN_NAME = "org.betterx.betterend.mixin.common.LivingEntityMixin";
	private static final String VENDOR_CONFIG = "betterend.mixins.common.json";
	private static final String HANDLER = "be_increaseKnockback";
	private static final String HANDLER_DESC = "(D)D";
	private static final String KNOCKBACK_TARGET = "Lnet/minecraft/world/entity/LivingEntity;knockback(DDDLnet/minecraft/world/damagesource/DamageSource;F)V";

	private static final String OWN_MIXIN = "lampas2overrides/betterendknockback/mixin/BetterEndKnockbackMixin";
	private static final String OWN_CONFIG = "lampas2-overrides.betterendknockback.mixins.json";

	private static final String MIXIN_ANNOTATION = "Lorg/spongepowered/asm/mixin/Mixin;";
	private static final String MODIFY_ARG_ANNOTATION = "Lorg/spongepowered/asm/mixin/injection/ModifyArg;";
	private static final String TARGET_HANDLER_ANNOTATION = "Lcom/bawnorton/mixinsquared/TargetHandler;";
	private static final String INJECT_ANNOTATION = "Lorg/spongepowered/asm/mixin/injection/Inject;";

	@Test
	void auditedVersionIsTheJarOnTheClasspath() throws IOException {
		Pattern id = Pattern.compile("\"id\"\\s*:\\s*\"betterend\"");
		Pattern version = Pattern.compile("\"version\"\\s*:\\s*\"([^\"]+)\"");
		Enumeration<URL> mods = getClass().getClassLoader().getResources("fabric.mod.json");
		List<String> versions = new ArrayList<>();
		while (mods.hasMoreElements()) {
			try (InputStream in = mods.nextElement().openStream()) {
				String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
				if (id.matcher(text).find()) {
					Matcher m = version.matcher(text);
					assertTrue(m.find(), "BetterEnd's fabric.mod.json has no version");
					versions.add(m.group(1));
				}
			}
		}
		assertEquals(List.of(BetterEndKnockbackMixinPlugin.AUDITED_VERSION), versions, "BetterEnd versions on the test classpath");
	}

	@Test
	void vendorMixinIsCommonAndListed() throws IOException {
		JsonObject config = json(VENDOR_CONFIG);
		List<String> common = new ArrayList<>();
		for (JsonElement e : config.getAsJsonArray("mixins")) {
			common.add(e.getAsString());
		}
		assertTrue(common.contains("LivingEntityMixin"), VENDOR_CONFIG + " no longer lists LivingEntityMixin in mixins: " + common);
		assertEquals("org.betterx.betterend.mixin.common", config.get("package").getAsString());
	}

	@Test
	void vendorHandlerAddsTheMainHandItemsKnockbackToDealDefaultKnockback() throws IOException {
		ClassNode vendor = classNode(VENDOR_MIXIN);
		MethodNode handler = method(vendor, HANDLER, HANDLER_DESC);
		assertNotNull(handler, VENDOR_MIXIN + " has no " + HANDLER + HANDLER_DESC);
		assertTrue((handler.access & Opcodes.ACC_STATIC) == 0, HANDLER + " became static");

		AnnotationNode modifyArg = annotation(handler.visibleAnnotations, MODIFY_ARG_ANNOTATION);
		assertNotNull(modifyArg, HANDLER + " is no longer a @ModifyArg");
		assertEquals(List.of("dealDefaultKnockback"), value(modifyArg, "method"), HANDLER + " target method");
		AnnotationNode at = (AnnotationNode) value(modifyArg, "at");
		assertEquals(KNOCKBACK_TARGET, value(at, "target"), HANDLER + " injection point");
		Object index = value(modifyArg, "index");
		assertTrue(index == null || Integer.valueOf(0).equals(index), HANDLER + " no longer modifies the power argument: index " + index);

		// The defect: the handler adds the attacker's main-hand item's knockback to the argument.
		List<String> calls = new ArrayList<>();
		for (AbstractInsnNode insn : handler.instructions) {
			if (insn instanceof MethodInsnNode call) {
				calls.add(call.name);
			}
		}
		assertTrue(calls.contains("getMainHandItem") && calls.contains("be_getKnockback"),
			HANDLER + " no longer reads the main-hand item's knockback; re-audit whether the fix is still needed: " + calls);
	}

	@Test
	void ownMixinTargetsTheVendorHandlerAfterItIsMerged() throws IOException {
		ClassNode vendor = classNode(VENDOR_MIXIN);
		int vendorPriority = priority(vendor);

		ClassNode own = classNode(OWN_MIXIN);
		int ownPriority = priority(own);
		assertTrue(ownPriority > vendorPriority,
			"MixinSquared needs this mixin to apply after BetterEnd's: priority " + ownPriority + " vs " + vendorPriority);

		MethodNode handler = own.methods.stream()
			.filter(m -> annotation(m.visibleAnnotations, TARGET_HANDLER_ANNOTATION) != null)
			.findFirst().orElse(null);
		assertNotNull(handler, OWN_MIXIN + " has no @TargetHandler method");
		AnnotationNode target = annotation(handler.visibleAnnotations, TARGET_HANDLER_ANNOTATION);
		assertEquals(VENDOR_MIXIN_NAME, value(target, "mixin"));
		assertEquals(HANDLER, value(target, "name"));
		assertEquals("modify", value(target, "prefix"), "a @ModifyArg handler is merged with the modify prefix");
		AnnotationNode inject = annotation(handler.visibleAnnotations, INJECT_ANNOTATION);
		assertNotNull(inject, OWN_MIXIN + "'s handler is not an @Inject");
		assertEquals(Boolean.TRUE, value(inject, "cancellable"));
		assertEquals("(DLorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V", handler.desc,
			"the handler must take BetterEnd's double argument");

		JsonObject config = json(OWN_CONFIG);
		assertEquals("lampas2overrides.betterendknockback.BetterEndKnockbackMixinPlugin", config.get("plugin").getAsString());
		assertTrue(config.getAsJsonArray("mixins").toString().contains("BetterEndKnockbackMixin"));
		assertEquals(1, config.getAsJsonObject("injectors").get("defaultRequire").getAsInt());
	}

	private static int priority(ClassNode node) {
		AnnotationNode mixin = annotation(node.visibleAnnotations, MIXIN_ANNOTATION);
		if (mixin == null) {
			mixin = annotation(node.invisibleAnnotations, MIXIN_ANNOTATION);
		}
		assertNotNull(mixin, node.name + " has no @Mixin");
		Object priority = value(mixin, "priority");
		return priority == null ? 1000 : (Integer) priority;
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
