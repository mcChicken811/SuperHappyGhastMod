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
import net.minecraft.world.phys.Vec3;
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

    /** Starts a boost while the ghast moves, and returns the rockets' angle. */
    private static float angleMoving(GameTestHelper test, HappyGhast ghast, Player pilot, Vec3 movement) {
        ghast.removeAttached(GhastRockets.BOOST);
        pilot.setDeltaMovement(movement);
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
    public void hoverRocketsFollowTheMovementAlongTheSides(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast, 5);
        // The ghast faces south (+z). Its left and right faces contain up and south, so the x part drops out.
        float climbing = angleMoving(test, ghast, pilot, new Vec3(0.5, 0.2, 0.2));
        test.assertTrue(Math.abs(climbing - 45.0F) < 0.01F, "Climbing sideways should give 45 degrees, not " + climbing);
        float backward = angleMoving(test, ghast, pilot, new Vec3(0.0, 0.0, -0.2));
        test.assertTrue(Math.abs(Math.abs(backward) - 180.0F) < 0.01F, "Moving back should give 180, not " + backward);
        float sideways = angleMoving(test, ghast, pilot, new Vec3(0.5, 0.0, 0.0));
        test.assertTrue(sideways == 0.0F, "Moving only sideways should boost ahead, not at " + sideways);
        // The direction is set at the start. Moving another way during the boost doesn't turn the rockets.
        pilot.setDeltaMovement(0.0, -0.3, 0.0);
        GhastRockets.tick(ghast);
        RocketBoost boost = GhastRockets.boost(ghast);
        test.assertTrue(boost != null && boost.angle() == 0.0F, "The rockets turned during the boost");
        test.succeed();
    }

    @GameTest
    public void flyModeRocketsPointAhead(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast, 5);
        GhastFlight.request(pilot,
                new FlyPayload(true, new Quaternionf(FlightAttitude.upright(0.0).rotateX(1.0)), false));
        float angle = angleMoving(test, ghast, pilot, new Vec3(0.0, 0.5, -0.5));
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
