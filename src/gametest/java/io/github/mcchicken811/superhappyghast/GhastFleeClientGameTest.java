package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.client.FleeControls;
import io.github.mcchicken811.superhappyghast.client.SuperHappyGhastClient;
import io.github.mcchicken811.superhappyghast.flee.FleeAttitude;
import io.github.mcchicken811.superhappyghast.flee.GhastFlee;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Vector3d;

public class GhastFleeClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            var connection = world.getConnection();
            connection.waitForChunksDownload();
            var server = world.getServer();
            server.runCommand("time set noon");
            server.runCommand("gamemode survival @p");
            server.runCommand("give @p minecraft:stone 8");
            server.runCommand("execute at @p run summon minecraft:happy_ghast ~ ~40 ~ "
                    + "{equipment:{body:{id:\"minecraft:white_harness\",count:1}}}");
            server.runCommand("execute at @p run ride @p mount @e[type=minecraft:happy_ghast,limit=1,sort=nearest]");
            context.waitFor(client -> connection.getClientPlayer().getVehicle() instanceof HappyGhast);
            context.getInput().lookAt(0, 0);
            context.waitTicks(40);
            check(!context.computeOnClient(client -> KeyMappingContext.conflicts(FleeControls.BOOSTING,
                    KeyMappingContext.of(client.options.keyShift))), "The controls screen would flag Shift for the boost");

            // Holding X cruises slowly ahead, and the cursor starts centred.
            context.getInput().holdKey(InputConstants.KEY_X);
            context.waitTicks(20);
            check(context.computeOnClient(client -> FleeControls.isFleeing()), "Holding X should start flee mode");
            context.takeScreenshot(TestScreenshotOptions.of("flee_start"));
            double cruise = speed(context);
            check(cruise > 0.1 && cruise < 0.2, "Cruising should be slow, was " + cruise);

            // W speeds up and Shift boosts. Space and the other keys do nothing.
            context.getInput().holdKey(InputConstants.KEY_W);
            context.waitTicks(25);
            double thrust = speed(context);
            context.getInput().holdKey(InputConstants.KEY_LSHIFT);
            context.waitTicks(20);
            double boost = speed(context);
            context.getInput().releaseKey(InputConstants.KEY_LSHIFT);
            context.getInput().releaseKey(InputConstants.KEY_W);
            SuperHappyGhast.LOGGER.info("Flee test: cruise {}, thrust {}, boost {} blocks per tick", cruise, thrust,
                    boost);
            check(thrust > 0.4 && boost > 0.9, "Thrust " + thrust + " and boost " + boost + " are too slow");
            context.getInput().pressKey(InputConstants.KEY_V);
            context.getInput().pressKey(InputConstants.KEY_Z);
            context.getInput().pressKey(options -> options.keyInventory);
            context.getInput().pressKey(options -> options.keyDrop);
            context.waitTicks(15);
            connection.waitForServerboundPackets();
            check(context.computeOnClient(client -> client.gui.screen() == null && ghast(client).isAlive()
                    && SuperHappyGhastClient.pilotCharge(client) == null), "A blocked key did something");
            check(server.computeOnServer(mc -> connection.getServerPlayer().getInventory().countItem(
                    net.minecraft.world.item.Items.STONE) == 8 && mc.overworld().getEntities(
                    SuperHappyGhastEntities.CHARGED_FIREBALL, fireball -> true).isEmpty()),
                    "A fleeing pilot dropped an item or fired");

            // Dragging the mouse right turns right for as long as the cursor stays there, and D rolls right.
            double before = context.computeOnClient(client -> FleeAttitude.heading(attitude(client)));
            // Vanilla drops the first movement after grabbing the mouse.
            check(context.computeOnClient(client -> client.mouseHandler.isMouseGrabbed()), "The mouse isn't grabbed");
            context.getInput().moveCursor(1, 0);
            context.getInput().moveCursor(120, -60);
            context.waitTicks(10);
            context.takeScreenshot(TestScreenshotOptions.of("flee_cursor"));
            double after = context.computeOnClient(client -> FleeAttitude.heading(attitude(client)));
            check(after - before > 5.0, "Dragging right should turn right, turned " + (after - before));
            check(context.computeOnClient(client -> FleeAttitude.pitch(attitude(client))) < -2.0,
                    "Dragging up should lift the nose");
            context.getInput().holdKey(InputConstants.KEY_D);
            context.waitTicks(15);
            context.getInput().releaseKey(InputConstants.KEY_D);
            context.waitTicks(1);
            // The ghast's right side is down, on the client and on the server.
            double rightSide = context.computeOnClient(client -> new Quaterniond(attitude(client))
                    .transform(new Vector3d(-1, 0, 0)).y);
            check(rightSide < -0.4, "D should roll right, right side at " + rightSide);
            context.takeScreenshot(TestScreenshotOptions.of("flee_rolled_first_person"));
            connection.waitForServerboundPackets();
            double serverRight = server.computeOnServer(mc -> serverAttitude(connection.getServerPlayer())
                    .transform(new Vector3d(-1, 0, 0)).y);
            check(serverRight < -0.4, "The server's ghast should have rolled too: " + serverRight);
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            context.waitTicks(2);
            context.takeScreenshot(TestScreenshotOptions.of("flee_rolled_third_person"));
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(2);
            context.takeScreenshot(TestScreenshotOptions.of("flee_rolled_front"));
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));

            // Letting go levels out over a second, then normal controls return with the stamina kept.
            context.getInput().releaseKey(InputConstants.KEY_X);
            context.waitTicks(FleeAttitude.RECOVERY_TICKS / 2);
            check(context.computeOnClient(client -> !FleeControls.isFleeing()
                    && GhastFlee.attitude(ghast(client)).active()), "The ghast should be levelling out");
            context.takeScreenshot(TestScreenshotOptions.of("flee_levelling_out"));
            context.waitTicks(FleeAttitude.RECOVERY_TICKS);
            check(!context.computeOnClient(client -> GhastFlee.attitude(ghast(client)).active()),
                    "The ghast should be level again");
            context.takeScreenshot(TestScreenshotOptions.of("flee_level_again"));
            double stamina = context.computeOnClient(client -> GhastFlee.stamina(ghast(client)));
            check(stamina > 0.1 && stamina < 0.9, "Stamina should stay partly used, was " + stamina);

            // Held to the end, the stamina runs out and fleeing stops until X is pressed again.
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
            context.getInput().holdKey(InputConstants.KEY_X);
            context.getInput().holdKey(InputConstants.KEY_LSHIFT);
            context.waitTicks(5);
            check(context.computeOnClient(client -> FleeControls.isFleeing()), "Flee mode should start again");
            context.waitFor(client -> !FleeControls.isFleeing(), 400);
            context.waitTicks(5);
            check(!context.computeOnClient(client -> FleeControls.isFleeing()), "An exhausted ghast kept fleeing");
            context.takeScreenshot(TestScreenshotOptions.of("flee_exhausted"));
            context.getInput().releaseKey(InputConstants.KEY_LSHIFT);
            context.getInput().releaseKey(InputConstants.KEY_X);
            connection.waitForServerboundPackets();
            check(!server.computeOnServer(mc -> connection.getServerPlayer().getVehicle() instanceof HappyGhast ghast
                    && GhastFlee.isFleeing(ghast)), "The server should have stopped fleeing");
        }
    }

    private static double speed(ClientGameTestContext context) {
        Vec3 from = context.computeOnClient(client -> ghast(client).position());
        context.waitTicks(1);
        return context.computeOnClient(client -> ghast(client).position()).distanceTo(from);
    }

    private static Quaterniond attitude(Minecraft client) {
        return new Quaterniond(GhastFlee.attitude(ghast(client)).rotation());
    }

    private static Quaterniond serverAttitude(ServerPlayer player) {
        if (player.getVehicle() instanceof HappyGhast ghast) {
            return new Quaterniond(GhastFlee.attitude(ghast).rotation());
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
