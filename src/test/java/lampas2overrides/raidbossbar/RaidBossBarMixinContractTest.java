package lampas2overrides.raidbossbar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

final class RaidBossBarMixinContractTest {

	private static final String COMMON_CONFIG = "lampas2-overrides.raidbossbar.mixins.json";
	private static final String CLIENT_CONFIG = "lampas2-overrides.raidbossbar-client.mixins.json";
	private static final String LERPING_BOSS_EVENT = "net/minecraft/client/gui/components/LerpingBossEvent";
	private static final String BOSS_EVENT = "net/minecraft/world/BossEvent";

	@Test
	void registersUngatedCommonAndClientConfigs() throws IOException {
		JsonObject common = readJson(COMMON_CONFIG);
		assertTrue(common.get("required").getAsBoolean());
		assertEquals("lampas2overrides.raidbossbar.mixin", common.get("package").getAsString());
		assertFalse(common.has("plugin"));
		assertEquals(1, common.getAsJsonObject("injectors").get("defaultRequire").getAsInt());

		JsonObject client = readJson(CLIENT_CONFIG);
		assertTrue(client.get("required").getAsBoolean());
		assertEquals("lampas2overrides.client.raidbossbar.mixin", client.get("package").getAsString());
		assertFalse(client.has("plugin"));
		assertFalse(client.has("mixins"));
		assertEquals(1, client.getAsJsonObject("injectors").get("defaultRequire").getAsInt());

		JsonObject commonEntry = null;
		JsonObject clientEntry = null;
		for (JsonElement entry : readJson("fabric.mod.json").getAsJsonArray("mixins")) {
			JsonObject obj = entry.getAsJsonObject();
			String cfg = obj.get("config").getAsString();
			if (COMMON_CONFIG.equals(cfg)) {
				commonEntry = obj;
			} else if (CLIENT_CONFIG.equals(cfg)) {
				clientEntry = obj;
			}
		}
		assertNotNull(commonEntry, "fabric.mod.json must register " + COMMON_CONFIG);
		assertFalse(commonEntry.has("environment"), "common config must apply on both server and client");
		assertNotNull(clientEntry, "fabric.mod.json must register " + CLIENT_CONFIG);
		assertEquals("client", clientEntry.get("environment").getAsString());
	}

	@Test
	void vanillaLerpingBossEventMatchesClientMixinContract() throws IOException {
		Set<String> lerpingFields = new HashSet<>();
		Set<String> lerpingMethods = new HashSet<>();
		readShape(LERPING_BOSS_EVENT, lerpingFields, lerpingMethods);
		assertTrue(lerpingFields.contains("targetPercent:F"));
		assertTrue(lerpingMethods.contains("setProgress(F)V"));
		assertTrue(lerpingMethods.contains("getProgress()F"));

		Set<String> bossFields = new HashSet<>();
		readShape(BOSS_EVENT, bossFields, new HashSet<>());
		assertTrue(bossFields.contains("progress:F"));

		Set<String> shadowFields = new HashSet<>();
		Set<String> targetedMethods = new HashSet<>();
		try (InputStream in = RaidBossBarMixinContractTest.class.getClassLoader()
				.getResourceAsStream("lampas2overrides/client/raidbossbar/mixin/LerpingBossEventMixin.class")) {
			assertNotNull(in, "Missing compiled LerpingBossEventMixin");
			new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
				@Override
				public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
					return new FieldVisitor(Opcodes.ASM9) {
						@Override
						public AnnotationVisitor visitAnnotation(String desc, boolean visible) {
							if ("Lorg/spongepowered/asm/mixin/Shadow;".equals(desc)) {
								shadowFields.add(name + ":" + descriptor);
							}
							return null;
						}
					};
				}

				@Override
				public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
					return new MethodVisitor(Opcodes.ASM9) {
						@Override
						public AnnotationVisitor visitAnnotation(String desc, boolean visible) {
							if (!"Lorg/spongepowered/asm/mixin/injection/Inject;".equals(desc)
									&& !"Lorg/spongepowered/asm/mixin/injection/ModifyVariable;".equals(desc)) {
								return null;
							}
							return new AnnotationVisitor(Opcodes.ASM9) {
								@Override
								public AnnotationVisitor visitArray(String key) {
									if (!"method".equals(key)) {
										return null;
									}
									return new AnnotationVisitor(Opcodes.ASM9) {
										@Override
										public void visit(String unused, Object value) {
											targetedMethods.add((String) value);
										}
									};
								}
							};
						}
					};
				}
			}, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
		}
		assertEquals(Set.of("targetPercent:F"), shadowFields);
		assertEquals(Set.of("<init>", "setProgress(F)V", "getProgress()F"), targetedMethods);
	}

	@Test
	void raidBossBarMixinRunsBeforeLithiumPriority() throws IOException {
		int[] priority = {-1};
		try (InputStream in = RaidBossBarMixinContractTest.class.getClassLoader()
				.getResourceAsStream("lampas2overrides/raidbossbar/mixin/RaidBossBarMixin.class")) {
			assertNotNull(in, "Missing compiled RaidBossBarMixin");
			new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
				@Override
				public AnnotationVisitor visitAnnotation(String desc, boolean visible) {
					if (!"Lorg/spongepowered/asm/mixin/Mixin;".equals(desc)) {
						return null;
					}
					return new AnnotationVisitor(Opcodes.ASM9) {
						@Override
						public void visit(String name, Object value) {
							if ("priority".equals(name)) {
								priority[0] = (Integer) value;
							}
						}
					};
				}
			}, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
		}
		assertEquals(900, priority[0], "RaidBossBarMixin must run at priority < 1000 (before Lithium RaidMixin#onTick)");
	}

	private static void readShape(String internalName, Set<String> fields, Set<String> methods) throws IOException {
		try (InputStream in = RaidBossBarMixinContractTest.class.getClassLoader()
				.getResourceAsStream(internalName + ".class")) {
			assertNotNull(in, "Missing " + internalName + " on test classpath");
			new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
				@Override
				public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
					fields.add(name + ":" + descriptor);
					return null;
				}

				@Override
				public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
					methods.add(name + descriptor);
					return null;
				}
			}, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
		}
	}

	private static JsonObject readJson(String resource) throws IOException {
		try (InputStream in = RaidBossBarMixinContractTest.class.getClassLoader().getResourceAsStream(resource)) {
			assertNotNull(in, "Missing " + resource + " on test classpath");
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		}
	}
}
