package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.client.SuperHappyGhastClient;
import io.github.mcchicken811.superhappyghast.seat.GhastSeats;
import io.github.mcchicken811.superhappyghast.seat.SeatChoice;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;

public class GhastSeatsClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var ownView = ClientOptions.ownView(); var world = context.worldBuilder().create()) {
            var connection = world.getConnection();
            connection.waitForChunksDownload();
            var server = world.getServer();
            server.runCommand("time set noon");
            // A harnessed ghast facing north, so the player standing south of it looks at its back.
            server.runCommand("execute at @p run summon minecraft:happy_ghast ~ ~1 ~-4 "
                    + "{NoAI:1b,Rotation:[180f,0f],equipment:{body:{id:\"minecraft:white_harness\",count:1}}}");
            context.waitTicks(10);

            // Right-clicking the ghast's back seats the player at the back, as a passenger.
            clickGhast(context, server);
            context.waitFor(client -> client.player != null && client.player.getVehicle() instanceof HappyGhast);
            check(seat(server, connection) == SeatChoice.BACK, "Clicking the back should seat there");
            context.waitTicks(5);
            check(context.computeOnClient(client -> SuperHappyGhastClient.pilotCharge(client) == null),
                    "A back-seat rider should not get the charge bar");
            context.getInput().pressKey(InputConstants.KEY_V);
            context.waitTicks(3);
            check(server.computeOnServer(mc -> mc.overworld().getEntities(SuperHappyGhastEntities.CHARGED_FIREBALL,
                    fireball -> true).isEmpty()), "A back-seat rider fired");
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            context.waitTicks(5);
            context.takeScreenshot(TestScreenshotOptions.of("seat_back"));
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));

            // Leave, walk round to the face and click it: the front seat steers.
            context.getInput().pressKey(InputConstants.KEY_Z);
            context.waitFor(client -> client.player != null && client.player.getVehicle() == null);
            server.runCommand("execute at @e[type=minecraft:happy_ghast,limit=1] run tp @p ~ ~-1 ~-4 0 0");
            context.waitTicks(20);
            clickGhast(context, server);
            context.waitFor(client -> client.player != null && client.player.getVehicle() instanceof HappyGhast);
            check(seat(server, connection) == SeatChoice.FRONT, "Clicking the face should seat in front");
            context.waitFor(client -> SuperHappyGhastClient.pilotCharge(client) != null);
        }
    }

    // Looks at the ghast's centre and right-clicks it, as a player would.
    private static void clickGhast(ClientGameTestContext context, TestServerContext server) {
        BlockPos centre = server.computeOnServer(mc -> {
            for (HappyGhast ghast : mc.overworld().getEntities(EntityTypes.HAPPY_GHAST, ghast -> true)) {
                return BlockPos.containing(ghast.getBoundingBox().getCenter());
            }
            throw new AssertionError("No ghast");
        });
        context.getInput().lookAt(centre);
        context.waitTicks(2);
        context.getInput().pressKey(options -> options.keyUse);
    }

    private static int seat(TestServerContext server, TestServerConnection connection) {
        return server.computeOnServer(mc -> {
            ServerPlayer player = connection.getServerPlayer();
            return player.getVehicle() instanceof HappyGhast ghast ? GhastSeats.seatOf(ghast, player) : -1;
        });
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
