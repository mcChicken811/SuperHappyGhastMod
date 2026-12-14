package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.phys.HitResult;

public class FireballKeyGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            var connection = world.getConnection();
            connection.waitForChunksDownload();
            var server = world.getServer();
            server.runCommand("execute at @p run summon minecraft:happy_ghast ~ ~6 ~ {NoAI:1b}");
            server.runCommand("execute at @p run ride @p mount @e[type=minecraft:happy_ghast,limit=1,sort=nearest]");
            context.waitFor(client -> connection.getClientPlayer().getVehicle() instanceof HappyGhast);
            context.getInput().lookAt(0, -45);
            context.waitTicks(3);
            context.getInput().holdKeyFor(InputConstants.KEY_V, 5);
            connection.waitForServerboundPackets();
            server.runOnServer(mc -> checkRisingShot(connection.getServerPlayer(), "sky"));

            // The rider looks horizontally at a block above the ghast's eyes.
            // A second rising shot therefore requires the block-target path.
            context.getInput().lookAt(0, 0);
            context.waitTicks(3);
            server.runCommand("execute as @p at @s anchored eyes run setblock ^ ^ ^3 minecraft:stone");
            context.waitFor(client -> client.hitResult != null && client.hitResult.getType() == HitResult.Type.BLOCK);
            context.getInput().pressKey(InputConstants.KEY_V);
            connection.waitForServerboundPackets();
            server.runOnServer(mc -> checkRisingShot(connection.getServerPlayer(), "block"));
        }
    }

    private static void checkRisingShot(ServerPlayer pilot, String target) {
        var shots = pilot.level().getEntities(EntityTypes.FIREBALL, pilot.getBoundingBox().inflate(16),
                shot -> shot.getOwner() == pilot.getVehicle());
        if (shots.size() != 1 || shots.getFirst().getDeltaMovement().y() <= 0) {
            throw new AssertionError("Expected one rising fireball when targeting " + target);
        }
        shots.getFirst().discard();
    }
}
