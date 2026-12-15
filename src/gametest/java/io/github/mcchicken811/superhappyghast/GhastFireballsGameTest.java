package io.github.mcchicken811.superhappyghast;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.function.DoublePredicate;

public class GhastFireballsGameTest {
    private static final double EPSILON = 1.0E-6;
    // Barriers enclose each test about 10 blocks across, so a full-range ray always hits them.
    private static final double SHORT_RANGE = 2.0;
    // A zero-length aim ray never finds a block, so shots follow the rider's look direction.
    private static final double NO_AIM = 0.0;
    private static final float HALF_CHARGE = 0.5F;

    private static HappyGhast mount(GameTestHelper test, Player pilot) {
        return mount(test, pilot, 1);
    }

    private static HappyGhast mount(GameTestHelper test, Player pilot, int y) {
        HappyGhast ghast = test.spawnWithNoFreeWill(EntityTypes.HAPPY_GHAST, 3, y, 2);
        turn(ghast, 0);
        test.assertTrue(pilot.startRiding(ghast, true, false), "Pilot could not mount");
        ghast.positionRider(pilot);
        pilot.setYRot(0);
        pilot.setYHeadRot(0);
        pilot.setXRot(0);
        return ghast;
    }

    private static void turn(HappyGhast ghast, float yaw) {
        ghast.setYRot(yaw);
        ghast.yBodyRot = yaw;
        ghast.yBodyRotO = yaw;
    }

    private static ChargedFireball onlyShot(GameTestHelper test) {
        var shots = test.getEntities(SuperHappyGhastEntities.CHARGED_FIREBALL);
        test.assertTrue(shots.size() == 1, "Expected one fireball, found " + shots.size());
        return shots.getFirst();
    }

    private static Vec3 centre(ChargedFireball shot) {
        return shot.position().add(0, shot.getBbHeight() / 2.0, 0);
    }

    private static void assertNear(GameTestHelper test, Vec3 actual, Vec3 expected, String message) {
        test.assertTrue(actual.distanceTo(expected) < EPSILON, message + ": expected " + expected + ", got " + actual);
    }

    @GameTest
    public void onlyFrontSeatCanFire(GameTestHelper test) {
        Player pilot = MockPlayers.survival(test);
        Player passenger = MockPlayers.survival(test);
        GhastFireballs.fire(pilot, HALF_CHARGE);
        HappyGhast ghast = mount(test, pilot);
        test.assertTrue(passenger.startRiding(ghast, true, false), "Second passenger could not mount");
        GhastFireballs.fire(passenger, HALF_CHARGE);
        test.assertTrue(test.getEntities(SuperHappyGhastEntities.CHARGED_FIREBALL).isEmpty(), "Non-pilot fired");

        pilot.stopRiding();
        GhastFireballs.fire(pilot, HALF_CHARGE);
        test.assertTrue(test.getEntities(SuperHappyGhastEntities.CHARGED_FIREBALL).isEmpty(), "Dismounted pilot fired");
        // Riders keep their seats, so the passenger is still behind an empty front seat.
        GhastFireballs.fire(passenger, HALF_CHARGE);
        test.assertTrue(test.getEntities(SuperHappyGhastEntities.CHARGED_FIREBALL).isEmpty(),
                "A rider behind an empty front seat fired");
        // Moving to the front seat makes the passenger the pilot.
        passenger.stopRiding();
        test.assertTrue(passenger.startRiding(ghast, true, false), "Passenger could not take the front seat");
        GhastFireballs.fire(passenger, HALF_CHARGE);
        GhastFireballs.fire(passenger, HALF_CHARGE); // Duplicate requests within a tick collapse to one shot.
        test.assertTrue(onlyShot(test).getOwner() == ghast, "New pilot should fire from the ghast");
        test.succeed();
    }

    @GameTest
    public void mouthFollowsBodyYawAndHarness(GameTestHelper test) {
        // Expected offsets come from HappyGhastModel's geometry: the mouth sits 4.5 model pixels below the
        // centre of the front face of a 64-pixel body whose centre is about 2 blocks above the feet.
        Player pilot = MockPlayers.survival(test);
        HappyGhast ghast = mount(test, pilot);
        assertNear(test, HappyGhastMouth.worldPosition(ghast), ghast.position().add(0, 0.879, 2.0),
                "Bare ghast facing south");

        ghast.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.HARNESS.white()));
        turn(ghast, 90); // Facing west, toward -X.
        Vec3 mouth = ghast.position().add(-1.875, 0.9493125, 0);
        assertNear(test, HappyGhastMouth.worldPosition(ghast), mouth, "Harnessed ghast facing west");

        pilot.setXRot(-60);
        GhastFireballs.fire(pilot, HALF_CHARGE, SHORT_RANGE);
        assertNear(test, centre(onlyShot(test)), mouth, "Shot should start at the mouth");
        test.succeed();
    }

    @GameTest
    public void aimsFromMouthAtBlockBeyondReach(GameTestHelper test) {
        Player pilot = MockPlayers.survival(test);
        HappyGhast ghast = mount(test, pilot);
        // The arena is too shallow for a level shot beyond reach, so look down at a block in front of the ghast.
        // The ray enters that block's north face 5.6 blocks from the eye, beyond the 4.5-block reach.
        pilot.setXRot(60);
        BlockPos target = BlockPos.containing(pilot.getEyePosition().add(pilot.getLookAngle().scale(5.7)));
        test.getLevel().setBlockAndUpdate(target, Blocks.STONE.defaultBlockState());
        Vec3 hit = GhastFireballs.aimPoint(test.getLevel(), pilot.getEyePosition(), pilot.getLookAngle(),
                GhastFireballs.AIM_RANGE);
        if (hit == null) {
            throw test.assertionException("Expected the view ray to hit the stone, but it found no block");
        }
        test.assertTrue(BlockPos.containing(hit.add(0, 0, 1.0E-4)).equals(target)
                        && hit.distanceTo(pilot.getEyePosition()) > pilot.blockInteractionRange(),
                "Expected the view ray to stop at the stone beyond interaction reach, got " + hit);

        pilot.setYHeadRot(90); // Simulate a turn before the server has updated the head animation.
        GhastFireballs.fire(pilot, HALF_CHARGE);
        ChargedFireball shot = onlyShot(test);
        Vec3 mouth = HappyGhastMouth.worldPosition(ghast);
        assertNear(test, centre(shot), mouth, "Shot should start at the mouth");
        Vec3 expected = hit.subtract(mouth).normalize();
        test.assertTrue(shot.getDeltaMovement().normalize().dot(expected) > 0.99999, "Shot missed the ray hit");
        test.succeed();
    }

    @GameTest
    public void hoverShotFollowsTheCrosshairsAimButNotNonsense(GameTestHelper test) {
        // In third person the client says what the crosshair covers. Its direction decides the block, not the look.
        Player pilot = MockPlayers.survival(test);
        HappyGhast ghast = mount(test, pilot);
        Vec3 aim = Vec3.directionFromRotation(60.0F, 0.0F);
        Vec3 hit = GhastFireballs.aimPoint(test.getLevel(), pilot.getEyePosition(), aim, GhastFireballs.AIM_RANGE);
        if (hit == null) {
            throw test.assertionException("Expected the aim to meet the arena's floor or wall");
        }
        GhastFireballs.fire(pilot, HALF_CHARGE, aim, null, GhastFireballs.AIM_RANGE);
        ChargedFireball shot = onlyShot(test);
        Vec3 expected = hit.subtract(HappyGhastMouth.worldPosition(ghast)).normalize();
        test.assertTrue(shot.getDeltaMovement().normalize().dot(expected) > 0.99999, "Shot missed the aimed point");
        shot.discard();

        // A direction that isn't one counts as none, so the shot follows the look.
        for (Vec3 nonsense : new Vec3[] {Vec3.ZERO, new Vec3(Double.NaN, 0.0, 1.0), new Vec3(0.0, 1.0E9, 0.0)}) {
            ghast.tickCount++;
            GhastFireballs.fire(pilot, HALF_CHARGE, nonsense, null, NO_AIM);
            shot = onlyShot(test);
            test.assertTrue(shot.getDeltaMovement().normalize().dot(pilot.getLookAngle()) > 0.99999,
                    "Shot followed " + nonsense);
            shot.discard();
        }
        test.succeed();
    }

    @GameTest
    public void noBlockOnRayUsesRiderFacingAndClearsMount(GameTestHelper test) {
        Player pilot = MockPlayers.survival(test);
        HappyGhast ghast = mount(test, pilot);
        pilot.setYRot(-90);
        pilot.setXRot(-60);
        test.assertTrue(GhastFireballs.aimPoint(test.getLevel(), pilot.getEyePosition(), pilot.getLookAngle(),
                SHORT_RANGE) == null, "Expected no block within the short aim range");
        GhastFireballs.fire(pilot, HALF_CHARGE, SHORT_RANGE);
        ChargedFireball shot = onlyShot(test);
        test.assertTrue(shot.getDeltaMovement().normalize().dot(pilot.getLookAngle()) > 0.99999,
                "Shot should use rider yaw and pitch");
        test.succeedWhen(() -> {
            test.assertTrue(shot.isAlive() && !shot.getBoundingBox().intersects(ghast.getBoundingBox()),
                    "Shot did not clear the mount");
            shot.discard();
        });
    }

    @GameTest
    public void unchargedShotIsSmallAndBarelyHurts(GameTestHelper test) {
        shootHusk(test, 0.0F, loss -> loss <= 1.5, "An uncharged shot should barely hurt");
    }

    @GameTest
    public void fullyChargedShotIsLargeAndHurtsMuchMore(GameTestHelper test) {
        shootHusk(test, 1.0F, loss -> loss >= 10.0, "A fully charged shot should hurt much more");
    }

    /** Fires level at a husk, which does not burn in daylight, standing in the shot's path. */
    private static void shootHusk(GameTestHelper test, float charge, DoublePredicate expectedLoss, String message) {
        Player pilot = MockPlayers.survival(test);
        // Raise the ghast so even the largest shot clears the floor.
        mount(test, pilot, 2);
        test.setBlock(3, 1, 7, Blocks.STONE);
        var husk = test.spawnWithNoFreeWill(EntityTypes.HUSK, 3, 2, 7);
        float health = husk.getHealth();
        GhastFireballs.fire(pilot, charge, NO_AIM);
        ChargedFireball shot = onlyShot(test);
        FireballStrength strength = GhastFireballs.strengthFor(charge);
        test.assertTrue(shot.strength().equals(strength), "Unexpected strength " + shot.strength());
        test.assertTrue(Math.abs(shot.getBbWidth() - strength.size()) < EPSILON, "Hitbox should match the size");
        test.succeedWhen(() -> {
            double loss = health - (husk.isAlive() ? husk.getHealth() : 0.0F);
            test.assertTrue(loss > 0.0, "The shot has not hit the husk yet");
            test.assertTrue(expectedLoss.test(loss), message + ", but the husk lost " + loss + " health");
        });
    }
}
