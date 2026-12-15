package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.deck.DeckGrid;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** Walking on a Happy Ghast's blocks and flying them into terrain, with real keys. */
public class GhastDeckCollisionClientGameTest implements FabricClientGameTest {
    private static final double TOP = DeckGrid.TOP;

    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksDownload();
            var server = world.getServer();
            server.runCommand("time set noon");
            server.runCommand("gamemode survival @p");
            server.runCommand("gamerule minecraft:show_advancement_messages false");
            server.runCommand("execute at @p run summon minecraft:happy_ghast ~ ~3 ~-4 "
                    + "{NoAI:1b,Rotation:[0f,0f],equipment:{body:{id:\"minecraft:white_harness\",count:1}}}");
            context.waitTicks(10);
            walkUpstairs(context, server);
            jumpAndOverhang(context, server);
            turned(context, server);
            flyUnderRoof(context, server);
        }
    }

    // Up stairs from the ghast's back onto a block, and into a wall.
    private static void walkUpstairs(ClientGameTestContext context, TestServerContext server) {
        for (int x = -2; x <= 1; x++) {
            put(server, x, 0, -1, Blocks.OAK_STAIRS.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
            put(server, x, 0, 0, Blocks.OAK_PLANKS);
            put(server, x, 0, 1, Blocks.OAK_PLANKS);
            put(server, x, 1, 1, Blocks.BRICKS);
            put(server, x, 2, 1, Blocks.BRICKS);
        }
        standAt(context, server, new Vec3(-0.5, TOP, -1.6), 0.0F);
        near(local(context), new Vec3(-0.5, TOP, -1.6), 0.02, "On the ghast's back");
        context.getInput().holdKeyFor(options -> options.keyUp, 30);
        context.waitTicks(5);
        near(local(context), new Vec3(-0.5, TOP + 1.0, 0.7), 0.01, "Up the stairs and before the wall");
        inStep(context, server);
        context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        context.getInput().lookAt(60.0F, 25.0F);
        context.waitTicks(5);
        context.takeScreenshot(TestScreenshotOptions.of("collision_wall"));
        context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
    }

    // Onto a block by jumping, along a beam past the ghast's edge, and off its end.
    private static void jumpAndOverhang(ClientGameTestContext context, TestServerContext server) {
        clear(server);
        for (int x = 0; x <= 6; x++) {
            put(server, x, 0, 0, Blocks.STONE);
        }
        put(server, 6, 1, 0, Blocks.OAK_FENCE);
        standAt(context, server, new Vec3(-1.0, TOP, 0.5), -90.0F);
        context.getInput().holdKeyFor(options -> options.keyUp, 10);
        context.waitTicks(5);
        near(local(context), new Vec3(-0.3, TOP, 0.5), 0.01, "Before the block");
        context.getInput().holdKey(options -> options.keyUp);
        context.getInput().holdKeyFor(options -> options.keyJump, 3);
        context.getInput().holdKeyFor(options -> options.keyUp, 50);
        context.waitTicks(5);
        // The fence's post starts 6 pixels into its cell.
        near(local(context), new Vec3(6.375 - 0.3, TOP + 1.0, 0.5), 0.01, "Along the beam to the fence");
        inStep(context, server);
        check(server.computeOnServer(mc -> ghast(mc).isOnStillTimeout()), "The ghast should hold still");
        context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        context.getInput().lookAt(120.0F, 20.0F);
        context.waitTicks(5);
        context.takeScreenshot(TestScreenshotOptions.of("collision_overhang"));
        context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));

        // Sneaking stops at the edge, and walking doesn't.
        context.getInput().lookAt(0.0F, 0.0F);
        context.getInput().holdKey(options -> options.keyShift);
        context.getInput().holdKeyFor(options -> options.keyUp, 30);
        near(local(context).y, TOP + 1.0, 0.01, "Sneaking at the edge");
        inStep(context, server);
        context.getInput().releaseKey(options -> options.keyShift);
        context.getInput().holdKeyFor(options -> options.keyUp, 10);
        context.waitTicks(20);
        check(local(context).y < TOP, "The player should have walked off: " + local(context));
        inStep(context, server);
    }

    // Walking into walls of a ghast that faces another way.
    private static void turned(ClientGameTestContext context, TestServerContext server) {
        clear(server);
        for (int x = -2; x <= 1; x++) {
            for (int z = -2; z <= 1; z++) {
                put(server, x, 0, z, Blocks.OAK_PLANKS);
            }
            put(server, x, 1, 1, Blocks.BRICKS);
            put(server, x, 2, 1, Blocks.BRICKS);
        }
        server.runOnServer(mc -> {
            ghast(mc).setYRot(30.0F);
            ghast(mc).yBodyRot = 30.0F;
            ghast(mc).yHeadRot = 30.0F;
        });
        context.waitTicks(20);
        standAt(context, server, new Vec3(0.0, TOP + 1.0, -1.0), 30.0F);
        context.getInput().holdKeyFor(options -> options.keyUp, 20);
        Vec3 at = local(context);
        near(at.y, TOP + 1.0, 0.01, "Height on the turned floor");
        check(at.z > 0.35 && at.z < 0.85, "The turned wall should stop the player, not at " + at);
        // Along the wall without getting caught.
        context.getInput().lookAt(30.0F - 60.0F, 0.0F);
        context.getInput().holdKeyFor(options -> options.keyUp, 10);
        check(local(context).x > at.x + 0.7, "The player should slide along the wall, not stop at " + local(context));
        inStep(context, server);
        context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        context.getInput().lookAt(150.0F, 25.0F);
        context.waitTicks(5);
        context.takeScreenshot(TestScreenshotOptions.of("collision_turned"));
        context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
    }

    // The pilot rises until a tower meets a roof that the ghast itself is far below, then flies it into a wall.
    private static void flyUnderRoof(ClientGameTestContext context, TestServerContext server) {
        clear(server);
        server.runOnServer(mc -> {
            ghast(mc).setYRot(0.0F);
            ghast(mc).yBodyRot = 0.0F;
            ghast(mc).yHeadRot = 0.0F;
            ghast(mc).setNoAi(false);
        });
        for (int y = 0; y < 6; y++) {
            put(server, 0, y, -1, Blocks.BRICKS);
        }
        double roof = Math.ceil(server.computeOnServer(mc -> ghast(mc).getY())) + TOP + 10.0;
        BlockPos middle = server.computeOnServer(mc -> ghast(mc).blockPosition());
        server.runOnServer(mc -> {
            for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-6, 0, -6), middle.offset(6, 0, 25))) {
                mc.overworld().setBlockAndUpdate(pos.atY((int) roof), Blocks.GLASS.defaultBlockState());
            }
            for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-6, 0, 12), middle.offset(6, 0, 12))) {
                mc.overworld().setBlockAndUpdate(pos.atY((int) roof - 1), Blocks.STONE.defaultBlockState());
            }
        });
        server.runCommand("execute as @e[type=minecraft:happy_ghast] run ride @p mount @s");
        context.waitFor(client -> client.player != null && client.player.isPassenger());
        context.getInput().lookAt(0.0F, 0.0F);
        // Boarding right after someone stood on the ghast leaves it still for a moment.
        context.waitTicks(20);
        context.getInput().holdKeyFor(options -> options.keyJump, 120);
        near(ghastPosition(context).y, roof - TOP - 6.0, 0.01, "Under the roof");
        context.getInput().holdKey(options -> options.keyJump);
        context.getInput().holdKeyFor(options -> options.keyUp, 120);
        // The tower's front is one block behind the ghast's middle.
        near(ghastPosition(context).z + 0.0, middle.getZ() + 12.0, 0.25, "Before the beam under the roof");
        check(server.computeOnServer(mc -> ghast(mc).position()).distanceTo(ghastPosition(context)) < 0.05,
                "Server and client should agree about the ghast");
        context.getInput().releaseKey(options -> options.keyJump);
        context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        context.waitTicks(5);
        context.takeScreenshot(TestScreenshotOptions.of("collision_roof"));
        context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
    }

    private static HappyGhast ghast(MinecraftServer server) {
        for (HappyGhast ghast : server.overworld().getEntities(EntityTypes.HAPPY_GHAST, ghast -> true)) {
            return ghast;
        }
        throw new AssertionError("No ghast");
    }

    private static HappyGhast ghast(Minecraft client) {
        if (client.level != null && client.player != null) {
            for (HappyGhast ghast : client.level.getEntities(EntityTypes.HAPPY_GHAST,
                    client.player.getBoundingBox().inflate(100.0), ghast -> true)) {
                return ghast;
            }
        }
        throw new AssertionError("No ghast");
    }

    private static Vec3 ghastPosition(ClientGameTestContext context) {
        return context.computeOnClient(client -> ghast(client).position());
    }

    private static void put(TestServerContext server, int x, int y, int z, Block block) {
        put(server, x, y, z, block.defaultBlockState());
    }

    private static void put(TestServerContext server, int x, int y, int z, BlockState state) {
        server.runOnServer(mc -> mc.overworld().setBlockAndUpdate(new DeckRegion(ghast(mc))
                .anchor(new BlockPos(x, y, z)), state));
    }

    private static void clear(TestServerContext server) {
        server.runOnServer(mc -> {
            for (BlockPos cell : BlockPos.betweenClosed(-8, 0, -8, 8, 8, 8)) {
                mc.overworld().setBlock(new DeckRegion(ghast(mc)).anchor(cell), Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
            }
        });
    }

    private static void standAt(ClientGameTestContext context, TestServerContext server, Vec3 local, float yaw) {
        server.runOnServer(mc -> {
            Vec3 feet = GhastFrame.toWorld(ghast(mc), local);
            mc.overworld().players().getFirst().teleportTo(feet.x, feet.y, feet.z);
        });
        context.getInput().lookAt(yaw, 0.0F);
        context.waitTicks(20);
    }

    /** Returns where the player is, as their client sees it in the ghast's frame. */
    private static Vec3 local(ClientGameTestContext context) {
        return context.computeOnClient(client -> client.player != null
                ? GhastFrame.toLocal(ghast(client), client.player.position()) : Vec3.ZERO);
    }

    // The server would have pulled the player back if it disagreed.
    private static void inStep(ClientGameTestContext context, TestServerContext server) {
        context.waitTicks(3);
        Vec3 here = context.computeOnClient(client -> client.player != null ? client.player.position() : Vec3.ZERO);
        Vec3 there = server.computeOnServer(mc -> {
            ServerPlayer player = mc.overworld().players().getFirst();
            return player.position();
        });
        // Clients keep very small moves to themselves for a while.
        check(here.distanceTo(there) < 0.05, "The client has the player at " + here + " and the server at " + there);
    }

    private static void near(Vec3 actual, Vec3 expected, double tolerance, String what) {
        check(actual.distanceTo(expected) <= tolerance, what + ": expected " + expected + ", got " + actual);
    }

    private static void near(double actual, double expected, double tolerance, String what) {
        check(Math.abs(actual - expected) <= tolerance, what + ": expected " + expected + ", got " + actual);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
