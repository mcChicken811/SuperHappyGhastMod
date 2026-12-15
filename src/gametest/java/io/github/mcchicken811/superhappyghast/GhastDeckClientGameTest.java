package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.deck.DeckBlock;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckCell;
import io.github.mcchicken811.superhappyghast.deck.DeckFixture;
import io.github.mcchicken811.superhappyghast.deck.DeckSpot;
import io.github.mcchicken811.superhappyghast.deck.GhastDeck;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.client.resources.sounds.SoundInstance;
import io.github.mcchicken811.superhappyghast.client.DeckMusic;
import net.minecraft.client.gui.screens.inventory.FurnaceScreen;
import net.minecraft.client.gui.screens.inventory.SignEditScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.LidBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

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
            check(deckHas(server, DeckSpot.FRONT_LEFT, Blocks.CHEST, Direction.SOUTH), "The chest should stand on the front-left");
            check(deckHas(server, DeckSpot.FRONT_RIGHT, Blocks.TRAPPED_CHEST, Direction.SOUTH),
                    "The trapped chest should stand on the front-right");
            // From the ghast's left side, the ender chest goes on the left seat and faces left.
            standAt(context, server, new Vec3(4.0, 0.0, 0.0), 90.0F);
            place(context, server, connection, 2, new Vec3(2.0, 1.5, 0.0));
            check(deckHas(server, DeckSpot.LEFT, Blocks.ENDER_CHEST, Direction.EAST), "The ender chest should stand on the left");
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
            check(context.computeOnClient(client -> clientBlock(client, DeckSpot.FRONT_LEFT) instanceof DeckBlock chest
                    && chest.entity() instanceof LidBlockEntity lid && lid.getOpenNess(1.0F) > 0.0F),
                    "The chest's lid should open");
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

            workingBlocks(context, server, connection);
            decorations(context, server, connection);
            placementOutline(context, server, connection);
            lightAtNight(context, server);
        }
    }

    // Real clicks on a furnace, a sign and a plain block, from a platform level with the top.
    private static void workingBlocks(ClientGameTestContext context, TestServerContext server,
            TestServerConnection connection) {
        put(server, DeckSpot.FRONT_LEFT, Blocks.FURNACE.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        put(server, DeckSpot.FRONT_RIGHT, Blocks.OAK_SIGN.defaultBlockState()
                .setValue(BlockStateProperties.ROTATION_16, 0));
        server.runOnServer(mc -> {
            if (DeckBlocks.of(ghast(mc)).get(DeckSpot.FRONT_LEFT) instanceof DeckBlock block
                    && block.entity() instanceof Container furnace) {
                furnace.setItem(0, new ItemStack(Items.RAW_GOLD, 3));
                furnace.setItem(1, new ItemStack(Items.COAL));
            }
        });
        context.waitFor(client -> clientBlock(client, DeckSpot.FRONT_LEFT) instanceof DeckBlock furnace
                && furnace.state().getValue(BlockStateProperties.LIT));
        aim(context, server, connection, new Vec3(1.5, DeckSpot.TOP + 0.5, 2.0));
        context.waitTicks(2);
        context.takeScreenshot(TestScreenshotOptions.of("deck_furnace_outlined"));
        context.getInput().pressKey(options -> options.keyUse);
        context.waitFor(client -> client.gui.screen() instanceof FurnaceScreen);
        context.waitTicks(10);
        context.takeScreenshot(TestScreenshotOptions.of("deck_furnace_open"));
        context.getInput().pressKey(options -> options.keyInventory);
        context.waitFor(client -> client.gui.screen() == null);

        // Write on a sign. Its text reaches the server and comes back to be drawn.
        aim(context, server, connection, new Vec3(-1.5, DeckSpot.TOP + 0.8, 1.5));
        context.getInput().pressKey(options -> options.keyUse);
        context.waitFor(client -> client.gui.screen() instanceof SignEditScreen);
        context.getInput().typeChars("Ghast");
        context.waitTicks(2);
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitFor(client -> client.level != null
                && clientBlock(client, DeckSpot.FRONT_RIGHT) instanceof DeckBlock block
                && block.entity() instanceof SignBlockEntity sign
                && sign.getUpdateTag(client.level.registryAccess()).getCompoundOrEmpty("front_text").toString()
                .contains("Ghast"));
        context.waitTicks(5);
        context.takeScreenshot(TestScreenshotOptions.of("deck_sign"));

        // A jukebox's music follows the ghast.
        List<SoundInstance> music = new CopyOnWriteArrayList<>();
        context.runOnClient(client -> client.getSoundManager().addListener((sound, event, range, loaded) -> {
            if (sound instanceof DeckMusic) {
                music.add(sound);
            }
        }));
        put(server, DeckSpot.BACK, Blocks.JUKEBOX.defaultBlockState());
        server.runOnServer(mc -> {
            if (DeckBlocks.of(ghast(mc)).get(DeckSpot.BACK) instanceof DeckBlock block
                    && block.entity() instanceof JukeboxBlockEntity jukebox) {
                jukebox.setTheItem(new ItemStack(Items.MUSIC_DISC_CAT));
            }
        });
        context.waitFor(client -> !music.isEmpty());
        double height = music.getFirst().getY();
        server.runOnServer(mc -> ghast(mc).setPos(ghast(mc).position().add(0.0, 2.0, 0.0)));
        context.waitFor(client -> music.getFirst().getY() > height + 1.5);
        server.runOnServer(mc -> ghast(mc).setPos(ghast(mc).position().add(0.0, -2.0, 0.0)));
        context.waitFor(client -> music.getFirst().getY() < height + 0.1);
        put(server, DeckSpot.BACK, Blocks.AIR.defaultBlockState());

        // Break the sign with the attack key, as in the world.
        context.getInput().holdKeyFor(options -> options.keyAttack, 60);
        check(server.computeOnServer(mc -> GhastDeck.deck(ghast(mc)).get(DeckSpot.FRONT_RIGHT) == null),
                "Holding attack should break the sign");
        context.waitFor(client -> clientBlock(client, DeckSpot.FRONT_RIGHT) == null);

        put(server, DeckSpot.FRONT_RIGHT, Blocks.OAK_PLANKS.defaultBlockState());
        context.waitTicks(5);
        aim(context, server, connection, new Vec3(-1.5, DeckSpot.TOP + 0.5, 2.0));
        context.getInput().holdKey(options -> options.keyAttack);
        context.waitTicks(30);
        context.takeScreenshot(TestScreenshotOptions.of("deck_breaking"));
        context.getInput().releaseKey(options -> options.keyAttack);

        // A plain block is in the way of a click, like one in the world: the player doesn't board.
        put(server, DeckSpot.FRONT_RIGHT, Blocks.DIAMOND_BLOCK.defaultBlockState());
        context.waitTicks(5);
        aim(context, server, connection, new Vec3(-1.5, DeckSpot.TOP + 0.5, 2.0));
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(5);
        check(context.computeOnClient(client -> client.player != null && !client.player.isPassenger()),
                "Clicking a plain block should not board");
    }

    // Small decorations in the gaps, two of them placed from the ground and the rest put there for the screenshots.
    private static void decorations(ClientGameTestContext context, TestServerContext server,
            TestServerConnection connection) {
        for (DeckSpot spot : DeckSpot.values()) {
            put(server, spot, spot.small() ? Blocks.AIR.defaultBlockState() : Blocks.BOOKSHELF.defaultBlockState());
        }
        server.runCommand("clear @p");
        server.runCommand("give @p minecraft:lantern");
        server.runCommand("give @p minecraft:skeleton_skull");
        standAt(context, server, new Vec3(0.0, 0.0, 4.0), 180.0F);
        context.getInput().holdKey(InputConstants.KEY_LSHIFT);
        place(context, server, connection, 0, new Vec3(0.75, 1.5, 2.0));
        place(context, server, connection, 1, new Vec3(-0.75, 1.5, 2.0));
        context.getInput().releaseKey(InputConstants.KEY_LSHIFT);
        check(server.computeOnServer(mc -> {
            DeckFixture lantern = GhastDeck.deck(ghast(mc)).get(DeckSpot.GAP_FRONT_LEFT);
            DeckFixture skull = GhastDeck.deck(ghast(mc)).get(DeckSpot.GAP_FRONT_RIGHT);
            return lantern != null && lantern.state().is(Blocks.LANTERN)
                    && skull != null && skull.state().is(Blocks.SKELETON_SKULL);
        }), "The lantern and the skull should stand beside the pilot's seat");
        put(server, DeckSpot.GAP_LEFT_FRONT, Blocks.TORCH.defaultBlockState());
        put(server, DeckSpot.GAP_LEFT_BACK, Blocks.POTTED_POPPY.defaultBlockState());
        put(server, DeckSpot.GAP_RIGHT_FRONT, Blocks.CREEPER_HEAD.defaultBlockState());
        put(server, DeckSpot.GAP_RIGHT_BACK, Blocks.SOUL_LANTERN.defaultBlockState());
        put(server, DeckSpot.GAP_BACK_LEFT, Blocks.PLAYER_HEAD.defaultBlockState());
        put(server, DeckSpot.GAP_BACK_RIGHT, Blocks.AMETHYST_CLUSTER.defaultBlockState());
        standAt(context, server, new Vec3(0.0, 6.0, 5.5), 180.0F);
        context.getInput().lookAt(180.0F, 35.0F);
        context.waitTicks(10);
        context.takeScreenshot(TestScreenshotOptions.of("deck_decorations"));
        standAt(context, server, new Vec3(4.5, 6.0, 0.0), 90.0F);
        context.getInput().lookAt(90.0F, 35.0F);
        context.waitTicks(10);
        context.takeScreenshot(TestScreenshotOptions.of("deck_decorations_side"));
        // Standing on top and looking slightly up, only the blocks are in view. The ghast must still be drawn for them.
        standAt(context, server, new Vec3(0.0, DeckSpot.TOP, 0.0), 0.0F);
        context.getInput().lookAt(0.0F, -12.0F);
        context.waitTicks(10);
        context.takeScreenshot(TestScreenshotOptions.of("deck_from_top"));
    }

    // The outline of what a click would place, from the ground and from on top.
    private static void placementOutline(ClientGameTestContext context, TestServerContext server,
            TestServerConnection connection) {
        for (DeckSpot spot : DeckSpot.values()) {
            put(server, spot, Blocks.AIR.defaultBlockState());
        }
        put(server, DeckSpot.FRONT_LEFT, Blocks.BOOKSHELF.defaultBlockState());
        server.runCommand("clear @p");
        server.runCommand("give @p minecraft:torch");
        server.runCommand("give @p minecraft:oak_stairs");
        server.runCommand("give @p minecraft:obsidian");
        // Too far away to click the ghast, the crosshair doesn't reach the bookshelf through its body either.
        standAt(context, server, new Vec3(0.0, 0.0, 4.0), 180.0F);
        outlines(context, server, connection, 0, new Vec3(1.5, 3.5, 2.0), null, null);
        standAt(context, server, new Vec3(0.0, 0.0, 3.4), 180.0F);
        aim(context, server, connection, new Vec3(0.75, 1.5, 2.0));
        check(outlined(context) == null, "Nothing should be outlined without sneaking");
        context.getInput().holdKey(InputConstants.KEY_LSHIFT);
        outlines(context, server, connection, 0, new Vec3(0.75, 3.0, 2.0), DeckSpot.GAP_FRONT_LEFT,
                "deck_outline_gap_from_ground");
        outlines(context, server, connection, 0, new Vec3(-1.5, 3.0, 2.0), DeckSpot.FRONT_RIGHT,
                "deck_outline_torch_from_ground");
        outlines(context, server, connection, 1, new Vec3(-1.5, 3.0, 2.0), DeckSpot.FRONT_RIGHT,
                "deck_outline_stairs_from_ground");
        outlines(context, server, connection, 1, new Vec3(1.5, 3.0, 2.0), null, null);
        outlines(context, server, connection, 2, new Vec3(-1.5, 3.0, 2.0), null, null);
        outlines(context, server, connection, 0, new Vec3(0.0, 3.0, 2.0), null, null);

        standAt(context, server, new Vec3(0.0, DeckSpot.TOP, 0.0), 0.0F);
        outlines(context, server, connection, 0, new Vec3(0.75, DeckSpot.TOP, 1.5), DeckSpot.GAP_FRONT_LEFT,
                "deck_outline_gap_from_top");
        outlines(context, server, connection, 1, new Vec3(-1.5, DeckSpot.TOP, 1.5), DeckSpot.FRONT_RIGHT,
                "deck_outline_stairs_from_top");
        // The click fills the spot that was outlined.
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(5);
        context.getInput().releaseKey(InputConstants.KEY_LSHIFT);
        check(server.computeOnServer(mc -> GhastDeck.deck(ghast(mc)).get(DeckSpot.FRONT_RIGHT)
                instanceof DeckFixture stairs && stairs.state().is(Blocks.OAK_STAIRS)),
                "The stairs should stand where they were outlined");
    }

    // Aims at a point with a hotbar item and checks which spot is outlined, or that none is.
    private static void outlines(ClientGameTestContext context, TestServerContext server,
            TestServerConnection connection, int hotbar, Vec3 local, @Nullable DeckSpot spot,
            @Nullable String screenshot) {
        context.getInput().pressKey(options -> options.keyHotbarSlots[hotbar]);
        aim(context, server, connection, local);
        context.waitTicks(5);
        DeckSpot outlined = outlined(context);
        check(outlined == spot, "Aiming at " + local + " with item " + hotbar + " should outline " + spot + ", not "
                + outlined);
        if (screenshot != null) {
            context.takeScreenshot(TestScreenshotOptions.of(screenshot));
        }
    }

    private static @Nullable DeckSpot outlined(ClientGameTestContext context) {
        return context.computeOnClient(client -> {
            BlockOutlineRenderState outline =
                    client.gameRenderer.gameRenderState().levelRenderState.blockOutlineRenderState;
            DeckCell cell = client.level != null && outline != null ? DeckCell.at(client.level, outline.pos()) : null;
            return cell != null ? cell.spot() : null;
        });
    }

    // The same ghast in the dark, without and then with lights on its deck.
    private static void lightAtNight(ClientGameTestContext context, TestServerContext server) {
        for (DeckSpot spot : DeckSpot.values()) {
            put(server, spot, Blocks.AIR.defaultBlockState());
        }
        server.runCommand("time set midnight");
        // The platforms of the earlier steps would hide the ghast's face.
        server.runOnServer(mc -> BlockPos.betweenClosedStream(ghast(mc).getBoundingBox().inflate(6.0, 4.0, 6.0))
                .filter(pos -> mc.overworld().getBlockState(pos).is(Blocks.STONE))
                .forEach(pos -> mc.overworld().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState())));
        standAt(context, server, new Vec3(0.0, 6.0, 8.5), 180.0F);
        context.getInput().lookAt(180.0F, 25.0F);
        context.waitTicks(20);
        context.takeScreenshot(TestScreenshotOptions.of("deck_night_dark"));
        put(server, DeckSpot.FRONT_LEFT, Blocks.LANTERN.defaultBlockState());
        put(server, DeckSpot.FRONT_RIGHT, Blocks.GLOWSTONE.defaultBlockState());
        put(server, DeckSpot.LEFT, Blocks.CAMPFIRE.defaultBlockState());
        put(server, DeckSpot.BACK, Blocks.ENCHANTING_TABLE.defaultBlockState());
        put(server, DeckSpot.BACK_LEFT, Blocks.OAK_STAIRS.defaultBlockState());
        put(server, DeckSpot.BACK_RIGHT, Blocks.GRASS_BLOCK.defaultBlockState());
        put(server, DeckSpot.RIGHT, Blocks.BREWING_STAND.defaultBlockState());
        context.waitTicks(40);
        context.takeScreenshot(TestScreenshotOptions.of("deck_night_lit"));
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

    private static boolean deckHas(TestServerContext server, DeckSpot spot, Block block, Direction facing) {
        return server.computeOnServer(mc -> {
            DeckFixture fixture = GhastDeck.deck(ghast(mc)).get(spot);
            return fixture != null && fixture.state().is(block)
                    && fixture.state().getValue(BlockStateProperties.HORIZONTAL_FACING) == facing;
        });
    }

    private static void put(TestServerContext server, DeckSpot spot, BlockState state) {
        server.runOnServer(mc -> mc.overworld().setBlockAndUpdate(new DeckCell(ghast(mc), spot).anchor(), state));
    }

    private static @Nullable DeckBlock clientBlock(Minecraft client, DeckSpot spot) {
        if (client.level != null) {
            for (HappyGhast ghast : client.level.getEntities(EntityTypes.HAPPY_GHAST,
                    new AABB(BlockPos.ZERO).inflate(1000.0), ghast -> true)) {
                return DeckBlocks.of(ghast).get(spot);
            }
        }
        return null;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
