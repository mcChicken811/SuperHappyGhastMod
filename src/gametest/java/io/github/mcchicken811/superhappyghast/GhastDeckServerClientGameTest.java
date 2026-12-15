package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.deck.DeckBlock;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckGrid;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Building, boarding and walking on a ghast with real input, and finding the build again after leaving. Runs on a
 * dedicated server over a real connection if the Minecraft EULA was accepted for the test, or else in single player.
 */
public class GhastDeckServerClientGameTest implements FabricClientGameTest {
    private static final double TOP = DeckGrid.TOP;
    private static final BlockPos CHEST = new BlockPos(1, 0, 1);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (eulaAccepted()) {
            onDedicatedServer(context);
        } else {
            SuperHappyGhast.LOGGER.info("Testing on the integrated server, because nobody accepted the Minecraft EULA");
            onIntegratedServer(context);
        }
    }

    private static void onDedicatedServer(ClientGameTestContext context) {
        try (TestDedicatedServerContext server = context.worldBuilder().createServer()) {
            Map<BlockPos, BlockState> before;
            try (var connection = server.connect()) {
                connection.waitForChunksDownload();
                check(server.computeOnServer(MinecraftServer::isDedicatedServer), "The server should be dedicated");
                before = play(context, server);
            }
            context.waitTicks(40);
            try (var connection = server.connect()) {
                connection.waitForChunksDownload();
                context.waitTicks(40);
                rejoined(context, server, before);
            }
        }
    }

    private static void onIntegratedServer(ClientGameTestContext context) {
        TestWorldSave save;
        Map<BlockPos, BlockState> before;
        try (var world = context.worldBuilder().create()) {
            save = world.getWorldSave();
            world.getConnection().waitForChunksDownload();
            before = play(context, world.getServer());
        }
        try (var world = save.open()) {
            world.getConnection().waitForChunksDownload();
            context.waitTicks(40);
            rejoined(context, world.getServer(), before);
        }
    }

    // Only the person running the tests can accept it, with -PminecraftEula=true. See docs/code-base-setup.md.
    private static boolean eulaAccepted() {
        Path eula = Path.of("eula.txt");
        try {
            return Files.exists(eula) && Files.readAllLines(eula).contains("eula=true");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Map<BlockPos, BlockState> play(ClientGameTestContext context, TestServerContext server) {
        server.runCommand("time set noon");
        server.runCommand("gamemode survival @p");
        server.runCommand("gamerule minecraft:show_advancement_messages false");
        server.runCommand("execute at @p run summon minecraft:happy_ghast ~ ~ ~-4 "
                + "{NoAI:1b,Rotation:[0f,0f],equipment:{body:{id:\"minecraft:white_harness\",count:1}}}");
        context.waitTicks(20);
        build(context, server);
        useAndMine(context, server);
        board(context, server);
        walk(context, server);
        return server.computeOnServer(mc -> blocks(ghast(mc)));
    }

    private static void build(ClientGameTestContext context, TestServerContext server) {
        server.runCommand("give @p minecraft:oak_planks 16");
        server.runCommand("give @p minecraft:obsidian 16");
        server.runCommand("give @p minecraft:chest 16");
        server.runCommand("give @p minecraft:oak_door 16");
        standInFront(context, server);
        select(context, 0);
        aim(context, server, new Vec3(0.5, TOP, 0.5));
        check(Objects.equals(outlined(context), new BlockPos(0, -1, 0)), "The aimed square should be outlined, not "
                + outlined(context));
        use(context);
        check(has(context, server, BlockPos.ZERO, Blocks.OAK_PLANKS), "Planks should stand on the top");
        aim(context, server, new Vec3(0.5, TOP + 1.0, 0.5));
        check(Objects.equals(outlined(context), BlockPos.ZERO), "The planks should be outlined");
        use(context);
        check(has(context, server, new BlockPos(0, 1, 0), Blocks.OAK_PLANKS), "Planks should stack");
        select(context, 3);
        aim(context, server, new Vec3(-1.5, TOP, 0.5));
        use(context);
        check(has(context, server, new BlockPos(-2, 0, 0), Blocks.OAK_DOOR)
                && has(context, server, new BlockPos(-2, 1, 0), Blocks.OAK_DOOR), "A whole door should stand");
        check(server.computeOnServer(mc -> player(mc).getInventory().countItem(Items.OAK_PLANKS)) == 14
                && context.computeOnClient(client -> client.player != null
                && client.player.getInventory().countItem(Items.OAK_PLANKS) == 14), "Two planks should be used up");

        select(context, 1);
        aim(context, server, new Vec3(1.5, TOP, 0.5));
        use(context);
        check(server.computeOnServer(mc -> DeckBlocks.of(ghast(mc)).count()) == 4, "Obsidian should be refused");
        check(hint(context).contains("too heavy"), "A hint should say why, not \"" + hint(context) + "\"");
        // What the client predicted goes away again.
        context.waitTicks(30);
        check(context.computeOnClient(client -> DeckBlocks.of(ghast(client)).count()) == 4,
                "The client should show no obsidian");
    }

    private static void useAndMine(ClientGameTestContext context, TestServerContext server) {
        select(context, 2);
        aim(context, server, new Vec3(1.5, TOP, 1.5));
        use(context);
        check(has(context, server, CHEST, Blocks.CHEST), "A chest should stand on the corner");
        server.runOnServer(mc -> {
            if (block(ghast(mc), CHEST).entity() instanceof Container chest) {
                chest.setItem(4, new ItemStack(Items.DIAMOND, 7));
            }
        });
        select(context, 8);
        aim(context, server, new Vec3(1.5, TOP + 0.5, 1.9));
        context.getInput().pressKey(options -> options.keyUse);
        context.waitFor(client -> client.player != null && client.player.containerMenu instanceof ChestMenu menu
                && menu.getSlot(4).getItem().getCount() == 7);
        context.waitTicks(5);
        context.takeScreenshot(TestScreenshotOptions.of("deck_server_chest"));
        context.getInput().pressKey(options -> options.keyInventory);
        context.waitFor(client -> client.gui.screen() == null);

        // Someone else mines the planks. Their cracks arrive here.
        BlockPos planks = new BlockPos(0, 1, 0);
        server.runOnServer(mc -> mc.overworld().destroyBlockProgress(-7,
                new DeckRegion(ghast(mc)).anchor(planks), 5));
        context.waitFor(client -> client.level != null && client.level.destructionProgress()
                .containsKey(new DeckRegion(ghast(client)).anchor(planks).asLong()));
        context.takeScreenshot(TestScreenshotOptions.of("deck_server_cracks"));
        server.runOnServer(mc -> mc.overworld().destroyBlockProgress(-7,
                new DeckRegion(ghast(mc)).anchor(planks), -1));

        aim(context, server, new Vec3(0.5, TOP + 1.5, 1.0));
        context.getInput().holdKey(options -> options.keyAttack);
        context.waitFor(client -> DeckBlocks.of(ghast(client)).get(planks) == null, 400);
        context.getInput().releaseKey(options -> options.keyAttack);
        context.waitTicks(10);
        check(has(context, server, planks, Blocks.AIR), "Holding attack should mine the planks");
        check(server.computeOnServer(mc -> player(mc).getInventory().countItem(Items.OAK_PLANKS)
                + mc.overworld().getEntities(EntityTypes.ITEM, item -> item.getItem().is(Items.OAK_PLANKS)).stream()
                .map(ItemEntity::getItem).mapToInt(ItemStack::getCount).sum()) == 15, "The planks should drop once");
    }

    // The chest stands beside the pilot's seat and leaves it open. Planks on one of its squares close it.
    private static void board(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(mc -> mc.overworld().getEntities(EntityTypes.ITEM, item -> true)
                .forEach(ItemEntity::discard));
        put(server, new BlockPos(0, 0, 1), Blocks.OAK_PLANKS.defaultBlockState());
        server.runCommand("execute at @e[type=minecraft:happy_ghast,limit=1] run tp @p ~ ~ ~4.5 180 0");
        context.waitTicks(20);
        select(context, 8);
        Vec3 face = new Vec3(0.0, 2.0, 2.0);
        aim(context, server, face);
        use(context);
        check(!riding(context), "A blocked seat should stay empty");
        put(server, new BlockPos(0, 0, 1), Blocks.AIR.defaultBlockState());
        select(context, 0);
        aim(context, server, face);
        use(context);
        check(!riding(context), "Holding a block should not board");
        select(context, 8);
        aim(context, server, face);
        use(context);
        context.waitFor(client -> client.player != null && client.player.getVehicle() instanceof HappyGhast);
        server.runCommand("ride @p dismount");
        context.waitFor(client -> client.player != null && client.player.getVehicle() == null);
    }

    // Up a stair onto planks, where the server has to agree with every step.
    private static void walk(ClientGameTestContext context, TestServerContext server) {
        put(server, new BlockPos(0, 0, 0), Blocks.AIR.defaultBlockState());
        put(server, new BlockPos(-1, 0, -1), Blocks.OAK_STAIRS.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        put(server, new BlockPos(-1, 0, 0), Blocks.OAK_PLANKS.defaultBlockState());
        put(server, new BlockPos(-1, 0, 1), Blocks.OAK_PLANKS.defaultBlockState());
        put(server, new BlockPos(-1, 1, 1), Blocks.BRICKS.defaultBlockState());
        // The ghast turned to where its pilot looked.
        server.runOnServer(mc -> {
            ghast(mc).setYRot(0.0F);
            ghast(mc).yBodyRot = 0.0F;
            ghast(mc).yHeadRot = 0.0F;
        });
        context.waitTicks(20);
        server.runOnServer(mc -> {
            Vec3 start = GhastFrame.toWorld(ghast(mc), new Vec3(-0.5, TOP, -1.6));
            player(mc).teleportTo(start.x, start.y, start.z);
        });
        // The server's move also sets the rotation, so look afterwards.
        context.waitTicks(10);
        context.getInput().lookAt(0.0F, 0.0F);
        context.waitTicks(20);
        context.getInput().holdKeyFor(options -> options.keyUp, 30);
        context.waitTicks(40);
        standsOnPlanks(context, server, "after walking up");
        context.takeScreenshot(TestScreenshotOptions.of("deck_server_stairs"));
    }

    private static void rejoined(ClientGameTestContext context, TestServerContext server,
            Map<BlockPos, BlockState> before) {
        check(before.equals(server.computeOnServer(mc -> blocks(ghast(mc)))), "The server should keep the build");
        Map<BlockPos, BlockState> seen = context.computeOnClient(client -> blocks(ghast(client)));
        check(before.equals(seen), "The client should see " + before + ", not " + seen);
        check(server.computeOnServer(mc -> block(ghast(mc), CHEST).entity() instanceof Container chest
                && chest.countItem(Items.DIAMOND) == 7), "The chest should keep its diamonds");
        standsOnPlanks(context, server, "after joining again");
    }

    private static void standsOnPlanks(ClientGameTestContext context, TestServerContext server, String when) {
        Vec3 here = context.computeOnClient(client -> client.player != null
                ? GhastFrame.toLocal(ghast(client), client.player.position()) : Vec3.ZERO);
        Vec3 there = server.computeOnServer(mc -> GhastFrame.toLocal(ghast(mc), player(mc).position()));
        Vec3 expected = new Vec3(-0.5, TOP + 1.0, 0.7);
        check(here.distanceTo(expected) < 0.05 && there.distanceTo(expected) < 0.05,
                "The player should stand at " + expected + " " + when + ", not at " + here + " for the client and "
                + there + " for the server");
    }

    private static void standInFront(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(mc -> {
            BlockPos below = BlockPos.containing(GhastFrame.toWorld(ghast(mc), new Vec3(0.0, TOP, 3.4))).below();
            mc.overworld().setBlockAndUpdate(below, Blocks.STONE.defaultBlockState());
            player(mc).teleportTo(below.getX() + 0.5, below.getY() + 1.0, below.getZ() + 0.5);
        });
        context.waitTicks(20);
    }

    private static Map<BlockPos, BlockState> blocks(HappyGhast ghast) {
        return DeckBlocks.of(ghast).all().stream().collect(Collectors.toMap(DeckBlock::cell, DeckBlock::state));
    }

    private static DeckBlock block(HappyGhast ghast, BlockPos cell) {
        DeckBlock block = DeckBlocks.of(ghast).get(cell);
        if (block == null) {
            throw new AssertionError("Nothing stands at " + cell);
        }
        return block;
    }

    private static void put(TestServerContext server, BlockPos cell, BlockState state) {
        server.runOnServer(mc -> mc.overworld().setBlockAndUpdate(new DeckRegion(ghast(mc)).anchor(cell), state));
    }

    /** Returns whether the server and the client both have a block in a cell. */
    private static boolean has(ClientGameTestContext context, TestServerContext server, BlockPos cell,
            Block block) {
        return server.computeOnServer(mc -> DeckBlocks.of(ghast(mc)).stateAt(cell).is(block))
                && context.computeOnClient(client -> DeckBlocks.of(ghast(client)).stateAt(cell).is(block));
    }

    private static boolean riding(ClientGameTestContext context) {
        return context.computeOnClient(client -> client.player != null && client.player.isPassenger());
    }

    private static String hint(ClientGameTestContext context) {
        return context.computeOnClient(client -> {
            try {
                var field = Hud.class.getDeclaredField("overlayMessageString");
                field.setAccessible(true);
                return field.get(client.gui.hud) instanceof Component hint ? hint.getString() : "";
            } catch (ReflectiveOperationException e) {
                throw new AssertionError("No message above the hotbar to read", e);
            }
        });
    }

    private static @Nullable BlockPos outlined(ClientGameTestContext context) {
        return context.computeOnClient(client -> {
            BlockOutlineRenderState outline =
                    client.gameRenderer.gameRenderState().levelRenderState.blockOutlineRenderState;
            DeckRegion region = client.level != null && outline != null
                    ? DeckRegion.at(client.level, outline.pos()) : null;
            return region != null && outline != null ? region.cell(outline.pos()) : null;
        });
    }

    private static void select(ClientGameTestContext context, int hotbar) {
        context.getInput().pressKey(options -> options.keyHotbarSlots[hotbar]);
        context.waitTicks(3);
    }

    private static void use(ClientGameTestContext context) {
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(10);
    }

    private static void aim(ClientGameTestContext context, TestServerContext server, Vec3 local) {
        float[] rotation = server.computeOnServer(mc -> {
            Vec3 toTarget = GhastFrame.toWorld(ghast(mc), local).subtract(player(mc).getEyePosition());
            return new float[] {(float) Math.toDegrees(Mth.atan2(toTarget.z, toTarget.x)) - 90.0F,
                    (float) -Math.toDegrees(Mth.atan2(toTarget.y, toTarget.horizontalDistance()))};
        });
        context.getInput().lookAt(rotation[0], rotation[1]);
        context.waitTicks(5);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static HappyGhast ghast(MinecraftServer server) {
        for (HappyGhast ghast : server.overworld().getEntities(EntityTypes.HAPPY_GHAST, ghast -> true)) {
            return ghast;
        }
        throw new AssertionError("No ghast on the server");
    }

    private static HappyGhast ghast(Minecraft client) {
        if (client.level != null && client.player != null) {
            for (HappyGhast ghast : client.level.getEntities(EntityTypes.HAPPY_GHAST,
                    client.player.getBoundingBox().inflate(100.0), ghast -> true)) {
                return ghast;
            }
        }
        throw new AssertionError("No ghast on the client");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
