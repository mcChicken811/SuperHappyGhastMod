package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckGrid;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import io.github.mcchicken811.superhappyghast.seat.SeatChoice;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Light from the blocks on a ghast, at night. The same blocks stand in the world too, around a body of dirt, so the
 * screenshots show what the ghast's should look like.
 */
public class GhastDeckLightClientGameTest implements FabricClientGameTest {
    // The ghast's feet, high above the ground. Its cells line up with the world's blocks.
    private static final BlockPos GHAST = new BlockPos(0, 120, 0);
    private static final BlockPos COPY = new BlockPos(60, 120, 0);

    @Override
    public void runTest(ClientGameTestContext context) {
        try (var ownView = ClientOptions.ownView(); var world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksDownload();
            var server = world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("time set midnight");
            look(context, server, GHAST);
            server.runCommand("summon minecraft:happy_ghast 0 120 0 {NoAI:1b,Rotation:[0f,0f],"
                    + "equipment:{body:{id:\"minecraft:white_harness\",count:1}}}");
            context.waitTicks(20);
            compare(context, server, "beam", beam());
            expectBeam(context);
            compare(context, server, "hut", hut());
            expectHut(context);
            compare(context, server, "glass", glass());
            server.runCommand("time set noon");
            context.waitTicks(10);
            compare(context, server, "day", hut());
            flying(context, server);
        }
    }

    // A floor with a lantern in the middle, and a beam out to the left.
    private static Map<BlockPos, BlockState> beam() {
        Map<BlockPos, BlockState> cells = new LinkedHashMap<>();
        for (BlockPos cell : BlockPos.betweenClosed(DeckGrid.MIN, 0, DeckGrid.MIN, DeckGrid.MAX, 0, DeckGrid.MAX)) {
            cells.put(cell.immutable(), Blocks.OAK_PLANKS.defaultBlockState());
        }
        for (int x = 2; x < 14; x++) {
            cells.put(new BlockPos(x, 0, 0), Blocks.OAK_PLANKS.defaultBlockState());
        }
        cells.put(new BlockPos(0, 1, 0), Blocks.LANTERN.defaultBlockState());
        cells.put(new BlockPos(-2, 1, -2), Blocks.STONE.defaultBlockState());
        cells.put(new BlockPos(-2, 1, 1), Blocks.OAK_STAIRS.defaultBlockState());
        return cells;
    }

    // Closed all round, with a lantern inside.
    private static Map<BlockPos, BlockState> hut() {
        Map<BlockPos, BlockState> cells = new LinkedHashMap<>();
        for (BlockPos cell : BlockPos.betweenClosed(DeckGrid.MIN, 0, DeckGrid.MIN, DeckGrid.MAX, 2, DeckGrid.MAX)) {
            if (cell.getY() == 2 || cell.getX() == DeckGrid.MIN || cell.getX() == DeckGrid.MAX
                    || cell.getZ() == DeckGrid.MIN || cell.getZ() == DeckGrid.MAX) {
                cells.put(cell.immutable(), Blocks.OAK_PLANKS.defaultBlockState());
            }
        }
        cells.put(new BlockPos(0, 0, 0), Blocks.LANTERN.defaultBlockState());
        return cells;
    }

    // See-through blocks of every kind in front of and beside each other, and blocks with their own renderers.
    private static Map<BlockPos, BlockState> glass() {
        Map<BlockPos, BlockState> cells = new LinkedHashMap<>();
        cells.put(new BlockPos(-2, 0, 1), Blocks.STAINED_GLASS.pick(DyeColor.RED)
                .defaultBlockState());
        cells.put(new BlockPos(-1, 0, 1), Blocks.STAINED_GLASS.pick(DyeColor.RED)
                .defaultBlockState());
        cells.put(new BlockPos(0, 0, 1), Blocks.GLASS.defaultBlockState());
        cells.put(new BlockPos(1, 0, 1), Blocks.GLASS.defaultBlockState());
        cells.put(new BlockPos(-2, 0, 0), Blocks.STAINED_GLASS.pick(DyeColor.BLUE)
                .defaultBlockState());
        cells.put(new BlockPos(1, 0, 0), Blocks.ICE.defaultBlockState());
        cells.put(new BlockPos(-2, 0, -2), Blocks.GLOWSTONE.defaultBlockState());
        cells.put(new BlockPos(-1, 0, -2), Blocks.CHEST.defaultBlockState());
        cells.put(new BlockPos(1, 0, -2), Blocks.GRASS_BLOCK.defaultBlockState());
        cells.put(new BlockPos(1, 1, -2), Blocks.OAK_LEAVES.defaultBlockState()
                .setValue(BlockStateProperties.PERSISTENT, true));
        return cells;
    }

    // Photographs a build on the ghast, and then around a body of dirt in the world.
    private static void compare(ClientGameTestContext context, TestServerContext server, String name,
            Map<BlockPos, BlockState> cells) {
        build(server, cells);
        look(context, server, GHAST);
        context.takeScreenshot(TestScreenshotOptions.of("deck_light_" + name));
        look(context, server, COPY);
        server.runOnServer(mc -> {
            BlockPos top = COPY.above((int) DeckGrid.TOP);
            BlockPos.betweenClosed(top.offset(-20, -4, -4), top.offset(20, 5, 4)).forEach(pos ->
                    mc.overworld().setBlock(pos, Blocks.AIR.defaultBlockState(), 2));
            BlockPos.betweenClosed(top.offset(-2, -4, -2), top.offset(1, -1, 1)).forEach(pos ->
                    mc.overworld().setBlock(pos, Blocks.DIRT.defaultBlockState(), 2));
            cells.forEach((cell, state) -> mc.overworld().setBlock(top.offset(cell), state, 2));
        });
        context.waitTicks(40);
        context.takeScreenshot(TestScreenshotOptions.of("deck_light_" + name + "_in_the_world"));
        look(context, server, GHAST);
        check(context, "The light of " + name + " differs from the world's", client -> {
            if (client.level == null) {
                return false;
            }
            DeckRegion region = new DeckRegion(ghast(client));
            BlockPos top = COPY.above((int) DeckGrid.TOP);
            for (BlockPos cell : BlockPos.betweenClosed(-5, -6, -5, 16, 4, 5)) {
                int onGhast = client.level.getBrightness(LightLayer.BLOCK, region.anchor(cell));
                int inWorld = client.level.getBrightness(LightLayer.BLOCK, top.offset(cell));
                if (onGhast != inWorld) {
                    throw new AssertionError("Light in " + cell + " with " + name + ": " + onGhast
                            + " on the ghast and " + inWorld + " in the world");
                }
            }
            return true;
        });
    }

    private static void expectBeam(ClientGameTestContext context) {
        check(context, "A lantern should light the ghast, but not fully", client -> {
            int light = bodyLight(client, ghast(client));
            return light >= 3 && light <= 10;
        });
    }

    private static void expectHut(ClientGameTestContext context) {
        // The little floor inside is part of its skin.
        check(context, "A lantern shouldn't light the ghast through walls", client ->
                bodyLight(client, ghast(client)) <= 1);
    }

    // Rolled in fly mode by day and by night, glowing, and in its own screen.
    private static void flying(ClientGameTestContext context, TestServerContext server) {
        server.runCommand("gamemode creative @p");
        Map<BlockPos, BlockState> cells = glass();
        // Where the pilot sits.
        DeckGrid.seatCells(SeatChoice.FRONT).forEach(cells::remove);
        build(server, cells);
        server.runOnServer(mc -> ghast(mc).setNoAi(false));
        server.runOnServer(mc -> mc.overworld().players().getFirst().startRiding(ghast(mc), true, false));
        context.waitFor(client -> client.player != null && client.player.isPassenger());
        server.runCommand("time set midnight");
        context.waitTicks(20);
        check(context, "The pilot should get the light at their head", client -> {
            if (client.player == null || client.level == null) {
                return false;
            }
            BlockPos head = BlockPos.containing(new DeckRegion(ghast(client))
                    .fromWorld(client.player.getEyePosition()));
            int light = client.level.getBrightness(LightLayer.BLOCK, head);
            return light > 0 && bodyLight(client, client.player) == light;
        });
        context.getInput().pressKey(options -> options.keyInventory);
        context.waitTicks(10);
        context.takeScreenshot(TestScreenshotOptions.of("deck_light_menu"));
        context.getInput().pressKey(options -> options.keyInventory);
        context.waitTicks(5);
        context.getInput().pressKey(options -> options.keyTogglePerspective);
        context.getInput().pressKey(InputConstants.KEY_X);
        context.getInput().holdKeyFor(options -> options.keyRight, 15);
        context.waitTicks(30);
        context.takeScreenshot(TestScreenshotOptions.of("deck_light_rolled_night"));
        server.runCommand("time set noon");
        server.runCommand("effect give @e[type=minecraft:happy_ghast] minecraft:glowing 60");
        context.waitTicks(10);
        context.takeScreenshot(TestScreenshotOptions.of("deck_light_rolled_glowing"));
        context.getInput().pressKey(options -> options.keyTogglePerspective);
        context.getInput().pressKey(options -> options.keyTogglePerspective);
    }

    private static void build(TestServerContext server, Map<BlockPos, BlockState> cells) {
        server.runOnServer(mc -> {
            DeckRegion region = new DeckRegion(ghast(mc));
            DeckBlocks.of(ghast(mc)).all().stream().map(block -> block.anchor()).toList().forEach(anchor ->
                    mc.overworld().setBlock(anchor, Blocks.AIR.defaultBlockState(), 2 | 16 | 32));
            cells.forEach((cell, state) -> mc.overworld().setBlock(region.anchor(cell), state, 2 | 16));
        });
    }

    // From above its front left, with the whole build in view.
    private static void look(ClientGameTestContext context, TestServerContext server, BlockPos feet) {
        server.runCommand("tp @p " + (feet.getX() + 9.0) + " " + (feet.getY() + 8.0) + " " + (feet.getZ() + 10.0));
        context.getInput().lookAt(140.0F, 32.0F);
        context.waitTicks(30);
    }

    private static int bodyLight(Minecraft client, Entity entity) {
        return LightCoordsUtil.block(client.getEntityRenderDispatcher().getRenderer(entity)
                .getPackedLightCoords(entity, 1.0F));
    }

    private static HappyGhast ghast(Minecraft client) {
        if (client.level != null) {
            for (HappyGhast ghast : client.level.getEntities(EntityTypes.HAPPY_GHAST,
                    new AABB(BlockPos.ZERO).inflate(1000.0), ghast -> true)) {
                return ghast;
            }
        }
        throw new AssertionError("No ghast");
    }

    private static HappyGhast ghast(MinecraftServer server) {
        for (HappyGhast ghast : server.overworld().getEntities(EntityTypes.HAPPY_GHAST, ghast -> true)) {
            return ghast;
        }
        throw new AssertionError("No ghast");
    }

    private interface Check {
        boolean passes(Minecraft client);
    }

    private static void check(ClientGameTestContext context, String message, Check check) {
        if (!context.computeOnClient(check::passes)) {
            throw new AssertionError(message);
        }
    }
}
