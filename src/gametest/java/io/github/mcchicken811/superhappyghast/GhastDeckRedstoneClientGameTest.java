package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckGrid;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SculkSensorPhase;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Redstone dust, a sculk sensor and TNT on a Happy Ghast, placed and used with real clicks. */
public class GhastDeckRedstoneClientGameTest implements FabricClientGameTest {
    private static final BlockPos LEVER = new BlockPos(1, 0, 1);
    private static final BlockPos DUST = new BlockPos(0, 0, 1);
    private static final BlockPos LAMP = new BlockPos(-1, 0, 1);
    private static final BlockPos SENSOR = new BlockPos(0, 0, -1);
    private static final BlockPos TNT = LAMP.above();

    @Override
    public void runTest(ClientGameTestContext context) {
        try (var ownView = ClientOptions.ownView(); var world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksDownload();
            var server = world.getServer();
            server.runCommand("time set noon");
            server.runCommand("gamemode creative @p");
            server.runCommand("execute at @p run summon minecraft:happy_ghast ~ ~ ~-4 "
                    + "{NoAI:1b,Rotation:[0f,0f],equipment:{body:{id:\"minecraft:white_harness\",count:1}}}");
            context.waitTicks(10);
            standInFront(context, server);
            server.runCommand("give @p minecraft:lever");
            server.runCommand("give @p minecraft:redstone 8");
            server.runCommand("give @p minecraft:redstone_lamp");
            server.runCommand("give @p minecraft:sculk_sensor");
            server.runCommand("give @p minecraft:tnt");
            server.runCommand("give @p minecraft:flint_and_steel");
            context.waitTicks(5);
            clickTop(context, server, 2, LAMP);
            clickTop(context, server, 1, DUST);
            clickTop(context, server, 0, LEVER);
            check(state(context, DUST).is(Blocks.REDSTONE_WIRE), "The dust should lie on the ghast");
            use(context, server, 8, new Vec3(1.5, DeckGrid.TOP + 0.15, 1.5));
            context.waitTicks(5);
            context.takeScreenshot(TestScreenshotOptions.of("deck_redstone_on"));
            check(state(context, DUST).getValue(BlockStateProperties.POWER) == 15, "The dust should have full power, not "
                    + state(context, DUST));
            check(state(context, LAMP).getValue(BlockStateProperties.LIT), "The lamp should light");

            clickTop(context, server, 3, SENSOR);
            context.waitTicks(60);
            use(context, server, 8, new Vec3(1.5, DeckGrid.TOP + 0.15, 1.5));
            context.waitFor(client -> clientState(client, SENSOR).is(Blocks.SCULK_SENSOR) && clientState(client, SENSOR)
                    .getValue(BlockStateProperties.SCULK_SENSOR_PHASE) == SculkSensorPhase.ACTIVE);
            context.takeScreenshot(TestScreenshotOptions.of("deck_sensor_active"));

            // Once it listens again, it hears a door 7 blocks to the ghast's left. The vibration flies to the ghast.
            context.waitTicks(60);
            server.runOnServer(mc -> mc.overworld().gameEvent(GameEvent.BLOCK_OPEN,
                    GhastFrame.toWorld(ghast(mc), new Vec3(7.5, 5.5, -0.5)),
                    GameEvent.Context.of(Blocks.OAK_DOOR.defaultBlockState())));
            context.waitTicks(4);
            context.takeScreenshot(TestScreenshotOptions.of("deck_sensor_vibration"));

            use(context, server, 4, new Vec3(-0.5, DeckGrid.TOP + 1.0, 1.5));
            check(state(context, TNT).is(Blocks.TNT), "The TNT should stand on the ghast");
            use(context, server, 5, new Vec3(-0.5, DeckGrid.TOP + 1.5, 2.0));
            context.waitTicks(20);
            check(state(context, TNT).isAir(), "The TNT should be lit");
            context.takeScreenshot(TestScreenshotOptions.of("deck_tnt_lit"));
            context.waitTicks(70);
            context.takeScreenshot(TestScreenshotOptions.of("deck_tnt_gone"));
            int left = context.computeOnClient(client -> DeckBlocks.of(ghast(client)).count());
            check(left <= 1, "The blast should break the build, but " + left + " blocks are left");
        }
    }

    private static void standInFront(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(mc -> {
            BlockPos below = BlockPos.containing(GhastFrame.toWorld(ghast(mc), new Vec3(0.0, 4.0, 3.6))).below();
            mc.overworld().setBlockAndUpdate(below, Blocks.OBSIDIAN.defaultBlockState());
            mc.overworld().players().getFirst().teleportTo(below.getX() + 0.5, below.getY() + 1.0, below.getZ() + 0.5);
        });
        context.waitTicks(10);
    }

    private static void clickTop(ClientGameTestContext context, TestServerContext server, int hotbar, BlockPos cell) {
        use(context, server, hotbar, new Vec3(cell.getX() + 0.5, DeckGrid.TOP, cell.getZ() + 0.5));
    }

    // Selects a hotbar slot, looks at a point in the ghast's frame and clicks.
    private static void use(ClientGameTestContext context, TestServerContext server, int hotbar, Vec3 local) {
        context.getInput().pressKey(options -> options.keyHotbarSlots[hotbar]);
        float[] rotation = server.computeOnServer(mc -> {
            Vec3 to = GhastFrame.toWorld(ghast(mc), local)
                    .subtract(mc.overworld().players().getFirst().getEyePosition());
            return new float[] {(float) Math.toDegrees(Mth.atan2(to.z, to.x)) - 90.0F,
                    (float) -Math.toDegrees(Mth.atan2(to.y, to.horizontalDistance()))};
        });
        context.getInput().lookAt(rotation[0], rotation[1]);
        context.waitTicks(3);
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(5);
    }

    private static BlockState state(ClientGameTestContext context, BlockPos cell) {
        return context.computeOnClient(client -> clientState(client, cell));
    }

    private static BlockState clientState(Minecraft client, BlockPos cell) {
        HappyGhast ghast = ghast(client);
        return ghast.level().getBlockState(new DeckRegion(ghast).anchor(cell));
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

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
