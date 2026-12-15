package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.flight.FlightAttitude;
import io.github.mcchicken811.superhappyghast.flight.FlyPayload;
import io.github.mcchicken811.superhappyghast.flight.FlightStamina;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import io.github.mcchicken811.superhappyghast.flight.ShotFlight;
import io.github.mcchicken811.superhappyghast.shield.GhastShields;
import io.github.mcchicken811.superhappyghast.shield.ShieldGuard;
import io.github.mcchicken811.superhappyghast.shield.ShieldSide;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Quaternionf;

import java.util.List;

public class GhastFlightGameTest {
    // Facing south and rolled a quarter turn right, so the ghast's right side (west) points down and its top west.
    private static final Quaterniond ROLLED = FlightAttitude.upright(0.0).rotateZ(Math.PI / 2.0);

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

    private static FlyPayload fly(Quaterniond attitude, boolean boost) {
        return new FlyPayload(true, new Quaternionf(attitude), boost);
    }

    @GameTest
    public void hoveringServerKeepsTheHeadingThePilotsClientSends(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        // Vanilla's other mock player leaves the ghast to the server.
        ServerPlayer pilot = test.makeMockServerPlayerInLevel();
        pilot.setGameMode(GameType.SURVIVAL);
        test.assertTrue(pilot.startRiding(ghast, true, false), "Player could not mount");
        // The pilot looks behind. Their client holds the ghast and sends its heading.
        pilot.setYRot(170.0F);
        test.runAfterDelay(5, () -> {
            test.assertTrue(ghast.getYRot() == 0.0F && ghast.yBodyRot == 0.0F && ghast.yHeadRot == 0.0F,
                    "The server turned the ghast to " + ghast.getYRot());
            // As a vehicle packet sets it.
            ghast.absSnapTo(ghast.getX(), ghast.getY(), ghast.getZ(), 40.0F, 0.0F);
        });
        test.runAfterDelay(8, () -> {
            test.assertTrue(ghast.getYRot() == 40.0F && ghast.yBodyRot == 40.0F && ghast.yHeadRot == 40.0F,
                    "Body and head should follow the heading, but are at " + ghast.yBodyRot);
            test.assertTrue(ghast.getControllingPassenger() == pilot, "The player should pilot the ghast");
            test.getLevel().getServer().getPlayerList().remove(pilot);
            test.succeed();
        });
    }

    @GameTest
    public void flyModeTurnsTheWholeBodyAboutItsCentre(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast);
        Vec3 levelMouth = HappyGhastMouth.worldPosition(ghast);
        GhastFlight.request(pilot, fly(ROLLED, false));
        GhastFlight.tick(ghast);
        test.assertTrue(GhastFlight.attitude(ghast).flying(), "The ghast should be in fly mode");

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
    public void hoveringAgainLevelsOut(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast);
        GhastFlight.request(pilot, fly(ROLLED, false));
        test.runAfterDelay(5, () -> {
            GhastFlight.request(pilot, FlyPayload.HOVER);
            test.assertFalse(GhastFlight.inFlyMode(ghast), "The ghast should hover again");
        });
        test.runAfterDelay(10, () -> test.assertTrue(GhastFlight.attitude(ghast).active()
                && !GhastFlight.attitude(ghast).flying(), "The ghast should be levelling out"));
        test.runAfterDelay(8 + FlightAttitude.RECOVERY_TICKS, () -> {
            test.assertFalse(GhastFlight.attitude(ghast).active(), "The ghast should be level again");
            test.succeed();
        });
    }

    @GameTest
    public void onlyThePilotOfAHarnessedGhastCanSwitchToFlyMode(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast);
        Player passenger = rider(test, ghast);
        GhastFlight.request(passenger, fly(ROLLED, false));
        test.assertFalse(GhastFlight.inFlyMode(ghast), "A passenger switched modes");
        ghast.setItemSlot(EquipmentSlot.BODY, ItemStack.EMPTY);
        GhastFlight.request(pilot, fly(ROLLED, false));
        test.assertFalse(GhastFlight.inFlyMode(ghast), "A ghast without a harness entered fly mode");
        ghast.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.HARNESS.white()));
        GhastFlight.request(pilot, new FlyPayload(true, new Quaternionf(0, 0, 0, Float.NaN), false));
        test.assertFalse(GhastFlight.inFlyMode(ghast), "A broken attitude was accepted");
        GhastFlight.request(pilot, fly(ROLLED, false));
        test.assertTrue(GhastFlight.inFlyMode(ghast), "The pilot should be able to switch to fly mode");
        GhastFlight.request(passenger, FlyPayload.HOVER);
        test.assertTrue(GhastFlight.inFlyMode(ghast), "A passenger ended fly mode");
        test.succeed();
    }

    @GameTest
    public void onlyBoostingUsesStamina(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast);
        long now = test.getLevel().getGameTime();
        ghast.setAttached(GhastFlight.STAMINA, new FlightStamina(0.5, now));
        GhastFlight.request(pilot, fly(FlightAttitude.upright(0.0), false));
        GhastFlight.tick(ghast);
        // A hard turn is free too.
        GhastFlight.request(pilot, fly(ROLLED, false));
        GhastFlight.tick(ghast);
        test.assertTrue(GhastFlight.stamina(ghast) == 0.5, "Flying without boosting used stamina");
        GhastFlight.request(pilot, fly(ROLLED, true));
        GhastFlight.tick(ghast);
        test.assertTrue(Math.abs(GhastFlight.stamina(ghast) - (0.5 - 1.0 / FlightStamina.BOOST_TICKS)) < 1.0E-9,
                "A tick of boosting should cost a tick of stamina, left " + GhastFlight.stamina(ghast));
        // Running out ends the boost, not fly mode.
        ghast.setAttached(GhastFlight.STAMINA, new FlightStamina(0.0, now));
        GhastFlight.tick(ghast);
        test.assertTrue(GhastFlight.inFlyMode(ghast), "An exhausted ghast should stay in fly mode");
        test.succeed();
    }

    @GameTest
    public void flyModeAllowsShootingShieldsAndItems(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast);
        Player passenger = rider(test, ghast);
        GhastShields.setShield(ghast, ShieldSide.LEFT.slot(1), new ItemStack(Items.SHIELD));
        GhastShields.request(pilot, true);
        GhastFlight.request(pilot, fly(ROLLED, false));
        GhastFlight.tick(ghast);
        test.assertTrue(GhastShields.guard(ghast).raised(), "Switching modes should keep the shields up");
        GhastFireballs.fire(pilot, 0.0F, 4.0);
        test.assertEntityNotPresent(SuperHappyGhastEntities.CHARGED_FIREBALL);

        // The pilot's known movement is the ghast's: half a block a tick the way it faces.
        GhastShields.request(pilot, false);
        pilot.setDeltaMovement(0.0, 0.0, 0.5);
        GhastFireballs.fire(pilot, 0.0F, 4.0);
        var fireballs = test.getEntities(SuperHappyGhastEntities.CHARGED_FIREBALL);
        test.assertTrue(fireballs.size() == 1, "Expected one fireball, found " + fireballs.size());
        double speed = fireballs.getFirst().getDeltaMovement().z;
        test.assertTrue(speed > 0.55, "The shot should carry the ghast's speed, was " + speed);
        // The aim starts at the pilot's tilted eyes. On this roll, up is west.
        ghast.positionRider(pilot);
        Vec3 eye = pilot.getEyePosition().subtract(pilot.position());
        test.assertTrue(eye.x < -1.0 && Math.abs(eye.y) < 0.01, "The aim should start at the tilted eyes: " + eye);

        GhastShields.request(pilot, true);
        test.assertTrue(GhastShields.guard(ghast).raised(), "The pilot should be able to raise shields in fly mode");
        test.assertTrue(UseItemCallback.EVENT.invoker().interact(pilot, test.getLevel(), InteractionHand.MAIN_HAND)
                == InteractionResult.PASS, "The pilot should be able to use items");
        test.assertTrue(UseItemCallback.EVENT.invoker().interact(passenger, test.getLevel(), InteractionHand.MAIN_HAND)
                == InteractionResult.PASS, "Passengers should keep their hands free");
        test.succeed();
    }

    @GameTest
    public void shotsGoToTheBlockUnderTheCursor(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast);
        GhastFlight.request(pilot, fly(FlightAttitude.upright(0.0), false));
        GhastFlight.tick(ghast);
        ghast.positionRider(pilot);
        test.setBlock(6, 3, 7, Blocks.STONE);
        Vec3 eye = pilot.getEyePosition();
        Vec3 aim = test.absoluteVec(new Vec3(6.5, 3.5, 7.5)).subtract(eye).normalize();
        Vec3 hit = GhastFireballs.aimPoint(test.getLevel(), eye, aim, 8.0);
        if (hit == null) {
            throw test.assertionException("The cursor should be over the stone");
        }
        GhastFireballs.fire(pilot, 0.0F, aim, null, 8.0);
        Vec3 expected = hit.subtract(HappyGhastMouth.worldPosition(ghast)).normalize();
        Vec3 direction = test.getEntities(SuperHappyGhastEntities.CHARGED_FIREBALL).getFirst().getDeltaMovement()
                .normalize();
        test.assertTrue(direction.dot(expected) > 0.99999, "The shot missed the block under the cursor: " + direction);
        test.succeed();
    }

    @GameTest
    public void shotsGoStraightAheadWithNothingUnderTheCursor(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast);
        GhastFlight.request(pilot, fly(FlightAttitude.upright(0.0), false));
        GhastFlight.tick(ghast);
        // Up and to the side, where a short aim finds nothing. The ghast faces south.
        GhastFireballs.fire(pilot, 0.0F, new Vec3(0.5, 0.5, 1.0).normalize(), null, 1.0);
        Vec3 direction = test.getEntities(SuperHappyGhastEntities.CHARGED_FIREBALL).getFirst().getDeltaMovement()
                .normalize();
        test.assertTrue(direction.z > 0.99999, "The shot should go the way the ghast faces: " + direction);
        test.succeed();
    }

    @GameTest
    public void shotsGoWhereALockedAimPoints(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast);
        GhastFlight.request(pilot, fly(FlightAttitude.upright(0.0), false));
        GhastFlight.tick(ghast);
        ghast.positionRider(pilot);
        var husk = test.spawnWithNoFreeWill(EntityTypes.HUSK, 6, 1, 7);
        Vec3 mouth = HappyGhastMouth.worldPosition(ghast);
        Vec3 middle = husk.getBoundingBox().getCenter();
        // The cursor points straight ahead at nothing in range. The lock takes the shot to the husk instead.
        test.assertTrue(lockedShot(test, ghast, pilot, husk, Vec3.ZERO).dot(middle.subtract(mouth).normalize())
                > 0.99999, "The shot should go to the locked mob");
        Vec3 offset = new Vec3(-1.5, 0.5, 0.0);
        test.assertTrue(lockedShot(test, ghast, pilot, husk, offset).dot(middle.add(offset).subtract(mouth).normalize())
                > 0.99999, "The shot should include the aim's lead and sway");
        // An impossible offset is dropped, not followed.
        test.assertTrue(lockedShot(test, ghast, pilot, husk, new Vec3(0.0, 1_000.0, 0.0))
                .dot(middle.subtract(mouth).normalize()) > 0.99999, "The server followed a huge offset");

        // The server ignores locks the client couldn't have: anything but a hostile mob, or one behind blocks.
        var cow = test.spawnWithNoFreeWill(EntityTypes.COW, 1, 1, 7);
        var golem = test.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, 1, 1, 6);
        for (Entity friend : List.of(cow, golem, ghast, pilot)) {
            test.assertTrue(lockedShot(test, ghast, pilot, friend, Vec3.ZERO).z > 0.99999,
                    "The aim locked onto " + friend.getPlainTextName());
        }
        for (int x = 3; x <= 7; x++) {
            for (int y = 1; y <= 7; y++) {
                test.setBlock(x, y, 6, Blocks.STONE);
            }
        }
        test.assertTrue(lockedShot(test, ghast, pilot, husk, Vec3.ZERO).dot(middle.subtract(mouth).normalize()) < 0.95,
                "The lock went through a wall");
        test.succeed();
    }

    /** Fires with the cursor straight ahead and a lock, and returns the shot's direction. */
    private static Vec3 lockedShot(GameTestHelper test, HappyGhast ghast, Player pilot, Entity target, Vec3 offset) {
        ghast.tickCount++; // One shot per tick.
        GhastFireballs.fire(pilot, 0.0F, new Vec3(0.0, 0.0, 1.0),
                new ShootFireballPayload.Lock(target.getId(), offset), 1.0);
        return takeShot(test);
    }

    /** Removes the only fireball and returns its direction. */
    private static Vec3 takeShot(GameTestHelper test) {
        var shots = test.getEntities(SuperHappyGhastEntities.CHARGED_FIREBALL);
        test.assertTrue(shots.size() == 1, "Expected one fireball, found " + shots.size());
        Vec3 direction = shots.getFirst().getDeltaMovement().normalize();
        shots.getFirst().discard();
        return direction;
    }

    @GameTest
    public void angledShotsKeepPaceWithTheGhast(GameTestHelper test) {
        Vec3 movement = new Vec3(0.0, 0.0, 1.2);
        Vec3 angled = new Vec3(0.4, 0.0, 1.0).normalize();
        test.assertTrue(Math.abs(angled.scale(ShotFlight.carriedSpeed(movement, angled)).z - 1.2) < 1.0E-9,
                "An angled shot should match the ghast along its path");
        test.assertTrue(ShotFlight.carriedSpeed(movement, new Vec3(0.0, 0.0, -1.0)) == 0.0,
                "A shot backward needs no extra speed");
        test.succeed();
    }

    @GameTest
    public void shieldsCoverTheirSideOfATiltedGhast(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast);
        int leftMiddle = ShieldSide.LEFT.slot(1);
        GhastShields.setShield(ghast, leftMiddle, new ItemStack(Items.SHIELD));
        // Rolled right, the ghast's left side faces straight up, where a level ghast has no cover.
        Vec3 centre = ghast.position().add(0.0, GhastFrame.centreHeight(ghast), 0.0);
        Arrow falling = new Arrow(test.getLevel(), centre.x, centre.y + 3.0, centre.z, new ItemStack(Items.ARROW), null);
        falling.setDeltaMovement(0.0, -1.5, 0.0);
        test.assertTrue(GhastShields.slotFor(ghast, falling) < 0, "Nothing covers a level ghast's top");
        GhastFlight.request(pilot, fly(ROLLED, false));
        GhastFlight.tick(ghast);
        test.assertTrue(GhastShields.slotFor(ghast, falling) == leftMiddle, "The left shield should now cover above");
        GhastShields.request(pilot, true);
        test.runAfterDelay(ShieldGuard.RAISE_TICKS + 1, () -> {
            test.assertTrue(GhastShields.deflection(ghast, falling) == ProjectileDeflection.REVERSE,
                    "The raised shield should deflect the falling arrow");
            test.assertTrue(GhastShields.mounts(ghast).get(leftMiddle).getDamageValue() > 0, "The shield should wear");
            test.succeed();
        });
    }

    @GameTest
    public void ropesPullTowardTheTiltedBody(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast);
        Boat boat = test.spawn(EntityTypes.OAK_BOAT, 3, 1, 3);
        boat.setLeashedTo(ghast, true);
        Leashable.LeashData leash = boat.getLeashData();
        if (leash == null) {
            throw test.assertionException("The boat wasn't tied");
        }
        // Ropes are slack up to 6 blocks. From here that covers a level ghast's corners, but not those rolled to its top.
        double centre = ghast.getY() + GhastFrame.centreHeight(ghast);
        boat.snapTo(ghast.getX(), centre - 5.5 - boat.getBbHeight() / 2.0, ghast.getZ(), 0.0F, 0.0F);
        test.assertFalse(boat.checkElasticInteractions(ghast, leash), "A level ghast's ropes should be slack");
        GhastFlight.request(pilot, fly(ROLLED, false));
        GhastFlight.tick(ghast);
        test.assertTrue(boat.checkElasticInteractions(ghast, leash), "The upper ropes of a rolled ghast should pull");
        boat.discard();
        test.succeed();
    }

    @GameTest
    public void nobodyStandsOnAFlyingGhast(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast);
        // Vanilla makes the ghast solid, and pilotless, while a player stands on it.
        Player standing = MockPlayers.survival(test);
        pilot.stopRiding();
        test.assertTrue(ghast.isOnStillTimeout() && ghast.canBeCollidedWith(standing),
                "Just after a rider leaves, the ghast should be solid");
        test.assertTrue(pilot.startRiding(ghast, true, false), "Pilot could not mount again");
        GhastFlight.request(pilot, fly(FlightAttitude.upright(0.0), false));
        test.assertFalse(ghast.canBeCollidedWith(standing), "A ghast in fly mode should not be solid");
        test.assertTrue(ghast.getControllingPassenger() == pilot, "A ghast in fly mode should keep its pilot");
        test.succeed();
    }

    @GameTest(maxTicks = 60)
    public void hoversAgainWhenThePilotLeavesOrGoesQuiet(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        Player pilot = rider(test, ghast);
        GhastFlight.request(pilot, fly(FlightAttitude.upright(0.0), false));
        pilot.stopRiding();
        GhastFlight.tick(ghast);
        test.assertFalse(GhastFlight.inFlyMode(ghast), "A ghast without a pilot should hover");
        test.assertTrue(pilot.startRiding(ghast, true, false), "Pilot could not mount again");
        GhastFlight.request(pilot, fly(FlightAttitude.upright(0.0), false));
        test.runAfterDelay(GhastFlight.SILENCE_TICKS - 5, () ->
                test.assertTrue(GhastFlight.inFlyMode(ghast), "Fly mode ended too early"));
        test.runAfterDelay(GhastFlight.SILENCE_TICKS + 4, () -> {
            test.assertFalse(GhastFlight.inFlyMode(ghast), "Fly mode should end when the client goes quiet");
            test.succeed();
        });
    }
}
