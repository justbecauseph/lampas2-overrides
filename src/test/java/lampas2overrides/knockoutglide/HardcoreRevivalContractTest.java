package lampas2overrides.knockoutglide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.net.JarURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Enumeration;
import java.util.HexFormat;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Bytecode contract test, not a behaviour test. It reads, with ASM and without loading them, the Hardcore Revival member
 * {@link KnockoutGlide} resolves by name from the pinned Hardcore Revival jar on the test runtime classpath, and the vanilla
 * 26.2 glide code the mixin relies on. It also pins the inspected jar, so a change to {@code hardcore_revival_version} has to
 * be re-inspected. The plugin itself applies to any installed release; this is the contract that was checked. The facts were
 * first read with javap on the dev-server jar (SHA-256 45488de7…4697), the same bytes as Modrinth version NqBY7aOQ. The jar
 * is {@code testRuntimeOnly}.
 */
class HardcoreRevivalContractTest {

	private static final String JAR_SHA256 = "45488de76de6993d2149e7bf2c892453751b44e4e54259bcd8dd04eac8e64697";

	@Test
	void jarIsTheInspectedOne() throws Exception {
		assertEquals(JAR_SHA256, sha256(Files.readAllBytes(hardcoreRevivalJar())), "Hardcore Revival jar on the test classpath");
	}

	@Test
	void modIdIsTheGatedOne() throws Exception {
		try (ZipFile jar = new ZipFile(hardcoreRevivalJar().toFile())) {
			ZipEntry metadata = jar.getEntry("fabric.mod.json");
			assertNotNull(metadata, "fabric.mod.json in the Hardcore Revival jar");
			String json = new String(jar.getInputStream(metadata).readAllBytes(), StandardCharsets.UTF_8);
			assertTrue(json.contains("\"id\": \"" + KnockoutGlide.HARDCORE_REVIVAL_MOD_ID + "\""), "mod id in fabric.mod.json");
		}
	}

	@Test
	void knockoutLookupHasTheResolvedShape() throws Exception {
		ClassNode manager = read(KnockoutGlide.MANAGER_CLASS);
		MethodNode isKnockedOut = method(manager, KnockoutGlide.IS_KNOCKED_OUT, "(Lnet/minecraft/world/entity/player/Player;)Z");
		assertTrue((manager.access & Opcodes.ACC_PUBLIC) != 0, manager.name + " is public");
		assertTrue((isKnockedOut.access & Opcodes.ACC_PUBLIC) != 0, "isKnockedOut is public");
		assertTrue((isKnockedOut.access & Opcodes.ACC_STATIC) != 0, "isKnockedOut is static");
	}

	/** If Hardcore Revival starts handling gliding itself, this fix has to be re-audited against it. */
	@Test
	void hardcoreRevivalDoesNotTouchGliding() throws Exception {
		int classes = 0;
		try (ZipFile jar = new ZipFile(hardcoreRevivalJar().toFile())) {
			Enumeration<? extends ZipEntry> entries = jar.entries();
			while (entries.hasMoreElements()) {
				ZipEntry entry = entries.nextElement();
				if (!entry.getName().endsWith(".class")) {
					continue;
				}
				classes++;
				String constants = new String(jar.getInputStream(entry).readAllBytes(), StandardCharsets.ISO_8859_1);
				assertFalse(constants.contains("canGlide"), entry.getName() + " names canGlide");
				assertFalse(constants.contains("FallFlying"), entry.getName() + " names a fall-flying member");
			}
		}
		assertTrue(classes > 0, "classes in the Hardcore Revival jar");
	}

	@Test
	void vanillaReadsPlayerCanGlideToStopAndToStartAGlide() throws Exception {
		ClassNode player = read("net.minecraft.world.entity.player.Player");
		method(player, "canGlide", "()Z");
		assertTrue(calls(method(player, "tryToStartFallFlying", "()Z"), "canGlide", "()Z"),
				"Player.tryToStartFallFlying calls canGlide");

		ClassNode living = read("net.minecraft.world.entity.LivingEntity");
		MethodNode updateFallFlying = method(living, "updateFallFlying", "()V");
		assertTrue(calls(updateFallFlying, "canGlide", "()Z"), "LivingEntity.updateFallFlying calls canGlide");
		assertTrue(calls(updateFallFlying, "setSharedFlag", "(IZ)V"), "LivingEntity.updateFallFlying clears the fall-flying flag");
		assertTrue(calls(method(living, "aiStep", "()V"), "updateFallFlying", "()V"), "LivingEntity.aiStep calls updateFallFlying");
	}

	private static boolean calls(MethodNode method, String name, String descriptor) {
		for (AbstractInsnNode insn : method.instructions) {
			if (insn instanceof MethodInsnNode call && call.name.equals(name) && call.desc.equals(descriptor)) {
				return true;
			}
		}
		return false;
	}

	private static MethodNode method(ClassNode owner, String name, String descriptor) {
		List<MethodNode> found = owner.methods.stream()
				.filter(method -> method.name.equals(name) && method.desc.equals(descriptor))
				.toList();
		assertEquals(1, found.size(), owner.name + "." + name + descriptor);
		return found.get(0);
	}

	private static ClassNode read(String className) throws Exception {
		try (InputStream input = HardcoreRevivalContractTest.class.getClassLoader().getResourceAsStream(resource(className))) {
			assertNotNull(input, className + " is not on the test classpath");
			ClassNode node = new ClassNode();
			new ClassReader(input.readAllBytes()).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
			return node;
		}
	}

	private static Path hardcoreRevivalJar() throws Exception {
		URL url = HardcoreRevivalContractTest.class.getClassLoader().getResource(resource(KnockoutGlide.MANAGER_CLASS));
		assertNotNull(url, "Hardcore Revival is not on the test classpath");
		return Path.of(((JarURLConnection) url.openConnection()).getJarFileURL().toURI());
	}

	private static String resource(String className) {
		return className.replace('.', '/') + ".class";
	}

	private static String sha256(byte[] bytes) throws Exception {
		return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
	}
}
