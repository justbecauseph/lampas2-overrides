package lampas2overrides.client.jadecustomname;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Pins the Jade 26.2.11 bytecode the jadecustomname mixins inject into. The classes are read with ASM from the test
 * runtime classpath and never loaded. Both mixins run with {@code defaultRequire: 1}, so each target must hold exactly
 * one matching call.
 */
class JadeCustomNameContractTest {

	private static final String COMPONENT = "net/minecraft/network/chat/Component";

	@Test
	void ownerLineFormatsTheOwnerNameThroughOneTranslatableCall() throws IOException {
		MethodNode appendTooltip = method("snownee/jade/addon/vanilla/AnimalOwnerProvider$Client", "appendTooltip",
			"(Lsnownee/jade/api/ITooltip;Lsnownee/jade/api/EntityAccessor;Lsnownee/jade/api/config/IPluginConfig;)V");
		assertEquals(1, countCalls(appendTooltip, COMPONENT, "translatable",
			"(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"));
		// The client's own lookup yields the bare profile name, which the mixin swaps for the synced tab-list name.
		assertEquals(1, countCalls(appendTooltip, "snownee/jade/util/ClientProxy", "lookupPlayerName",
			"(Ljava/util/UUID;)Ljava/lang/String;"));
		assertEquals(1, countCalls(appendTooltip, COMPONENT, "literal",
			"(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"));
	}

	@Test
	void entityTitleReadsTheDisplayNameOnce() throws IOException {
		MethodNode getEntityName = method("snownee/jade/addon/core/ObjectNameProvider", "getEntityName",
			"(Lnet/minecraft/world/entity/Entity;Z)Lnet/minecraft/network/chat/Component;");
		assertEquals(1, countCalls(getEntityName, "net/minecraft/world/entity/Entity", "getDisplayName",
			"()Lnet/minecraft/network/chat/Component;"));
	}

	private static MethodNode method(String owner, String name, String desc) throws IOException {
		try (InputStream input = JadeCustomNameContractTest.class.getClassLoader().getResourceAsStream(owner + ".class")) {
			assertNotNull(input, owner + " must be on the test runtime classpath (Jade 26.2.11)");
			ClassNode node = new ClassNode();
			new ClassReader(input).accept(node, 0);
			for (MethodNode method : node.methods) {
				if (method.name.equals(name) && method.desc.equals(desc)) {
					return method;
				}
			}
		}
		throw new AssertionError(owner + "#" + name + desc + " is missing");
	}

	private static int countCalls(MethodNode method, String owner, String name, String desc) {
		int count = 0;
		for (AbstractInsnNode insn : method.instructions) {
			if (insn instanceof MethodInsnNode call && call.owner.equals(owner) && call.name.equals(name)
				&& call.desc.equals(desc)) {
				count++;
			}
		}
		return count;
	}
}
