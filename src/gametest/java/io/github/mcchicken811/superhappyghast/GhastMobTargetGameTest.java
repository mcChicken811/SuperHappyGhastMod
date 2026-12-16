package io.github.mcchicken811.superhappyghast;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;

/** Mobs that go after a player on a ghast often attack the ghast. */
public class GhastMobTargetGameTest {
    private static HappyGhast ghast(GameTestHelper test) {
        return test.spawnWithNoFreeWill(EntityTypes.HAPPY_GHAST, 3, 1, 2);
    }

    private static Player rider(GameTestHelper test, HappyGhast ghast) {
        Player rider = MockPlayers.survival(test);
        test.assertTrue(rider.startRiding(ghast, true, false), "Player could not mount");
        return rider;
    }

    /** Targets someone, and has the goal decide as it would in the mob's next tick. */
    private static LivingEntity decide(Mob mob, RiddenGhastTargetGoal goal, LivingEntity target) {
        mob.setTarget(null);
        goal.canUse();
        mob.setTarget(target);
        if (goal.canUse()) {
            goal.start();
        }
        LivingEntity chosen = mob.getTarget();
        if (chosen == null) {
            throw new AssertionError("The mob lost its target");
        }
        return chosen;
    }

    @GameTest
    public void twoThirdsOfTheTimeTheGhastIsTheTarget(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player rider = rider(test, ghast);
        Zombie zombie = test.spawnWithNoFreeWill(EntityTypes.ZOMBIE, 3, 1, 6);
        RiddenGhastTargetGoal goal = new RiddenGhastTargetGoal(zombie);
        int times = 2_000;
        int ghasts = 0;
        for (int i = 0; i < times; i++) {
            ghasts += decide(zombie, goal, rider) == ghast ? 1 : 0;
        }
        double share = (double) ghasts / times;
        // Five standard deviations.
        test.assertTrue(Math.abs(share - RiddenGhastTargetGoal.CHANCE) < 0.055, "The ghast was picked " + share);
        test.succeed();
    }

    @GameTest
    public void theMobDecidesOncePerTarget(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player rider = rider(test, ghast);
        Zombie zombie = test.spawnWithNoFreeWill(EntityTypes.ZOMBIE, 3, 1, 6);
        RiddenGhastTargetGoal goal = new RiddenGhastTargetGoal(zombie);
        while (decide(zombie, goal, rider) != rider) {
            // Until the mob stays with the player.
        }
        for (int i = 0; i < 200; i++) {
            // As vanilla's goals set it again and again.
            zombie.setTarget(rider);
            test.assertFalse(goal.canUse(), "The mob should have decided already");
        }
        while (decide(zombie, goal, rider) != ghast) {
            // Until it picks the ghast.
        }
        test.assertFalse(goal.canUse(), "The mob should stay with the ghast");

        // Someone it already targets gets on.
        int picked = 0;
        for (int i = 0; i < 40; i++) {
            rider.stopRiding();
            test.assertTrue(decide(zombie, goal, rider) == rider, "A player on foot should stay the target");
            test.assertTrue(rider.startRiding(ghast, true, false), "Player could not mount again");
            picked += goal.canUse() ? 1 : 0;
        }
        test.assertTrue(picked > 10 && picked < 40, "Getting on should count as a new target, but " + picked + " of 40 did");

        // A mob on the same ghast stays after the player.
        test.assertTrue(zombie.startRiding(ghast, true, false), "Zombie could not mount");
        for (int i = 0; i < 40; i++) {
            test.assertTrue(decide(zombie, goal, rider) == rider, "A mob aboard shouldn't attack its own ghast");
        }
        test.succeed();
    }

    @GameTest(maxTicks = 600)
    public void aZombieFindsThePlayerAndHitsTheGhast(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        ServerPlayer rider = MockPlayers.survivalInLevel(test);
        test.assertTrue(rider.startRiding(ghast, true, false), "Player could not mount");
        Zombie zombie = test.spawn(EntityTypes.ZOMBIE, 3, 1, 6);
        // It finds the player by itself. If it stays with them, it has to look again.
        test.onEachTick(() -> {
            if (zombie.getTarget() == rider && zombie.tickCount % 20 == 0) {
                zombie.setTarget(null);
            }
        });
        test.succeedWhen(() -> {
            test.assertTrue(zombie.getTarget() == ghast, "The zombie targets " + zombie.getTarget());
            test.assertTrue(ghast.getHealth() < ghast.getMaxHealth(), "The zombie hasn't hit the ghast");
            MockPlayers.leave(rider);
        });
    }

    @GameTest(maxTicks = 600)
    public void aPiglinBruteKeepsTheGhastAsItsTarget(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        ServerPlayer rider = MockPlayers.survivalInLevel(test);
        test.assertTrue(rider.startRiding(ghast, true, false), "Player could not mount");
        PiglinBrute brute = test.spawn(EntityTypes.PIGLIN_BRUTE, 3, 1, 6);
        brute.setImmuneToZombification(true);
        int[] kept = {0};
        test.onEachTick(() -> {
            LivingEntity target = brute.getTarget();
            kept[0] = target == ghast ? kept[0] + 1 : 0;
            if (target == rider && brute.tickCount % 20 == 0) {
                brute.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
            }
        });
        test.succeedWhen(() -> {
            test.assertTrue(kept[0] > 40, "The brute has kept the ghast as its target for " + kept[0] + " ticks");
            test.assertTrue(ghast.getHealth() < ghast.getMaxHealth(), "The brute hasn't hit the ghast");
            MockPlayers.leave(rider);
        });
    }
}
