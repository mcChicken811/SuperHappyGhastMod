package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.client.FlightAim;
import io.github.mcchicken811.superhappyghast.client.FlightControls;
import io.github.mcchicken811.superhappyghast.client.GhastRocketsClient;
import io.github.mcchicken811.superhappyghast.flight.FlightModel;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import io.github.mcchicken811.superhappyghast.rocket.GhastRockets;
import io.github.mcchicken811.superhappyghast.rocket.RocketBoost;
import io.github.mcchicken811.superhappyghast.shield.GhastShields;
import io.github.mcchicken811.superhappyghast.shield.ShieldSide;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class GhastRocketsClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var ownView = ClientOptions.ownView(); var world = context.worldBuilder().create()) {
            var connection = world.getConnection();
            connection.waitForChunksDownload();
            var server = world.getServer();
            var input = context.getInput();
            server.runCommand("time set noon");
            server.runCommand("gamemode survival @p");
            server.runCommand("item replace entity @p hotbar.0 with minecraft:firework_rocket 32");
            server.runCommand("item replace entity @p hotbar.1 with minecraft:egg 4");
            server.runCommand("execute at @p run summon minecraft:happy_ghast ~ ~60 ~ "
                    + "{equipment:{body:{id:\"minecraft:white_harness\",count:1}}}");
            server.runCommand("execute at @p run ride @p mount @e[type=minecraft:happy_ghast,limit=1,sort=nearest]");
            context.waitFor(client -> connection.getClientPlayer().getVehicle() instanceof HappyGhast);
            // Shields on every side, to see that the rockets clear them.
            server.runOnServer(mc -> {
                if (connection.getServerPlayer().getVehicle() instanceof HappyGhast ghast) {
                    for (int slot = 0; slot < ShieldSide.SLOTS; slot++) {
                        if (ShieldSide.mountable(slot)) {
                            GhastShields.setShield(ghast, slot, new ItemStack(Items.SHIELD));
                        }
                    }
                }
            });
            input.lookAt(0, 0);
            context.waitTicks(40);

            // Hover mode: moving ahead, a boost takes five rockets and pushes ahead.
            input.holdKey(InputConstants.KEY_W);
            context.waitTicks(20);
            double hover = movement(context).length();
            input.pressKey(options -> options.keyUse);
            context.waitTicks(15);
            Vec3 ahead = movement(context);
            SuperHappyGhast.LOGGER.info("Rocket test: hovering at {}, boosted ahead by {}", hover, ahead);
            check(hover < 0.3 && ahead.z > 1.0 && Math.abs(ahead.y) < 0.1, "The boost should push ahead, got " + ahead);
            check(rockets(context) == 27, "A boost should take five rockets, left " + rockets(context));
            for (CameraType view : new CameraType[] {CameraType.THIRD_PERSON_BACK, CameraType.THIRD_PERSON_FRONT}) {
                context.runOnClient(client -> client.options.setCameraType(view));
                context.waitTicks(1);
                context.takeScreenshot(TestScreenshotOptions.of("rocket_hover_" + view.name().toLowerCase()));
            }
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            waitUntilOver(context);

            // From the side, with the shields down and then raised.
            for (String shields : new String[] {"lowered", "raised"}) {
                input.lookAt(0, 0);
                context.waitTicks(40);
                if (shields.equals("raised")) {
                    input.holdKey(InputConstants.KEY_B);
                    context.waitTicks(10);
                }
                input.pressKey(options -> options.keyUse);
                context.waitTicks(4);
                input.lookAt(-85, 8);
                context.waitTicks(2);
                context.takeScreenshot(TestScreenshotOptions.of("rocket_side_shields_" + shields));
                waitUntilOver(context);
            }
            input.releaseKey(InputConstants.KEY_B);
            input.releaseKey(InputConstants.KEY_W);
            input.lookAt(0, 0);
            context.waitTicks(60);

            // Rising, the rockets point up.
            input.holdKey(InputConstants.KEY_SPACE);
            context.waitTicks(15);
            input.pressKey(options -> options.keyUse);
            context.waitTicks(8);
            Vec3 up = movement(context);
            float angle = server.computeOnServer(mc -> {
                RocketBoost boost = connection.getServerPlayer().getVehicle() instanceof HappyGhast ghast
                        ? GhastRockets.boost(ghast) : null;
                return boost == null ? Float.NaN : boost.angle();
            });
            check(up.y > 1.0 && Math.abs(up.z) < 0.2, "The boost should push up, got " + up);
            check(Math.abs(angle - 90.0F) < 10.0F, "The rockets should point up, not at " + angle);
            // Letting go and flying ahead instead doesn't turn the boost.
            input.releaseKey(InputConstants.KEY_SPACE);
            input.holdKey(InputConstants.KEY_W);
            context.waitTicks(8);
            Vec3 stillUp = movement(context);
            check(boosting(context) && stillUp.y > 1.0 && stillUp.z < 0.3,
                    "The boost should keep going up, got " + stillUp);
            input.releaseKey(InputConstants.KEY_W);
            input.lookAt(-80, 5);
            context.waitTicks(2);
            context.takeScreenshot(TestScreenshotOptions.of("rocket_hover_up"));
            waitUntilOver(context);
            input.lookAt(0, 0);
            context.waitTicks(60);

            // Drifting ahead from W, then holding only Space, or S while looking up, boosts where the keys say at once.
            server.runCommand("item replace entity @p hotbar.0 with minecraft:firework_rocket 64");
            input.holdKey(InputConstants.KEY_W);
            context.waitTicks(30);
            input.releaseKey(InputConstants.KEY_W);
            input.holdKey(InputConstants.KEY_SPACE);
            double drift = movement(context).z;
            input.pressKey(options -> options.keyUse);
            context.waitTicks(8);
            Vec3 risen = movement(context);
            SuperHappyGhast.LOGGER.info("Rocket test: drifting ahead at {} and holding Space, boosted by {}", drift,
                    risen);
            check(drift > 0.1 && risen.y > 1.0 && Math.abs(risen.z) < 0.1,
                    "Space should boost straight up in spite of the drift, got " + risen);
            input.releaseKey(InputConstants.KEY_SPACE);
            waitUntilOver(context);
            input.lookAt(0, -45);
            input.holdKey(InputConstants.KEY_S);
            input.pressKey(options -> options.keyUse);
            context.waitTicks(8);
            Vec3 backedOff = movement(context);
            check(backedOff.z < -0.6 && backedOff.y < -0.6, "S while looking up should boost back and down, got "
                    + backedOff);
            input.releaseKey(InputConstants.KEY_S);
            waitUntilOver(context);
            // Without keys, the look alone decides.
            input.pressKey(options -> options.keyUse);
            context.waitTicks(8);
            Vec3 looked = movement(context);
            check(looked.z > 0.6 && looked.y > 0.6, "Without keys it should boost where the pilot looks, got " + looked);
            waitUntilOver(context);
            input.lookAt(0, 0);
            server.runCommand("item replace entity @p hotbar.0 with minecraft:firework_rocket 12");
            context.waitTicks(60);

            // Fly mode: straight ahead, faster than without rockets, and turning no faster.
            input.pressKey(InputConstants.KEY_X);
            context.waitTicks(25);
            double cruise = movement(context).length();
            input.moveCursor(1, 0);
            input.moveCursor(150, 0);
            context.waitTicks(25);
            double turning = turnRate(context);
            input.pressKey(options -> options.keyUse);
            context.waitTicks(15);
            double boosted = movement(context).length();
            double boostedTurning = turnRate(context);
            SuperHappyGhast.LOGGER.info("Rocket test: fly mode went from {} to {} blocks per tick, turning {} and {} "
                    + "degrees", cruise, boosted, turning, boostedTurning);
            check(boosted > cruise + 0.9 * GhastRockets.FLY_SPEED - 0.1, "Too slow with rockets: " + boosted);
            check(Math.abs(boostedTurning - turning) < 0.1 && turning > 0.5 && turning <= FlightModel.MAX_YAW,
                    "Rockets changed the turning from " + turning + " to " + boostedTurning);
            context.takeScreenshot(TestScreenshotOptions.of("rocket_fly"));
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(1);
            context.takeScreenshot(TestScreenshotOptions.of("rocket_fly_front"));
            check(rockets(context) == 7, "Expected 7 rockets left, not " + rockets(context));
            waitUntilOver(context);

            // Items work in fly mode, through the cross. The cursor is still off to the right.
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
            input.pressKey(options -> options.keyHotbarSlots[1]);
            context.waitTicks(3);
            // Before the throw, because the ghast keeps turning afterwards.
            Vec3 cross = context.computeOnClient(client -> {
                Vec3 direction = FlightAim.direction(client);
                return direction == null ? Vec3.ZERO : direction;
            });
            Vec3 face = context.computeOnClient(client -> GhastFlight.face(ghast(client)));
            input.pressKey(options -> options.keyUse);
            context.waitTicks(2);
            Vec3 egg = server.computeOnServer(mc -> {
                var eggs = mc.overworld().getEntities(EntityTypes.EGG, thrown -> true);
                // Vanilla adds the thrower's movement to what they throw.
                return eggs.isEmpty() ? Vec3.ZERO : eggs.getFirst().getDeltaMovement()
                        .subtract(connection.getServerPlayer().getKnownMovement());
            });
            double offCross = degreesBetween(egg, cross);
            double offFace = degreesBetween(egg, face);
            SuperHappyGhast.LOGGER.info("Rocket test: the egg flew {} degrees from the cross and {} from the face",
                    offCross, offFace);
            check(offCross < 6.0 && offFace > 2.0 * offCross, "The egg should fly toward the cross");

            // With too few rockets nothing happens.
            server.runCommand("item replace entity @p hotbar.0 with minecraft:firework_rocket 4");
            input.pressKey(options -> options.keyHotbarSlots[0]);
            context.waitTicks(3);
            input.pressKey(options -> options.keyUse);
            context.waitTicks(5);
            check(rockets(context) == 4 && !boosting(context), "Four rockets should not boost");

            // Back in hover mode the ghast keeps its heading, although the pilot was looking at the cursor.
            input.pressKey(InputConstants.KEY_X);
            context.waitTicks(1);
            double offFaceAfter = context.computeOnClient(client -> client.player == null ? 180.0 : degreesBetween(
                    GhastFlight.face(ghast(client)), client.player.getLookAngle()));
            check(!context.computeOnClient(client -> FlightControls.inFlyMode()) && offFaceAfter < 8.0,
                    "The pilot should look ahead again, not " + offFaceAfter + " degrees off");

            // While a server lags, its clock and the client's drift apart. That must not change a boost.
            server.runCommand("item replace entity @p hotbar.0 with minecraft:firework_rocket 64");
            context.waitTicks(60);
            for (int skew : new int[] {0, 40, -40}) {
                input.pressKey(options -> options.keyUse);
                int pushed = 0;
                int drawn = 0;
                for (int i = 0; i < 40; i++) {
                    long time = server.computeOnServer(mc -> mc.overworld().getGameTime()) + skew;
                    context.runOnClient(client -> {
                        if (client.level != null) {
                            client.level.setTimeFromServer(time);
                        }
                    });
                    pushed += movement(context).length() > 0.8 ? 1 : 0;
                    drawn += boosting(context) ? 1 : 0;
                }
                SuperHappyGhast.LOGGER.info("Rocket test: with the clock {} ticks ahead, pushed for {} and drawn for {}",
                        skew, pushed, drawn);
                check(pushed >= 28 && drawn >= 28, "A clock " + skew + " ticks ahead cut the boost to " + pushed
                        + " ticks and the rockets to " + drawn);
                context.waitTicks(30);
            }
        }
    }

    private static void waitUntilOver(ClientGameTestContext context) {
        context.waitFor(client -> !GhastRocketsClient.isBurning(ghast(client)), 80);
    }

    private static boolean boosting(ClientGameTestContext context) {
        return context.computeOnClient(client -> GhastRocketsClient.isBurning(ghast(client)));
    }

    private static int rockets(ClientGameTestContext context) {
        return context.computeOnClient(client -> client.player == null ? -1
                : client.player.getInventory().countItem(Items.FIREWORK_ROCKET));
    }

    private static Vec3 movement(ClientGameTestContext context) {
        Vec3 from = context.computeOnClient(client -> ghast(client).position());
        context.waitTicks(1);
        return context.computeOnClient(client -> ghast(client).position()).subtract(from);
    }

    private static double turnRate(ClientGameTestContext context) {
        Vec3 from = context.computeOnClient(client -> GhastFlight.face(ghast(client)));
        context.waitTicks(1);
        return degreesBetween(from, context.computeOnClient(client -> GhastFlight.face(ghast(client))));
    }

    private static double degreesBetween(Vec3 from, Vec3 to) {
        return Math.toDegrees(Math.acos(Math.clamp(from.normalize().dot(to.normalize()), -1.0, 1.0)));
    }

    private static HappyGhast ghast(Minecraft client) {
        if (client.player != null && client.player.getVehicle() instanceof HappyGhast ghast) {
            return ghast;
        }
        throw new AssertionError("Rider is not on a Happy Ghast");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
