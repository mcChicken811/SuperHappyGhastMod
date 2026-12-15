package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.deck.DeckFixture;
import io.github.mcchicken811.superhappyghast.deck.DeckFixtureTypes;
import io.github.mcchicken811.superhappyghast.deck.DeckSpot;
import io.github.mcchicken811.superhappyghast.deck.GhastDeck;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class GhastDeckClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            var connection = world.getConnection();
            connection.waitForChunksDownload();
            var server = world.getServer();
            server.runCommand("time set noon");
            server.runCommand("gamemode survival @p");
            // A harnessed ghast facing the player, its face 2 blocks away, within survival reach.
            server.runCommand("execute at @p run summon minecraft:happy_ghast ~ ~ ~-4 "
                    + "{NoAI:1b,Rotation:[0f,0f],equipment:{body:{id:\"minecraft:white_harness\",count:1}}}");
            server.runCommand("give @p minecraft:chest");
            server.runCommand("give @p minecraft:trapped_chest");
            server.runCommand("give @p minecraft:ender_chest");
            context.waitTicks(10);

            // Sneak and use each chest on part of the ghast: the nearest deck spot takes it, facing the player.
            context.getInput().holdKey(InputConstants.KEY_LSHIFT);
            place(context, server, connection, 0, new Vec3(1.2, 1.5, 2.0));
            place(context, server, connection, 1, new Vec3(-1.2, 1.5, 2.0));
            check(deckHas(server, DeckSpot.FRONT_LEFT, Items.CHEST, 0), "The chest should stand on the front-left");
            check(deckHas(server, DeckSpot.FRONT_RIGHT, Items.TRAPPED_CHEST, 0),
                    "The trapped chest should stand on the front-right");
            // From the ghast's left side, the ender chest goes on the left seat and faces left.
            standAt(context, server, new Vec3(4.0, 0.0, 0.0), 90.0F);
            place(context, server, connection, 2, new Vec3(2.0, 1.5, 0.0));
            check(deckHas(server, DeckSpot.LEFT, Items.ENDER_CHEST, 1), "The ender chest should stand on the left");
            context.getInput().releaseKey(InputConstants.KEY_LSHIFT);

            // View the deck from above and in front.
            standAt(context, server, new Vec3(0.0, 6.0, 6.5), 180.0F);
            context.getInput().lookAt(180.0F, 35.0F);
            context.waitTicks(10);
            context.takeScreenshot(TestScreenshotOptions.of("deck_chests"));

            // From a platform level with the top, the crosshair reaches the chest above the hitbox.
            standAt(context, server, new Vec3(0.0, DeckSpot.TOP, 3.4), 180.0F);
            aim(context, server, connection, new Vec3(1.5, DeckSpot.TOP + 0.6, 1.5));
            context.getInput().pressKey(options -> options.keyUse);
            context.waitFor(client -> client.player != null && client.player.containerMenu instanceof ChestMenu);
            context.waitTicks(5);
            context.takeScreenshot(TestScreenshotOptions.of("deck_chest_open"));
            context.getInput().pressKey(options -> options.keyInventory);
            context.waitFor(client -> client.gui.screen() == null);

            // Sneak with an empty hand on the chest to take it back.
            context.getInput().pressKey(options -> options.keyHotbarSlots[5]);
            context.getInput().holdKey(InputConstants.KEY_LSHIFT);
            aim(context, server, connection, new Vec3(1.5, DeckSpot.TOP + 0.6, 1.5));
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(5);
            context.getInput().releaseKey(InputConstants.KEY_LSHIFT);
            check(server.computeOnServer(mc -> GhastDeck.deck(ghast(mc)).get(DeckSpot.FRONT_LEFT) == null
                    && connection.getServerPlayer().getInventory().countItem(Items.CHEST) == 1),
                    "Sneaking with an empty hand should take the chest back");
        }
    }

    private static HappyGhast ghast(MinecraftServer server) {
        for (HappyGhast ghast : server.overworld().getEntities(EntityTypes.HAPPY_GHAST, ghast -> true)) {
            return ghast;
        }
        throw new AssertionError("No ghast");
    }

    // Selects a hotbar slot, aims at a point in the ghast's frame and uses the item there.
    private static void place(ClientGameTestContext context, TestServerContext server,
            TestServerConnection connection, int hotbar, Vec3 local) {
        context.getInput().pressKey(options -> options.keyHotbarSlots[hotbar]);
        aim(context, server, connection, local);
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(5);
    }

    private static void aim(ClientGameTestContext context, TestServerContext server, TestServerConnection connection,
            Vec3 local) {
        context.waitTicks(3);
        float[] rotation = server.computeOnServer(mc -> {
            ServerPlayer player = connection.getServerPlayer();
            Vec3 toTarget = GhastFrame.toWorld(ghast(mc), local).subtract(player.getEyePosition());
            float yaw = (float) Math.toDegrees(Mth.atan2(toTarget.z, toTarget.x)) - 90.0F;
            float pitch = (float) -Math.toDegrees(Mth.atan2(toTarget.y, toTarget.horizontalDistance()));
            return new float[] {yaw, pitch};
        });
        context.getInput().lookAt(rotation[0], rotation[1]);
        context.waitTicks(3);
    }

    // Stands the player on a stone block at a point in the ghast's frame, facing a yaw.
    private static void standAt(ClientGameTestContext context, TestServerContext server, Vec3 local, float yaw) {
        server.runOnServer(mc -> {
            Vec3 feet = GhastFrame.toWorld(ghast(mc), local);
            BlockPos below = BlockPos.containing(feet).below();
            if (local.y > 0.0) {
                mc.overworld().setBlockAndUpdate(below, Blocks.STONE.defaultBlockState());
            }
            mc.overworld().players().getFirst().teleportTo(below.getX() + 0.5, below.getY() + 1.0, below.getZ() + 0.5);
        });
        context.getInput().lookAt(yaw, 0.0F);
        context.waitTicks(10);
    }

    private static boolean deckHas(TestServerContext server, DeckSpot spot, Item item,
            int facing) {
        return server.computeOnServer(mc -> {
            DeckFixture fixture = GhastDeck.deck(ghast(mc)).get(spot);
            return fixture != null && fixture.item().is(item) && fixture.facing() == facing
                    && (item == Items.ENDER_CHEST ? fixture.type() == DeckFixtureTypes.ENDER_CHEST
                    : fixture.type() == DeckFixtureTypes.CHEST);
        });
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
