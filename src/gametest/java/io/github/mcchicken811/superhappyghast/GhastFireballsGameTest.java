package io.github.mcchicken811.superhappyghast;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class GhastFireballsGameTest {
    private static HappyGhast mount(GameTestHelper test, Player pilot) {
        HappyGhast ghast = test.spawnWithNoFreeWill(EntityTypes.HAPPY_GHAST, 3, 1, 2);
        ghast.setYRot(0);
        test.assertTrue(pilot.startRiding(ghast, true, false), "Pilot could not mount");
        ghast.positionRider(pilot);
        pilot.setYRot(0);
        pilot.setYHeadRot(0);
        pilot.setXRot(0);
        return ghast;
    }

    private static LargeFireball onlyShot(GameTestHelper test) {
        var shots = test.getEntities(EntityTypes.FIREBALL);
        test.assertTrue(shots.size() == 1, "Expected one fireball, found " + shots.size());
        return shots.getFirst();
    }

    @GameTest
    public void onlyFrontSeatCanFire(GameTestHelper test) {
        Player pilot = test.makeMockPlayer(GameType.SURVIVAL);
        Player passenger = test.makeMockPlayer(GameType.SURVIVAL);
        GhastFireballs.fire(pilot, false);
        HappyGhast ghast = mount(test, pilot);
        test.assertTrue(passenger.startRiding(ghast, true, false), "Second passenger could not mount");
        GhastFireballs.fire(passenger, false);
        test.assertTrue(test.getEntities(EntityTypes.FIREBALL).isEmpty(), "Non-pilot fired");

        pilot.stopRiding();
        GhastFireballs.fire(pilot, false);
        test.assertTrue(test.getEntities(EntityTypes.FIREBALL).isEmpty(), "Dismounted pilot fired");
        GhastFireballs.fire(passenger, false);
        GhastFireballs.fire(passenger, false); // Duplicate requests within a tick collapse to one shot.
        test.assertTrue(onlyShot(test).getOwner() == ghast, "New pilot should fire from the ghast");
        test.succeed();
    }

    @GameTest
    public void vanishedTargetFallsBackToLookDirection(GameTestHelper test) {
        Player pilot = test.makeMockPlayer(GameType.SURVIVAL);
        mount(test, pilot);
        pilot.setYRot(-90);
        GhastFireballs.fire(pilot, true);
        test.assertTrue(onlyShot(test).getDeltaMovement().normalize().dot(pilot.getLookAngle()) > 0.99999,
                "A missing block should fall back to the rider's look direction");
        test.succeed();
    }

    @GameTest
    public void aimsFromGhastAtCrosshairHit(GameTestHelper test) {
        Player pilot = test.makeMockPlayer(GameType.SURVIVAL);
        HappyGhast ghast = mount(test, pilot);
        BlockPos target = BlockPos.containing(pilot.getEyePosition().add(0, 0, 2));
        test.getLevel().setBlockAndUpdate(target, Blocks.STONE.defaultBlockState());
        HitResult hit = pilot.pick(pilot.blockInteractionRange(), 1, false);
        test.assertTrue(hit.getType() == HitResult.Type.BLOCK, "Expected a block under the crosshair");
        pilot.setYHeadRot(90); // Simulate a turn before the server has updated the head animation.
        GhastFireballs.fire(pilot, true);
        LargeFireball shot = onlyShot(test);
        Vec3 expected = hit.getLocation().subtract(ghast.getEyePosition()).normalize();
        test.assertTrue(shot.getDeltaMovement().normalize().dot(expected) > 0.99999, "Shot missed the hit point");
        test.succeed();
    }

    @GameTest
    public void emptySkyUsesRiderFacingAndClearsMount(GameTestHelper test) {
        Player pilot = test.makeMockPlayer(GameType.SURVIVAL);
        HappyGhast ghast = mount(test, pilot);
        pilot.setYRot(-90);
        pilot.setXRot(-15);
        GhastFireballs.fire(pilot, false);
        LargeFireball shot = onlyShot(test);
        test.assertTrue(shot.getDeltaMovement().normalize().dot(pilot.getLookAngle()) > 0.99999,
                "Shot should use rider yaw and pitch");
        // Check as soon as it clears the ghast, before it hits the test structure's wall.
        test.succeedWhen(() -> {
            test.assertTrue(shot.isAlive() && !shot.getBoundingBox().intersects(ghast.getBoundingBox()),
                    "Shot did not clear the mount");
            shot.discard();
        });
    }
}
