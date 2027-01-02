package lampas2overrides.pvptoggle;

import java.util.UUID;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.illager.Evoker;
import net.minecraft.world.level.GameType;
import net.spell_engine.SpellEngineMod;
import net.spell_engine.internals.target.EntityRelation;
import net.spell_engine.internals.target.EntityRelations;
import vilantious.pvptoggle.PvPToggleCore;
import vilantious.pvptoggle.config.ConfigManager;

/**
 * Verifies with the real PvP Toggle and Spell Engine jars that Evoker-owned Vexes (both with a living Evoker and after
 * the Evoker dies) can be attacked with PvP off, do not combat-flag the attacker with PvP on, and resolve as HOSTILE
 * in Spell Engine, while another player's tamed Wolf (online or offline owner) remains protected.
 */
public final class PvPToggleVexGameTests {

	@GameTest
	public void vexesAreAttackableWhilePlayerTameablesStayProtected(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		boolean prevProtectTameables = ConfigManager.getInstance().protectTameables;
		EntityRelation prevAbsentRelation = SpellEngineMod.config.player_relation_to_absent_owner_pets;
		ConfigManager.getInstance().protectTameables = true;
		SpellEngineMod.config.player_relation_to_absent_owner_pets = EntityRelation.FRIENDLY;

		ServerPlayer attacker = joinPlayer(level, "vex-atk");
		ServerPlayer otherOwner = joinPlayer(level, "vex-own");
		try {
			attacker.setGameMode(GameType.SURVIVAL);
			otherOwner.setGameMode(GameType.SURVIVAL);
			if (PvPToggleCore.isPvPToggled(attacker)) {
				PvPToggleCore.togglePvP(attacker);
			}
			helper.assertFalse(PvPToggleCore.isPvPToggled(attacker), "attacker should start with PvP off");

			Evoker evoker = helper.spawnWithNoFreeWill(EntityTypes.EVOKER, new BlockPos(2, 2, 2));
			Vex vex = helper.spawnWithNoFreeWill(EntityTypes.VEX, new BlockPos(2, 2, 3));
			vex.setOwner(evoker);
			helper.assertTrue(vex.getOwnerReference() != null, "vex must have non-null owner reference");

			// 1. Evoker-owned Vex with PvP OFF: attack must succeed.
			float healthBefore = vex.getHealth();
			boolean hitAliveOwner = vex.hurtServer(level, level.damageSources().playerAttack(attacker), 2.0F);
			helper.assertTrue(hitAliveOwner, "player with PvP off must be able to damage an Evoker-owned Vex");
			helper.assertTrue(vex.getHealth() < healthBefore, "Vex health must decrease when attacked");
			helper.assertTrue(
				EntityRelations.getRelation(attacker, vex) == EntityRelation.HOSTILE,
				"Spell Engine must treat Evoker-owned Vex as HOSTILE");

			// 2. Evoker-owned Vex with PvP ON: attacking Vex must not combat-flag attacker.
			PvPToggleCore.togglePvP(attacker);
			PvPToggleCore.clearFlagOnKilled(attacker);
			vex.invulnerableTime = 0;
			boolean hitWithPvpOn = vex.hurtServer(level, level.damageSources().playerAttack(attacker), 1.0F);
			helper.assertTrue(hitWithPvpOn, "player with PvP on must be able to damage Vex");
			helper.assertFalse(
				PvPToggleCore.isPlayerFlagged(attacker),
				"attacking an Evoker-owned Vex must not combat-flag the attacker");
			PvPToggleCore.togglePvP(attacker);

			// 3. Orphaned Vex (Evoker discarded, ownerReference still non-null, getOwner() == null).
			evoker.discard();
			helper.assertTrue(vex.getOwnerReference() != null, "orphaned Vex keeps ownerReference");
			helper.assertTrue(vex.getOwner() == null, "orphaned Vex has null resolved owner");
			vex.invulnerableTime = 0;
			float orphanedBefore = vex.getHealth();
			boolean hitOrphaned = vex.hurtServer(level, level.damageSources().playerAttack(attacker), 2.0F);
			helper.assertTrue(hitOrphaned, "player with PvP off must be able to damage an orphaned Vex");
			helper.assertTrue(vex.getHealth() < orphanedBefore, "orphaned Vex health must decrease");
			helper.assertTrue(
				EntityRelations.getRelation(attacker, vex) == EntityRelation.HOSTILE,
				"Spell Engine must treat orphaned Vex as HOSTILE, not absent-owner FRIENDLY");

			// 4. Another player's tamed Wolf (owner online) stays protected when PvP is OFF.
			Wolf otherWolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new BlockPos(3, 2, 2));
			otherWolf.tame(otherOwner);
			float wolfBefore = otherWolf.getHealth();
			boolean hitOtherWolf = otherWolf.hurtServer(level, level.damageSources().playerAttack(attacker), 2.0F);
			helper.assertFalse(hitOtherWolf, "another player's tamed Wolf must stay protected with PvP off");
			helper.assertTrue(otherWolf.getHealth() == wolfBefore, "protected Wolf health must not change");

			// 5. Another player's tamed Wolf (owner offline/removed) stays protected and FRIENDLY in Spell Engine.
			level.getServer().getPlayerList().remove(otherOwner);
			otherOwner = null;
			helper.assertTrue(otherWolf.getOwnerReference() != null, "offline owner Wolf keeps ownerReference");
			helper.assertTrue(otherWolf.getOwner() == null, "offline owner Wolf has null resolved owner");
			boolean hitOfflineWolf = otherWolf.hurtServer(level, level.damageSources().playerAttack(attacker), 2.0F);
			helper.assertFalse(hitOfflineWolf, "offline player's tamed Wolf must stay protected with PvP off");
			helper.assertTrue(
				EntityRelations.getRelation(attacker, otherWolf) == EntityRelation.FRIENDLY,
				"Spell Engine must keep absent-owner FRIENDLY relation for offline player's Wolf");

			// 6. Attacker's own tamed Wolf and untamed Wolf still return true from isNotValidTameable.
			Wolf ownWolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new BlockPos(3, 2, 3));
			ownWolf.tame(attacker);
			helper.assertTrue(
				PvPToggleCore.isNotValidTameable(ownWolf, attacker),
				"attacker's own tamed Wolf must not be blocked by PvP Toggle");
			Wolf wildWolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new BlockPos(3, 2, 4));
			helper.assertTrue(
				PvPToggleCore.isNotValidTameable(wildWolf, attacker),
				"untamed Wolf must not be blocked by PvP Toggle");
		} finally {
			ConfigManager.getInstance().protectTameables = prevProtectTameables;
			SpellEngineMod.config.player_relation_to_absent_owner_pets = prevAbsentRelation;
			level.getServer().getPlayerList().remove(attacker);
			if (otherOwner != null) {
				level.getServer().getPlayerList().remove(otherOwner);
			}
		}
		helper.succeed();
	}

	private static ServerPlayer joinPlayer(ServerLevel level, String prefix) {
		String name = prefix + "-" + UUID.randomUUID().toString().substring(0, 6);
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
		ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
		return player;
	}
}
