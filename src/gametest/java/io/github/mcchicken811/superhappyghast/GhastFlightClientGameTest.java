package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.client.FlightControls;
import io.github.mcchicken811.superhappyghast.flight.FlightAttitude;
import io.github.mcchicken811.superhappyghast.flight.FlightModel;
import io.github.mcchicken811.superhappyghast.flight.FlightStamina;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import io.github.mcchicken811.superhappyghast.shield.GhastShields;
import io.github.mcchicken811.superhappyghast.shield.ShieldGuard;
import io.github.mcchicken811.superhappyghast.shield.ShieldSide;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Vector3d;

public class GhastFlightClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var ownView = ClientOptions.ownView(); var world = context.worldBuilder().create()) {
            var connection = world.getConnection();
            connection.waitForChunksDownload();
            var server = world.getServer();
            var input = context.getInput();
            server.runCommand("time set noon");
            server.runCommand("gamemode survival @p");
            server.runCommand("give @p minecraft:stone 8");
            server.runCommand("execute at @p run summon minecraft:happy_ghast ~ ~60 ~ "
                    + "{equipment:{body:{id:\"minecraft:white_harness\",count:1}}}");
            server.runCommand("execute at @p run ride @p mount @e[type=minecraft:happy_ghast,limit=1,sort=nearest]");
            context.waitFor(client -> connection.getClientPlayer().getVehicle() instanceof HappyGhast);
            server.runOnServer(mc -> {
                HappyGhast ghast = serverGhast(connection.getServerPlayer());
                GhastShields.setShield(ghast, ShieldSide.LEFT.slot(1), new ItemStack(Items.SHIELD));
            });
            input.lookAt(0, 0);
            context.waitTicks(40);
            check(!context.computeOnClient(client -> KeyMappingContext.conflicts(FlightControls.FLYING,
                    KeyMappingContext.of(client.options.keyShift))), "The controls screen would flag Shift for the boost");

            double hoverRise = verticalSpeed(context, InputConstants.KEY_SPACE, 60);
            context.waitTicks(40);

            // A press of X switches to fly mode, which stays on. The ghast cruises slowly ahead.
            input.pressKey(InputConstants.KEY_X);
            context.waitTicks(20);
            check(inFlyMode(context), "Pressing X should switch to fly mode");
            context.takeScreenshot(TestScreenshotOptions.of("fly_start"));
            double cruise = speed(context);
            check(cruise > 0.1 && cruise < 0.2, "Cruising should be slow, was " + cruise);
            input.holdKey(InputConstants.KEY_W);
            context.waitTicks(25);
            double thrust = speed(context);
            check(stamina(context) == 1.0, "Flying without boosting should be free, left " + stamina(context));

            // Shift boosts and uses stamina. A shot fired at full boost stays ahead of the ghast.
            input.holdKey(InputConstants.KEY_LSHIFT);
            context.waitTicks(20);
            double boost = speed(context);
            SuperHappyGhast.LOGGER.info("Fly test: cruise {}, thrust {}, boost {} blocks per tick", cruise, thrust,
                    boost);
            check(thrust > 0.4 && boost > 0.9, "Thrust " + thrust + " and boost " + boost + " are too slow");
            check(stamina(context) < 0.95, "Boosting should use stamina, left " + stamina(context));
            input.holdKey(InputConstants.KEY_V);
            context.waitTicks(8);
            context.takeScreenshot(TestScreenshotOptions.of("fly_charging"));
            input.releaseKey(InputConstants.KEY_V);
            context.waitTicks(4);
            for (int i = 0; i < 8; i++) {
                double lead = server.computeOnServer(mc -> {
                    var fireballs = mc.overworld().getEntities(SuperHappyGhastEntities.CHARGED_FIREBALL, f -> true);
                    return fireballs.size() == 1
                            ? fireballs.getFirst().getZ() - serverGhast(connection.getServerPlayer()).getZ() : -1.0;
                });
                check(lead > 2.0, "The boosting ghast caught its own shot, lead " + lead);
                context.waitTicks(3);
            }
            check(context.computeOnClient(client -> ghast(client).getHealth() == ghast(client).getMaxHealth()),
                    "The ghast hurt itself");
            input.releaseKey(InputConstants.KEY_LSHIFT);
            input.releaseKey(InputConstants.KEY_W);

            // B raises the shields, and the drop and inventory keys work too.
            input.holdKey(InputConstants.KEY_B);
            context.waitTicks(ShieldGuard.RAISE_TICKS + 3);
            connection.waitForServerboundPackets();
            check(server.computeOnServer(mc -> GhastShields.guard(serverGhast(connection.getServerPlayer())).raised()),
                    "B should raise the shields in fly mode");
            input.releaseKey(InputConstants.KEY_B);
            input.pressKey(options -> options.keyDrop);
            context.waitTicks(5);
            connection.waitForServerboundPackets();
            check(server.computeOnServer(mc -> connection.getServerPlayer().getInventory().countItem(Items.STONE)) == 7,
                    "The pilot should be able to drop an item in fly mode");
            input.pressKey(options -> options.keyInventory);
            context.waitFor(client -> client.gui.screen() != null);
            check(inFlyMode(context), "Opening the equipment screen ended fly mode");
            input.pressKey(options -> options.keyInventory);
            context.waitFor(client -> client.gui.screen() == null);

            // Dragging the mouse right turns right for as long as the cursor stays there, and D rolls right.
            double before = heading(context);
            // Vanilla drops the first movement after grabbing the mouse.
            check(context.computeOnClient(client -> client.mouseHandler.isMouseGrabbed()), "The mouse isn't grabbed");
            input.moveCursor(1, 0);
            input.moveCursor(120, -60);
            context.waitTicks(10);
            context.takeScreenshot(TestScreenshotOptions.of("fly_cursor"));
            check(heading(context) - before > 5.0, "Dragging right should turn right, turned "
                    + (heading(context) - before));
            check(context.computeOnClient(client -> FlightAttitude.pitch(attitude(client))) < -2.0,
                    "Dragging up should lift the nose");
            input.holdKey(InputConstants.KEY_D);
            context.waitTicks(15);
            input.releaseKey(InputConstants.KEY_D);
            context.waitTicks(1);
            // The ghast's right side is down, on the client and on the server.
            double rightSide = context.computeOnClient(client -> rightSide(attitude(client)));
            check(rightSide < -0.4, "D should roll right, right side at " + rightSide);
            context.takeScreenshot(TestScreenshotOptions.of("fly_rolled_first_person"));
            connection.waitForServerboundPackets();
            double serverRight = server.computeOnServer(mc -> rightSide(new Quaterniond(GhastFlight.attitude(
                    serverGhast(connection.getServerPlayer())).rotation())));
            check(serverRight < -0.4, "The server's ghast should have rolled too: " + serverRight);
            for (CameraType view : new CameraType[] {CameraType.THIRD_PERSON_BACK, CameraType.THIRD_PERSON_FRONT}) {
                context.runOnClient(client -> client.options.setCameraType(view));
                context.waitTicks(2);
                context.takeScreenshot(TestScreenshotOptions.of("fly_rolled_" + view.name().toLowerCase()));
            }
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));

            // Opening chat keeps fly mode on and flies straight until it closes.
            input.pressKey(options -> options.keyChat);
            context.waitFor(client -> client.gui.screen() != null);
            context.waitTicks(25);
            Quaterniond chatting = context.computeOnClient(GhastFlightClientGameTest::attitude);
            context.waitTicks(10);
            check(inFlyMode(context), "Opening chat ended fly mode");
            double drift = context.computeOnClient(client -> degreesBetween(chatting, attitude(client)));
            check(drift < 0.5, "The ghast kept turning behind the chat, by " + drift);
            context.runOnClient(client -> client.gui.setScreen(null));
            context.waitTicks(2);

            // Pressing X again levels out over a second, back to hovering.
            input.pressKey(InputConstants.KEY_X);
            context.waitTicks(FlightAttitude.RECOVERY_TICKS / 2);
            check(context.computeOnClient(client -> !FlightControls.inFlyMode()
                    && GhastFlight.attitude(ghast(client)).active()), "The ghast should be levelling out");
            context.takeScreenshot(TestScreenshotOptions.of("fly_levelling_out"));
            context.waitTicks(FlightAttitude.RECOVERY_TICKS);
            check(!context.computeOnClient(client -> GhastFlight.attitude(ghast(client)).active()),
                    "The ghast should be level again");
            context.takeScreenshot(TestScreenshotOptions.of("hover_again"));

            // Boosting to the end only ends the boost, even with Shift still held.
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
            input.pressKey(InputConstants.KEY_X);
            input.holdKey(InputConstants.KEY_W);
            input.holdKey(InputConstants.KEY_LSHIFT);
            context.waitTicks(FlightStamina.BOOST_TICKS + 60);
            check(inFlyMode(context), "Running out of stamina ended fly mode");
            double tired = speed(context);
            check(Math.abs(tired - FlightModel.THRUST_SPEED) < 0.1, "An exhausted ghast should fly at thrust speed, "
                    + "not " + tired);
            context.takeScreenshot(TestScreenshotOptions.of("fly_exhausted"));
            double low = stamina(context);
            context.waitTicks(20);
            check(low < 0.1 && stamina(context) > low, "Stamina should refill in fly mode, from " + low);
            input.releaseKey(InputConstants.KEY_LSHIFT);
            input.releaseKey(InputConstants.KEY_W);

            // Space and Ctrl move along the ghast's own up and down. Upside down, Ctrl climbs.
            context.waitTicks(20);
            double rise = verticalSpeed(context, InputConstants.KEY_SPACE, 60);
            double sink = verticalSpeed(context, InputConstants.KEY_LCONTROL, 60);
            server.runOnServer(mc -> serverGhast(connection.getServerPlayer()).setAttached(GhastFlight.STAMINA,
                    FlightStamina.FULL));
            context.waitTicks(5);
            input.holdKey(InputConstants.KEY_LSHIFT);
            double boostedRise = verticalSpeed(context, InputConstants.KEY_SPACE, 60);
            double boostedSpeed = speed(context);
            input.releaseKey(InputConstants.KEY_LSHIFT);
            SuperHappyGhast.LOGGER.info("Fly test: rising at {} in hover mode, {} in fly mode and {} while boosting at "
                    + "{}", hoverRise, rise, boostedRise, boostedSpeed);
            input.holdKey(InputConstants.KEY_D);
            for (int i = 0; i < 60 && context.computeOnClient(client -> up(attitude(client))) > -0.97; i++) {
                context.waitTicks(1);
            }
            input.releaseKey(InputConstants.KEY_D);
            context.waitTicks(15);
            double flipped = context.computeOnClient(client -> up(attitude(client)));
            double flippedSink = verticalSpeed(context, InputConstants.KEY_LCONTROL, 60);
            SuperHappyGhast.LOGGER.info("Fly test: Space rose at {}, Ctrl sank at {}, and upside down (up at {}) Ctrl "
                    + "moved at {}", rise, sink, flipped, flippedSink);
            context.takeScreenshot(TestScreenshotOptions.of("fly_upside_down"));
            check(Math.abs(rise / hoverRise - FlightModel.RISE_OVER_HOVER) < 0.03 && Math.abs(sink + rise) < 0.01,
                    "Fly mode should rise and sink 20% faster than hovering rises at " + hoverRise + ", got " + rise
                            + " and " + sink);
            check(Math.abs(boostedRise - rise) < 0.01 && boostedSpeed > 0.9, "The boost changed rising to "
                    + boostedRise + " at speed " + boostedSpeed);
            check(flipped < -0.95 && Math.abs(flippedSink - rise) < 0.02, "Upside down, Ctrl should climb, got "
                    + flippedSink);

            // Z from a fast, rolled ghast first levels it out and stops it. X calls that off.
            input.holdKey(InputConstants.KEY_W);
            input.holdKey(InputConstants.KEY_D);
            context.waitTicks(20);
            input.releaseKey(InputConstants.KEY_D);
            input.pressKey(InputConstants.KEY_Z);
            context.waitTicks(5);
            check(context.computeOnClient(client -> !FlightControls.inFlyMode() && ghast(client).isAlive()),
                    "Z should switch to hover mode with the pilot still aboard");
            input.pressKey(InputConstants.KEY_X);
            context.waitTicks(40);
            check(inFlyMode(context) && speed(context) > 0.4, "X should call off leaving and fly on");

            // Left alone, the pilot gets off once it is still, even with W held, and stays standing on the ghast.
            input.holdKey(InputConstants.KEY_D);
            context.waitTicks(20);
            input.releaseKey(InputConstants.KEY_D);
            HappyGhast left = context.computeOnClient(GhastFlightClientGameTest::ghast);
            input.pressKey(InputConstants.KEY_Z);
            int waited = 0;
            double tilt = 180.0;
            double lastSpeed = 1.0;
            Vec3 lastPosition = context.computeOnClient(client -> left.position());
            while (context.computeOnClient(client -> client.player != null && client.player.getVehicle() == left)) {
                check(waited++ < 100, "The pilot never got off");
                tilt = context.computeOnClient(client -> GhastFlight.attitude(left).active()
                        ? degreesBetween(FlightAttitude.upright(left.yBodyRot), attitude(client)) : 0.0);
                Vec3 position = context.computeOnClient(client -> left.position());
                lastSpeed = position.distanceTo(lastPosition);
                lastPosition = position;
                context.waitTicks(1);
            }
            SuperHappyGhast.LOGGER.info("Fly test: got off after {} ticks at {} blocks per tick, tilted {} degrees",
                    waited, lastSpeed, tilt);
            check(waited >= FlightAttitude.RECOVERY_TICKS, "The pilot got off after only " + waited + " ticks");
            check(tilt < 1.0 && lastSpeed < 0.05, "The pilot got off tilted " + tilt + " at speed " + lastSpeed);
            input.releaseKey(InputConstants.KEY_W);
            context.waitTicks(40);
            double above = context.computeOnClient(client -> client.player == null ? -100.0
                    : client.player.getY() - left.getBoundingBox().maxY);
            check(Math.abs(above) < 0.1, "The player should stand on the ghast, but is " + above + " above its top");
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            context.waitTicks(2);
            context.takeScreenshot(TestScreenshotOptions.of("fly_left_standing"));
        }
    }

    private static boolean inFlyMode(ClientGameTestContext context) {
        return context.computeOnClient(client -> FlightControls.inFlyMode());
    }

    private static double stamina(ClientGameTestContext context) {
        return context.computeOnClient(client -> GhastFlight.stamina(ghast(client)));
    }

    private static double heading(ClientGameTestContext context) {
        return context.computeOnClient(client -> FlightAttitude.heading(attitude(client)));
    }

    private static double speed(ClientGameTestContext context) {
        Vec3 from = context.computeOnClient(client -> ghast(client).position());
        context.waitTicks(1);
        return context.computeOnClient(client -> ghast(client).position()).distanceTo(from);
    }

    /** Holds a key and returns the ghast's vertical speed in the world. */
    private static double verticalSpeed(ClientGameTestContext context, int key, int ticks) {
        context.getInput().holdKey(key);
        context.waitTicks(ticks);
        double from = context.computeOnClient(client -> ghast(client).getY());
        context.waitTicks(1);
        double speed = context.computeOnClient(client -> ghast(client).getY()) - from;
        context.getInput().releaseKey(key);
        return speed;
    }

    private static double up(Quaterniond attitude) {
        return attitude.transform(new Vector3d(0, 1, 0)).y;
    }

    private static double rightSide(Quaterniond attitude) {
        return attitude.transform(new Vector3d(-1, 0, 0)).y;
    }

    private static double degreesBetween(Quaterniond from, Quaterniond to) {
        return Math.toDegrees(2.0 * Math.acos(Math.min(1.0, Math.abs(from.dot(to)))));
    }

    private static Quaterniond attitude(Minecraft client) {
        return new Quaterniond(GhastFlight.attitude(ghast(client)).rotation());
    }

    private static HappyGhast serverGhast(ServerPlayer player) {
        if (player.getVehicle() instanceof HappyGhast ghast) {
            return ghast;
        }
        throw new AssertionError("The server dismounted the pilot");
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
