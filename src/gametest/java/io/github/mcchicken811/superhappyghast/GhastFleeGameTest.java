package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.flee.FleeAttitude;
import io.github.mcchicken811.superhappyghast.flee.FleePayload;
import io.github.mcchicken811.superhappyghast.flee.FleeRules;
import io.github.mcchicken811.superhappyghast.flee.FleeStamina;
import io.github.mcchicken811.superhappyghast.flee.GhastFlee;
import io.github.mcchicken811.superhappyghast.shield.GhastShields;
import io.github.mcchicken811.superhappyghast.shield.ShieldSide;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Quaternionf;

public class GhastFleeGameTest {
    // Facing south and rolled a quarter turn right, so the ghast's right side (west) points down and its top west.
    private static final Quaterniond ROLLED = FleeAttitude.upright(0.0).rotateZ(Math.PI / 2.0);

    private static HappyGhast ghast(GameTestHelper test) {
        HappyGhast ghast = test.spawnWithNoFreeWill(EntityTypes.HAPPY_GHAST, 3, 2, 3);
        ghast.setYRot(0.0F);
        ghast.yBodyRot = 0.0F;
        ghast.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.HARNESS.white()));
        return ghast;
    }

    private static Player rider(GameTestHelper test, HappyGhast ghast) {
        Player player = MockPlayers.survival(test);
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        test.assertTrue(player.startRiding(ghast, true, false), "Player could not mount");
        return player;
    }

    private static FleePayload fleeing(Quaterniond attitude, boolean boost) {
        return new FleePayload(true, new Quaternionf(attitude), boost ? 1 : 0, boost);
    }

    @GameTest
    public void fleeingTurnsTheWholeBodyAboutItsCentre(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast);
        Vec3 levelMouth = HappyGhastMouth.worldPosition(ghast);
        GhastFlee.request(pilot, fleeing(ROLLED, false));
        GhastFlee.tick(ghast);
        test.assertTrue(GhastFlee.attitude(ghast).fleeing(), "The ghast should be fleeing");

        // The seat was 2 blocks above the centre. The body's up direction now points west.
        Vec3 centre = ghast.position().add(0.0, 2.0, 0.0);
        ghast.positionRider(pilot);
        Vec3 seat = pilot.position().subtract(centre);
        test.assertTrue(seat.x < -1.0 && Math.abs(seat.y) < 0.1 && seat.z > 1.0, "The seat didn't roll: " + seat);
        Vec3 mouth = HappyGhastMouth.worldPosition(ghast);
        double below = centre.y - levelMouth.y;
        test.assertTrue(mouth.distanceTo(new Vec3(centre.x + below, centre.y, levelMouth.z)) < 0.01,
                "The mouth didn't roll with the body: " + mouth.subtract(centre));
        Vec3 point = new Vec3(1.2, 3.4, -0.7);
        test.assertTrue(GhastFrame.toLocal(ghast, GhastFrame.toWorld(ghast, point)).distanceTo(point) < 1.0E-6,
                "The frame should convert both ways");
        test.succeed();
    }

    @GameTest(maxTicks = 100)
    public void lettingGoLevelsOutAndKeepsTheStamina(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast);
        GhastFlee.request(pilot, fleeing(ROLLED, true));
        test.runAfterDelay(5, () -> {
            GhastFlee.request(pilot, FleePayload.STOP);
            test.assertFalse(GhastFlee.isFleeing(ghast), "Letting go should end flee mode");
        });
        test.runAfterDelay(10, () -> {
            test.assertTrue(GhastFlee.attitude(ghast).active() && !GhastFlee.attitude(ghast).fleeing(),
                    "The ghast should be levelling out");
            double stamina = GhastFlee.stamina(ghast);
            test.assertTrue(stamina < 0.98 && stamina > 0.8, "Stamina should have drained a little: " + stamina);
        });
        test.runAfterDelay(8 + FleeAttitude.RECOVERY_TICKS, () -> {
            test.assertFalse(GhastFlee.attitude(ghast).active(), "The ghast should be level again");
            test.assertTrue(GhastFlee.stamina(ghast) < 1.0, "Stamina should refill slowly, not at once");
            test.succeed();
        });
    }

    @GameTest
    public void onlyAPilotOnAHarnessedGhastWithStaminaCanFlee(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast);
        Player passenger = rider(test, ghast);
        GhastFlee.request(passenger, fleeing(ROLLED, false));
        test.assertFalse(GhastFlee.isFleeing(ghast), "A passenger started fleeing");
        ghast.setItemSlot(EquipmentSlot.BODY, ItemStack.EMPTY);
        GhastFlee.request(pilot, fleeing(ROLLED, false));
        test.assertFalse(GhastFlee.isFleeing(ghast), "A ghast without a harness fled");
        ghast.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.HARNESS.white()));
        long time = test.getLevel().getGameTime();
        ghast.setAttached(GhastFlee.STAMINA, new FleeStamina(FleeStamina.MIN_TO_START / 2.0, time));
        GhastFlee.request(pilot, fleeing(ROLLED, false));
        test.assertFalse(GhastFlee.isFleeing(ghast), "An exhausted ghast fled");
        ghast.setAttached(GhastFlee.STAMINA, new FleeStamina(1.0, time));
        GhastFlee.request(pilot, new FleePayload(true, new Quaternionf(0, 0, 0, Float.NaN), 0, false));
        test.assertFalse(GhastFlee.isFleeing(ghast), "A broken attitude was accepted");
        GhastFlee.request(pilot, fleeing(ROLLED, false));
        test.assertTrue(GhastFlee.isFleeing(ghast), "The pilot should be able to flee");
        test.succeed();
    }

    @GameTest
    public void aFleeingPilotCanOnlyFly(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast);
        Player passenger = rider(test, ghast);
        GhastShields.setShield(ghast, ShieldSide.LEFT.slot(1), new ItemStack(Items.SHIELD));
        GhastShields.request(pilot, true);
        test.assertTrue(GhastShields.guard(ghast).raised(), "Shields should be up before fleeing");
        GhastFlee.request(pilot, fleeing(FleeAttitude.upright(0.0), false));
        test.assertFalse(GhastShields.guard(ghast).raised(), "Fleeing should lower the shields");
        GhastShields.request(pilot, true);
        test.assertFalse(GhastShields.guard(ghast).raised(), "Shields went up while fleeing");
        GhastFireballs.fire(pilot, 0.0F, 4.0);
        test.assertEntityNotPresent(SuperHappyGhastEntities.CHARGED_FIREBALL);
        test.assertTrue(UseItemCallback.EVENT.invoker().interact(pilot, test.getLevel(), InteractionHand.MAIN_HAND)
                == InteractionResult.FAIL, "The pilot could use an item");
        test.assertTrue(UseItemCallback.EVENT.invoker().interact(passenger, test.getLevel(), InteractionHand.MAIN_HAND)
                == InteractionResult.PASS, "Passengers should keep their hands free");
        test.succeed();
    }

    @GameTest
    public void nobodyStandsOnAFleeingGhast(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast);
        // Vanilla makes the ghast solid, and pilotless, while a player stands on it.
        Player standing = MockPlayers.survival(test);
        pilot.stopRiding();
        test.assertTrue(ghast.isOnStillTimeout() && ghast.canBeCollidedWith(standing),
                "Just after a rider leaves, the ghast should be solid");
        test.assertTrue(pilot.startRiding(ghast, true, false), "Pilot could not mount again");
        GhastFlee.request(pilot, fleeing(FleeAttitude.upright(0.0), false));
        test.assertFalse(ghast.canBeCollidedWith(standing), "A fleeing ghast should not be solid");
        test.assertTrue(ghast.getControllingPassenger() == pilot, "A fleeing ghast should keep its pilot");
        test.succeed();
    }

    @GameTest(maxTicks = 60)
    public void exhaustionAndSilenceEndFleeing(GameTestHelper test) {
        HappyGhast tired = ghast(test);
        Player pilot = rider(test, tired);
        tired.setAttached(GhastFlee.STAMINA, new FleeStamina(0.11, test.getLevel().getGameTime()));
        // Boosting costs about 0.008 a tick, so this lasts about 13 ticks, less than the silence limit.
        GhastFlee.request(pilot, fleeing(FleeAttitude.upright(0.0), true));
        test.runAfterDelay(8, () -> test.assertTrue(GhastFlee.isFleeing(tired), "Stamina ran out too early"));
        test.runAfterDelay(16, () -> {
            test.assertFalse(GhastFlee.isFleeing(tired), "Fleeing should end without stamina");
            tired.setAttached(GhastFlee.STAMINA, new FleeStamina(1.0, test.getLevel().getGameTime()));
            GhastFlee.request(pilot, fleeing(FleeAttitude.upright(0.0), false));
        });
        test.runAfterDelay(16 + GhastFlee.SILENCE_TICKS + 4, () -> {
            test.assertFalse(GhastFlee.isFleeing(tired), "Fleeing should end when the client goes quiet");
            test.succeed();
        });
    }

    // Tests share the server's rules, so each one puts them back before its tick ends.
    private static void withRules(FleeRules rules, Runnable check) {
        FleeRules before = GhastFlee.serverRules();
        GhastFlee.setServerRules(rules);
        try {
            check.run();
        } finally {
            GhastFlee.setServerRules(before);
        }
    }

    @GameTest
    public void shootingWhileFleeingIsAnOption(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast);
        GhastFlee.request(pilot, fleeing(ROLLED, false));
        GhastFlee.tick(ghast);
        // The pilot's known movement is the ghast's: half a block a tick the way it faces.
        pilot.setDeltaMovement(0.0, 0.0, 0.5);
        withRules(new FleeRules(false, 1.0), () -> GhastFireballs.fire(pilot, 0.0F, 4.0));
        test.assertEntityNotPresent(SuperHappyGhastEntities.CHARGED_FIREBALL);
        withRules(new FleeRules(true, 1.0), () -> GhastFireballs.fire(pilot, 0.0F, 4.0));
        var fireballs = test.getEntities(SuperHappyGhastEntities.CHARGED_FIREBALL);
        test.assertTrue(fireballs.size() == 1, "Expected one fireball, found " + fireballs.size());
        double speed = fireballs.getFirst().getDeltaMovement().z;
        test.assertTrue(speed > 0.55, "The shot should carry the ghast's speed, was " + speed);

        // The aim starts at the pilot's tilted eyes. On this roll, up is west.
        ghast.positionRider(pilot);
        Vec3 eye = GhastFireballs.pilotEye(ghast, pilot).subtract(pilot.position());
        test.assertTrue(eye.x < -1.0 && Math.abs(eye.y) < 0.01, "The aim should start at the tilted eyes: " + eye);
        test.succeed();
    }

    @GameTest
    public void theDrainMultiplierAppliesAndZeroIsFree(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast);
        long now = test.getLevel().getGameTime();
        double[] left = new double[2];
        for (int i = 0; i < left.length; i++) {
            ghast.setAttached(GhastFlee.STAMINA, new FleeStamina(0.5, now));
            withRules(new FleeRules(false, i + 1.0), () -> {
                GhastFlee.request(pilot, fleeing(FleeAttitude.upright(0.0), true));
                GhastFlee.tick(ghast);
            });
            left[i] = GhastFlee.stamina(ghast);
            GhastFlee.stop(ghast);
        }
        test.assertTrue(left[0] < 0.5 && Math.abs((0.5 - left[1]) - 2.0 * (0.5 - left[0])) < 1.0E-6,
                "Twice the multiplier should cost twice as much: " + left[0] + ", " + left[1]);
        ghast.setAttached(GhastFlee.STAMINA, new FleeStamina(0.0, now));
        withRules(new FleeRules(false, 0.0), () -> {
            GhastFlee.request(pilot, fleeing(FleeAttitude.upright(0.0), true));
            GhastFlee.tick(ghast);
            test.assertTrue(GhastFlee.isFleeing(ghast), "With no drain, even an exhausted ghast should flee");
        });
        test.succeed();
    }
}
