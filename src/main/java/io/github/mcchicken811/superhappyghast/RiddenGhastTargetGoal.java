package io.github.mcchicken811.superhappyghast;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.StopAttackingIfTargetInvalid;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * Often turns a mob that goes after a player on a Happy Ghast against the ghast instead, because it gives the player a
 * strong advantage.
 *
 * <p>It decides once each time the mob starts to target such a player, and also when the player it already targets gets on.
 * It doesn't matter how the mob came by its target, so it works for every mob, with goals or a brain, from vanilla or a mod.
 * The goal has no flags. It neither stops other goals nor waits for them, and is done as soon as it starts.
 */
public final class RiddenGhastTargetGoal extends Goal {
    /** How often a mob picks the ghast. */
    public static final float CHANCE = 0.66F;

    private final Mob mob;
    // What the mob targeted when this last looked, and the ghast that target rode.
    private @Nullable LivingEntity lastTarget;
    private @Nullable HappyGhast lastMount;

    /**
     * Creates the goal.
     *
     * @param mob the mob whose target may change
     */
    public RiddenGhastTargetGoal(Mob mob) {
        this.mob = mob;
    }

    static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof Mob mob && mob.getGoalSelector().getAvailableGoals().stream()
                    .noneMatch(goal -> goal.getGoal() instanceof RiddenGhastTargetGoal)) {
                // Without flags, the priority makes no difference.
                mob.getGoalSelector().addGoal(0, new RiddenGhastTargetGoal(mob));
            }
        });
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        HappyGhast mount = target instanceof Player && target.getVehicle() instanceof HappyGhast ghast ? ghast : null;
        boolean started = target != lastTarget || mount != lastMount;
        lastTarget = target;
        lastMount = mount;
        if (mount == null || !started) {
            return false;
        }
        // A mob on the same ghast stays after the player.
        return mob.canAttack(mount) && !mob.isAlliedTo(mount) && mob.getRootVehicle() != mount.getRootVehicle()
                && mob.getRandom().nextFloat() < CHANCE;
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }

    @Override
    public void start() {
        HappyGhast ghast = lastMount;
        if (ghast == null) {
            return;
        }
        var brain = mob.getBrain();
        if (brain.hasMemoryValue(MemoryModuleType.ATTACK_TARGET)) {
            // Some mobs forget their target after a while.
            brain.setMemoryWithExpiry(MemoryModuleType.ATTACK_TARGET, ghast,
                    brain.getTimeUntilExpiry(MemoryModuleType.ATTACK_TARGET));
        } else {
            mob.setTarget(ghast);
        }
        lastTarget = ghast;
        lastMount = null;
    }

    /**
     * Lets a mob with a brain keep a ghast as its target for as long as it would keep one of the players on it. Piglins and
     * others drop whatever they wouldn't have picked themselves.
     *
     * @param condition when the mob drops its target
     * @return the same, but for a ghast only if it also holds for every player on it
     */
    public static StopAttackingIfTargetInvalid.StopAttackCondition orForItsRiders(
            StopAttackingIfTargetInvalid.StopAttackCondition condition) {
        return (level, target) -> {
            if (!condition.test(level, target)) {
                return false;
            }
            if (target instanceof HappyGhast ghast) {
                for (Entity rider : ghast.getPassengers()) {
                    if (rider instanceof Player player && !condition.test(level, player)) {
                        return false;
                    }
                }
            }
            return true;
        };
    }
}
