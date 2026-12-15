package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.flight.FlightAttitude;
import io.github.mcchicken811.superhappyghast.flight.FlyPayload;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import io.github.mcchicken811.superhappyghast.rocket.GhastRockets;
import io.github.mcchicken811.superhappyghast.rocket.RocketBoost;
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
import org.joml.Quaternionf;

public class GhastRocketsGameTest {
    private static HappyGhast ghast(GameTestHelper test) {
        HappyGhast ghast = test.spawnWithNoFreeWill(EntityTypes.HAPPY_GHAST, 3, 2, 3);
        ghast.setYRot(0.0F);
        ghast.yBodyRot = 0.0F;
        ghast.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.HARNESS.white()));
        return ghast;
    }

    private static Player rider(GameTestHelper test, HappyGhast ghast, int rockets) {
        Player player = MockPlayers.survival(test);
        player.setYRot(0.0F);
        test.assertTrue(player.startRiding(ghast, true, false), "Player could not mount");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FIREWORK_ROCKET, rockets));
        return player;
    }

    private static InteractionResult use(Player player) {
        return GhastRockets.use(player, InteractionHand.MAIN_HAND);
    }

    /** Starts a boost after the pilot's client gave a direction, and returns the rockets' angle. */
    private static float angleAimed(GameTestHelper test, HappyGhast ghast, Player pilot, float aim) {
        ghast.removeAttached(GhastRockets.BOOST);
        GhastRockets.aim(pilot, aim);
        pilot.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FIREWORK_ROCKET, 5));
        test.assertTrue(use(pilot) == InteractionResult.SUCCESS, "The boost didn't start");
        RocketBoost boost = GhastRockets.boost(ghast);
        if (boost == null) {
            throw test.assertionException("No boost after using rockets");
        }
        return boost.angle();
    }

    @GameTest
    public void aBoostTakesFiveRocketsFromThePilot(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast, 4);
        Player passenger = rider(test, ghast, 10);
        test.assertTrue(use(pilot) == InteractionResult.PASS && GhastRockets.boost(ghast) == null,
                "Four rockets started a boost");
        test.assertTrue(use(passenger) == InteractionResult.PASS && GhastRockets.boost(ghast) == null,
                "A passenger started a boost");
        pilot.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FIREWORK_ROCKET, 12));
        test.assertTrue(use(pilot) == InteractionResult.SUCCESS && GhastRockets.boost(ghast) != null,
                "Twelve rockets should start a boost");
        test.assertTrue(pilot.getMainHandItem().getCount() == 7, "A boost should take five rockets");
        test.assertTrue(use(pilot) == InteractionResult.FAIL && pilot.getMainHandItem().getCount() == 7,
                "Using rockets during a boost should waste none");
        test.succeed();
    }

    @GameTest
    public void hoverRocketsPointWhereThePilotAsksNotWhereTheGhastDrifts(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast, 5);
        // The ghast still drifts backward and down.
        pilot.setDeltaMovement(0.0, -0.3, -0.3);
        float angle = angleAimed(test, ghast, pilot, 60.0F);
        test.assertTrue(angle == 60.0F, "The rockets should point where the pilot asked, not at " + angle);
        GhastRockets.tick(ghast);
        GhastRockets.aim(pilot, -20.0F);
        RocketBoost boost = GhastRockets.boost(ghast);
        test.assertTrue(boost != null && boost.angle() == 60.0F, "The rockets turned during the boost");
        // Directions wrap around, and nonsense is ignored.
        test.assertTrue(angleAimed(test, ghast, pilot, 370.0F) == 10.0F, "370 degrees should be 10");
        test.assertTrue(angleAimed(test, ghast, pilot, Float.NaN) == 0.0F, "A broken direction should boost ahead");
        test.succeed();
    }

    @GameTest
    public void flyModeRocketsPointAhead(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast, 5);
        GhastFlight.request(pilot,
                new FlyPayload(true, new Quaternionf(FlightAttitude.upright(0.0).rotateX(1.0)), false));
        float angle = angleAimed(test, ghast, pilot, 135.0F);
        test.assertTrue(angle == 0.0F, "Fly mode rockets should point ahead, not at " + angle);
        test.succeed();
    }

    @GameTest(maxTicks = 60)
    public void theBoostBurnsOutOrEndsWithThePilot(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast, 10);
        test.assertTrue(use(pilot) == InteractionResult.SUCCESS, "The boost didn't start");
        pilot.stopRiding();
        GhastRockets.tick(ghast);
        test.assertTrue(ghast.getAttached(GhastRockets.BOOST) == null, "The boost should end without a pilot");
        test.assertTrue(pilot.startRiding(ghast, true, false), "Pilot could not mount again");
        test.assertTrue(use(pilot) == InteractionResult.SUCCESS, "The second boost didn't start");
        int duration = RocketBoost.durationFor(1);
        test.runAfterDelay(duration - 3, () ->
                test.assertTrue(GhastRockets.boost(ghast) != null, "The boost ended too early"));
        test.runAfterDelay(duration + 2, () -> {
            test.assertTrue(ghast.getAttached(GhastRockets.BOOST) == null, "The boost should have burned out");
            test.succeed();
        });
    }
}
