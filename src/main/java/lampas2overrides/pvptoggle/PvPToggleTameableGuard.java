package lampas2overrides.pvptoggle;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/**
 * Identifies entities that must not be protected as player-owned tameables by PvP Toggle.
 *
 * <p>In Minecraft 26.2, {@code Vex} (and Illager Invasion's {@code Surrendered extends Vex}) implements
 * {@link OwnableEntity} with its summoning {@code Mob} as owner, and retains that non-null owner reference even after
 * the summoner dies. PvP Toggle's {@code PvPToggleCore#isNotValidTameable} checks only {@code entity instanceof
 * OwnableEntity}, {@code getOwnerReference() != null}, and {@code attacker == getOwner()}, which misclassifies hostile
 * summons as another player's tamed pet.
 */
public final class PvPToggleTameableGuard {

	private PvPToggleTameableGuard() {
	}

	/**
	 * Returns {@code true} when {@code entity} is a hostile {@link Enemy} or an {@link OwnableEntity} whose currently
	 * resolved owner is a non-{@link Player} entity. Returns {@code false} for player-owned tameables (including when
	 * their player owner is offline or in another dimension, where {@link OwnableEntity#getOwner()} is {@code null})
	 * and for {@code null}.
	 */
	public static boolean isNotPlayerTameable(Entity entity) {
		if (entity instanceof Enemy) {
			return true;
		}
		if (entity instanceof OwnableEntity ownable) {
			LivingEntity owner = ownable.getOwner();
			return owner != null && !(owner instanceof Player);
		}
		return false;
	}
}
