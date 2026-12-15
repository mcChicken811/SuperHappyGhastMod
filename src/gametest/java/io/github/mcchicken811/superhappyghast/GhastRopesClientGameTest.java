package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.flight.FlightAttitude;
import io.github.mcchicken811.superhappyghast.flight.FlightStamina;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

/** Flies with a boat hanging from the ghast, checks where its ropes are drawn and that they hold. */
public class GhastRopesClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var ownView = ClientOptions.ownView(); var world = context.worldBuilder().create()) {
            var connection = world.getConnection();
            connection.waitForChunksDownload();
            var server = world.getServer();
            var input = context.getInput();
            server.runCommand("time set noon");
            server.runCommand("gamemode creative @p");
            server.runCommand("item replace entity @p hotbar.0 with minecraft:firework_rocket 64");
            server.runCommand("execute at @p run summon minecraft:happy_ghast ~ ~90 ~ "
                    + "{equipment:{body:{id:\"minecraft:white_harness\",count:1}}}");
            server.runCommand("execute at @p run ride @p mount @e[type=minecraft:happy_ghast,limit=1,sort=nearest]");
            context.waitFor(client -> connection.getClientPlayer().getVehicle() instanceof HappyGhast);
            server.runOnServer(mc -> tieBoat(serverGhast(connection.getServerPlayer())));
            input.lookAt(0, 0);
            context.waitTicks(60);
            checkRopes(context, "hovering");
            screenshotFromOutside(context, "ropes_hover");

            input.pressKey(InputConstants.KEY_X);
            context.waitTicks(20);
            checkRopes(context, "level in fly mode");
            for (double up : new double[] {0.7, 0.0, -0.95}) {
                input.holdKey(InputConstants.KEY_D);
                for (int i = 0; i < 80 && up(context) > up; i++) {
                    context.waitTicks(1);
                }
                // Still turning, so the points have to follow within the tick too.
                checkRopes(context, "rolling past " + up);
                input.releaseKey(InputConstants.KEY_D);
                context.waitTicks(25);
                checkRopes(context, "rolled to " + up(context));
                screenshotFromOutside(context, "ropes_rolled_" + Math.round(up * 100));
            }
            input.pressKey(InputConstants.KEY_X);
            context.waitTicks(FlightAttitude.RECOVERY_TICKS / 2);
            checkRopes(context, "levelling out");
            screenshotFromOutside(context, "ropes_levelling_out");
            context.waitTicks(FlightAttitude.RECOVERY_TICKS);
            checkRopes(context, "hovering again");

            // The boat has to keep up at every speed.
            input.pressKey(InputConstants.KEY_X);
            input.holdKey(InputConstants.KEY_W);
            follow(context, world, "thrust", 60);
            server.runOnServer(mc -> serverGhast(connection.getServerPlayer()).setAttached(GhastFlight.STAMINA,
                    FlightStamina.FULL));
            input.holdKey(InputConstants.KEY_LSHIFT);
            follow(context, world, "boost", 60);
            input.releaseKey(InputConstants.KEY_LSHIFT);
            input.holdKey(InputConstants.KEY_LCONTROL);
            follow(context, world, "thrust and descend", 40);
            input.releaseKey(InputConstants.KEY_LCONTROL);
            input.pressKey(options -> options.keyUse);
            follow(context, world, "rockets", 80);
            screenshotFromOutside(context, "ropes_rockets");
            input.releaseKey(InputConstants.KEY_W);
        }
    }

    private static void tieBoat(HappyGhast ghast) {
        Boat boat = EntityTypes.OAK_BOAT.create(ghast.level(), EntitySpawnReason.COMMAND);
        if (boat == null) {
            throw new AssertionError("No boat");
        }
        boat.snapTo(ghast.getX(), ghast.getY() - 4.0, ghast.getZ(), 0.0F, 0.0F);
        ghast.level().addFreshEntity(boat);
        boat.setLeashedTo(ghast, true);
    }

    /** Checks that the four ropes as drawn end at the body's lower corners, in the ghast's own frame. */
    private static void checkRopes(ClientGameTestContext context, String when) {
        context.runOnClient(client -> {
            HappyGhast ghast = ghast(client);
            var ropes = client.getEntityRenderDispatcher().extractEntity(boat(client), 1.0F).leashStates;
            if (ropes == null || ropes.size() != 4) {
                throw new AssertionError("The boat should hang from four ropes " + when);
            }
            Vec3[] corners = ghast.getQuadLeashHolderOffsets();
            for (int i = 0; i < 4; i++) {
                Vec3 end = GhastFrame.toLocal(ghast, ropes.get(i).end);
                check(end.distanceTo(corners[i]) < 0.01, "Rope " + i + " is tied at " + end + " instead of "
                        + corners[i] + " " + when);
            }
        });
    }

    /** Takes a screenshot from a level camera beside the ghast, which sees the corners the pilot's camera can't. */
    private static void screenshotFromOutside(ClientGameTestContext context, String name) {
        context.runOnClient(client -> {
            HappyGhast ghast = ghast(client);
            ArmorStand camera = new ArmorStand(ghast.level(), 0.0, 0.0, 0.0);
            // Behind, to the left and a little below, looking at the space between the ghast and the boat.
            camera.snapTo(ghast.getX() + 8.0, ghast.getY() - 5.0, ghast.getZ() - 8.0, 45.0F, -5.0F);
            camera.setOldPosAndRot();
            camera.yHeadRot = 45.0F;
            camera.yHeadRotO = 45.0F;
            client.setCameraEntity(camera);
        });
        context.takeScreenshot(TestScreenshotOptions.of(name));
        context.runOnClient(client -> {
            if (client.player != null) {
                client.setCameraEntity(client.player);
            }
        });
    }

    /** Flies on for some ticks, checks that the ropes hold and logs how far behind the boat gets. */
    private static void follow(ClientGameTestContext context, TestSingleplayerContext world, String what, int ticks) {
        double furthest = 0.0;
        double longest = 0.0;
        for (int i = 0; i < ticks; i++) {
            context.waitTicks(1);
            double distance = world.getServer().computeOnServer(mc -> {
                HappyGhast ghast = serverGhast(world.getConnection().getServerPlayer());
                var boats = mc.overworld().getEntities(EntityTypes.OAK_BOAT, Boat::isLeashed);
                return boats.isEmpty() ? -1.0 : boats.getFirst().leashDistanceTo(ghast);
            });
            check(distance >= 0.0, "The ropes snapped during " + what + ", last " + furthest + " blocks apart");
            furthest = Math.max(furthest, distance);
            longest = Math.max(longest, context.computeOnClient(client -> {
                var ropes = client.getEntityRenderDispatcher().extractEntity(boat(client), 1.0F).leashStates;
                return ropes == null ? 0.0 : ropes.stream().mapToDouble(r -> r.start.distanceTo(r.end)).max().orElse(0);
            }));
        }
        SuperHappyGhast.LOGGER.info("Ropes test: during {} the boat was up to {} blocks away and ropes drawn up to {}",
                what, furthest, longest);
    }

    private static double up(ClientGameTestContext context) {
        return context.computeOnClient(client -> GhastFlight.attitude(ghast(client)).rotation()
                .transform(new Vector3d(0, 1, 0)).y);
    }

    private static Boat boat(Minecraft client) {
        if (client.level != null) {
            for (var entity : client.level.entitiesForRendering()) {
                if (entity instanceof Boat boat) {
                    return boat;
                }
            }
        }
        throw new AssertionError("The client has no boat");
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
