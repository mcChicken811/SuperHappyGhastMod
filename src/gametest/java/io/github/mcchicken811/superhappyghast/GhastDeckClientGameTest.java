package io.github.mcchicken811.superhappyghast;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.mcchicken811.superhappyghast.client.DeckMusic;
import io.github.mcchicken811.superhappyghast.deck.DeckBlock;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckGrid;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import io.github.mcchicken811.superhappyghast.deck.GhastDeck;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.FurnaceScreen;
import net.minecraft.client.gui.screens.inventory.SignEditScreen;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.client.resources.sounds.SoundInstance;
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
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.entity.LidBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/** Building on a Happy Ghast with real keys and clicks, and how it looks. */
public class GhastDeckClientGameTest implements FabricClientGameTest {
    private static final BlockPos FRONT_LEFT = new BlockPos(1, 0, 1);
    private static final BlockPos FRONT_RIGHT = new BlockPos(-2, 0, 1);

    @Override
    public void runTest(ClientGameTestContext context) {
        try (var ownView = ClientOptions.ownView(); var world = context.worldBuilder().create()) {
            var connection = world.getConnection();
            connection.waitForChunksDownload();
            var server = world.getServer();
            server.runCommand("time set noon");
            server.runCommand("gamemode survival @p");
            server.runCommand("gamerule minecraft:show_advancement_messages false");
            // A harnessed ghast facing the player, its face 2 blocks away.
            server.runCommand("execute at @p run summon minecraft:happy_ghast ~ ~ ~-4 "
                    + "{NoAI:1b,Rotation:[0f,0f],equipment:{body:{id:\"minecraft:white_harness\",count:1}}}");
            context.waitTicks(10);
            topFace(context, server, connection);
            harnessedSides(context, server, connection);
            house(context, server, connection);
            workingBlocks(context, server, connection);
            machines(context, server, connection);
            turned(context, server, connection);
            fromTheSeats(context, server, connection);
            lightAtNight(context, server);
        }
    }

    // The ghast's top is outlined and clicked like the ground, but only with a block in hand.
    private static void topFace(ClientGameTestContext context, TestServerContext server,
            TestServerConnection connection) {
        give(context, server, "oak_planks", "obsidian", "chest");
        // Its face takes no block from the ground, and holding one doesn't board.
        select(context, 0);
        aim(context, server, connection, new Vec3(0.5, 2.5, 2.0));
        check(outlined(context) == null, "The ghast's face should not be outlined");
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(5);
        check(blockCount(server) == 0 && !isPassenger(context), "Clicking the face with a block should do nothing");

        standAt(context, server, new Vec3(0.0, DeckGrid.TOP, 3.4), 180.0F);
        aim(context, server, connection, new Vec3(0.5, DeckGrid.TOP, 0.5));
        check(Objects.equals(outlined(context), new BlockPos(0, -1, 0)), "The aimed square of the top should be outlined, not "
                + outlined(context));
        context.waitTicks(40);
        context.takeScreenshot(TestScreenshotOptions.of("deck_top_outline"));
        // Attacking there with a block in hand hits the ghast.
        aim(context, server, connection, new Vec3(0.5, DeckGrid.TOP, 1.5));
        float health = server.computeOnServer(mc -> ghast(mc).getHealth());
        context.getInput().pressKey(options -> options.keyAttack);
        context.waitTicks(5);
        check(server.computeOnServer(mc -> ghast(mc).getHealth()) < health, "Attacking the top should hit the ghast");
        // Without a block in hand there is nothing to outline.
        select(context, 5);
        context.waitTicks(2);
        check(outlined(context) == null, "An empty hand should not outline the top");

        place(context, server, connection, 0, new Vec3(0.5, DeckGrid.TOP, 0.5));
        check(has(server, new BlockPos(0, 0, 0), Blocks.OAK_PLANKS), "Planks should stand on the aimed square");
        place(context, server, connection, 0, new Vec3(0.5, DeckGrid.TOP + 0.5, 1.0));
        check(has(server, new BlockPos(0, 0, 1), Blocks.OAK_PLANKS), "Planks should go against the side of others");
        aim(context, server, connection, new Vec3(0.5, DeckGrid.TOP + 1.0, 1.5));
        check(Objects.equals(outlined(context), new BlockPos(0, 0, 1)), "A block on the ghast should be outlined");
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(5);
        check(has(server, new BlockPos(0, 1, 1), Blocks.OAK_PLANKS), "Planks should stack");

        place(context, server, connection, 1, new Vec3(-1.5, DeckGrid.TOP, 1.5));
        check(blockCount(server) == 3, "Obsidian should be refused");
        context.takeScreenshot(TestScreenshotOptions.of("deck_hint_heavy"));
        server.runOnServer(mc -> {
            for (int i = 0; i < DeckGrid.LIMIT - 3; i++) {
                mc.overworld().setBlockAndUpdate(new DeckRegion(ghast(mc)).anchor(
                        new BlockPos(i % 4 - 2, i / 8, -2 + i / 4 % 2)), Blocks.OAK_PLANKS.defaultBlockState());
            }
        });
        context.waitTicks(5);
        place(context, server, connection, 0, new Vec3(-1.5, DeckGrid.TOP, 1.5));
        check(blockCount(server) == DeckGrid.LIMIT, "The 51st block should be refused, but there are "
                + blockCount(server));
        context.takeScreenshot(TestScreenshotOptions.of("deck_hint_full"));
        clear(server);
    }

    // Where the harness covers the left, right and back, the sides are outlined and clicked like the top.
    private static void harnessedSides(ClientGameTestContext context, TestServerContext server,
            TestServerConnection connection) {
        give(context, server, "oak_planks", "torch");
        // Clear of the cells beside the body, since standAt rounds to the world's blocks.
        List<Vec3> places = List.of(new Vec3(4.2, 2.0, 0.0), new Vec3(0.0, 2.0, -4.2), new Vec3(-4.2, 2.0, 0.0));
        standAt(context, server, places.get(0), 90.0F);
        select(context, 0);
        aim(context, server, connection, new Vec3(2.0, 3.5, 0.5));
        check(Objects.equals(outlined(context), new BlockPos(1, -1, 0)), "The aimed square of the harness should be "
                + "outlined, not " + outlined(context));
        context.waitTicks(20);
        context.takeScreenshot(TestScreenshotOptions.of("deck_side_outline"));
        aim(context, server, connection, new Vec3(2.0, 2.5, -0.5));
        check(Objects.equals(outlined(context), new BlockPos(1, -2, -1)), "The harness's lower row should be "
                + "outlined, not " + outlined(context));
        aim(context, server, connection, new Vec3(2.0, 1.5, -1.5));
        check(outlined(context) == null, "Below the harness, nothing should be outlined");

        place(context, server, connection, 0, new Vec3(2.0, 3.5, 0.5));
        check(has(server, new BlockPos(2, -1, 0), Blocks.OAK_PLANKS), "Planks should go against the left side");
        place(context, server, connection, 1, new Vec3(2.0, 2.5, -0.5));
        check(has(server, new BlockPos(2, -2, -1), Blocks.WALL_TORCH), "A torch should hang on the left side");
        place(context, server, connection, 0, new Vec3(2.0, 1.5, -1.5));
        check(blockCount(server) == 2, "Nothing should go below the harness, but there are " + blockCount(server));

        standAt(context, server, places.get(1), 0.0F);
        place(context, server, connection, 0, new Vec3(0.5, 3.5, -2.0));
        check(has(server, new BlockPos(0, -1, -3), Blocks.OAK_PLANKS), "Planks should go against the back");
        standAt(context, server, places.get(2), -90.0F);
        place(context, server, connection, 0, new Vec3(-2.0, 2.5, 0.5));
        check(has(server, new BlockPos(-3, -2, 0), Blocks.OAK_PLANKS), "Planks should go against the right side");
        context.takeScreenshot(TestScreenshotOptions.of("deck_sides_built"));

        clear(server);
        server.runOnServer(mc -> places.forEach(local -> mc.overworld().setBlockAndUpdate(
                BlockPos.containing(GhastFrame.toWorld(ghast(mc), local)).below(), Blocks.AIR.defaultBlockState())));
    }

    // A small house with a double chest, a door and stairs placed by clicks.
    private static void house(ClientGameTestContext context, TestServerContext server,
            TestServerConnection connection) {
        give(context, server, "oak_door", "oak_stairs", "chest");
        standAt(context, server, new Vec3(3.4, DeckGrid.TOP, 0.0), 90.0F);
        place(context, server, connection, 2, new Vec3(1.5, DeckGrid.TOP, 0.5));
        place(context, server, connection, 2, new Vec3(1.5, DeckGrid.TOP, -0.5));
        standAt(context, server, new Vec3(0.0, DeckGrid.TOP, 3.4), 180.0F);
        place(context, server, connection, 0, new Vec3(-0.5, DeckGrid.TOP, 0.5));
        place(context, server, connection, 1, new Vec3(-0.5, DeckGrid.TOP, 1.5));
        check(has(server, new BlockPos(-1, 0, 0), Blocks.OAK_DOOR) && has(server, new BlockPos(-1, 1, 0), Blocks.OAK_DOOR),
                "The door should stand whole: " + contents(server));
        check(has(server, new BlockPos(-1, 0, 1), Blocks.OAK_STAIRS), "The stairs should stand before the door");
        server.runOnServer(mc -> {
            for (int y = 0; y < 2; y++) {
                for (int x = -2; x <= 1; x++) {
                    set(mc, new BlockPos(x, y, -2), x == 0 && y == 1 ? Blocks.GLASS : Blocks.OAK_PLANKS);
                }
                set(mc, new BlockPos(-2, y, -1), Blocks.OAK_PLANKS);
                set(mc, new BlockPos(-2, y, 0), Blocks.OAK_LOG);
                set(mc, new BlockPos(0, y, 0), y == 1 ? Blocks.GLASS : Blocks.OAK_PLANKS);
            }
            for (int x = -2; x <= 1; x++) {
                for (int z = -2; z <= 0; z++) {
                    set(mc, new BlockPos(x, 2, z), Blocks.SPRUCE_SLAB);
                }
            }
            set(mc, new BlockPos(2, 2, 0), Blocks.SPRUCE_PLANKS);
            mc.overworld().setBlockAndUpdate(new DeckRegion(ghast(mc)).anchor(new BlockPos(2, 1, 0)),
                    Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        });
        context.waitTicks(10);
        context.takeScreenshot(TestScreenshotOptions.of("deck_house_level"));
        standAt(context, server, new Vec3(3.0, 7.0, 6.5), 155.0F);
        context.getInput().lookAt(155.0F, 25.0F);
        context.waitTicks(10);
        context.takeScreenshot(TestScreenshotOptions.of("deck_house"));
        standAt(context, server, new Vec3(5.0, DeckGrid.TOP, 0.0), 90.0F);
        aim(context, server, connection, new Vec3(1.9, DeckGrid.TOP + 0.5, 0.0));
        context.getInput().pressKey(options -> options.keyUse);
        context.waitFor(client -> client.player != null && client.player.containerMenu instanceof ChestMenu menu
                && menu.getRowCount() == 6);
        context.waitTicks(8);
        context.takeScreenshot(TestScreenshotOptions.of("deck_double_chest_open"));
        check(context.computeOnClient(client -> clientBlock(client, new BlockPos(1, 0, 0)) instanceof DeckBlock chest
                && chest.entity() instanceof LidBlockEntity lid && lid.getOpenNess(1.0F) > 0.0F),
                "The chest's lid should open");
        context.getInput().pressKey(options -> options.keyInventory);
        context.waitFor(client -> client.gui.screen() == null);
        // Open the door with a click.
        standAt(context, server, new Vec3(0.0, DeckGrid.TOP, 3.4), 180.0F);
        select(context, 5);
        aim(context, server, connection, new Vec3(-0.5, DeckGrid.TOP + 1.5, 0.2));
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(5);
        check(server.computeOnServer(mc -> DeckBlocks.of(ghast(mc)).stateAt(new BlockPos(-1, 0, 0))
                .getValue(BlockStateProperties.OPEN)), "The door should open");
        context.takeScreenshot(TestScreenshotOptions.of("deck_house_door_open"));
        clear(server);
    }

    // Real clicks on a furnace, a sign and a plain block, from a platform level with the top.
    private static void workingBlocks(ClientGameTestContext context, TestServerContext server,
            TestServerConnection connection) {
        select(context, 5);
        put(server, FRONT_LEFT, Blocks.FURNACE.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        put(server, FRONT_RIGHT, Blocks.OAK_SIGN.defaultBlockState()
                .setValue(BlockStateProperties.ROTATION_16, 0));
        server.runOnServer(mc -> {
            if (DeckBlocks.of(ghast(mc)).get(FRONT_LEFT) instanceof DeckBlock block
                    && block.entity() instanceof Container furnace) {
                furnace.setItem(0, new ItemStack(Items.RAW_GOLD, 3));
                furnace.setItem(1, new ItemStack(Items.COAL));
            }
        });
        context.waitFor(client -> clientBlock(client, FRONT_LEFT) instanceof DeckBlock furnace
                && furnace.state().getValue(BlockStateProperties.LIT));
        aim(context, server, connection, new Vec3(1.5, DeckGrid.TOP + 0.5, 2.0));
        context.waitTicks(2);
        context.takeScreenshot(TestScreenshotOptions.of("deck_furnace_outlined"));
        context.getInput().pressKey(options -> options.keyUse);
        context.waitFor(client -> client.gui.screen() instanceof FurnaceScreen);
        context.waitTicks(10);
        context.takeScreenshot(TestScreenshotOptions.of("deck_furnace_open"));
        context.getInput().pressKey(options -> options.keyInventory);
        context.waitFor(client -> client.gui.screen() == null);

        // Write on a sign. Its text reaches the server and comes back to be drawn.
        aim(context, server, connection, new Vec3(-1.5, DeckGrid.TOP + 0.8, 1.5));
        context.getInput().pressKey(options -> options.keyUse);
        context.waitFor(client -> client.gui.screen() instanceof SignEditScreen);
        context.getInput().typeChars("Ghast");
        context.waitTicks(2);
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitFor(client -> client.level != null
                && clientBlock(client, FRONT_RIGHT) instanceof DeckBlock block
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
        put(server, new BlockPos(0, 0, -2), Blocks.JUKEBOX.defaultBlockState());
        server.runOnServer(mc -> {
            if (DeckBlocks.of(ghast(mc)).get(new BlockPos(0, 0, -2)) instanceof DeckBlock block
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
        put(server, new BlockPos(0, 0, -2), Blocks.AIR.defaultBlockState());

        // Break the sign with the attack key, as in the world.
        context.getInput().holdKeyFor(options -> options.keyAttack, 60);
        check(server.computeOnServer(mc -> DeckBlocks.of(ghast(mc)).get(FRONT_RIGHT) == null),
                "Holding attack should break the sign");
        context.waitFor(client -> clientBlock(client, FRONT_RIGHT) == null);

        put(server, FRONT_RIGHT, Blocks.OAK_PLANKS.defaultBlockState());
        context.waitTicks(5);
        aim(context, server, connection, new Vec3(-1.5, DeckGrid.TOP + 0.5, 2.0));
        context.getInput().holdKey(options -> options.keyAttack);
        context.waitTicks(30);
        context.takeScreenshot(TestScreenshotOptions.of("deck_breaking"));
        context.getInput().releaseKey(options -> options.keyAttack);

        // A plain block is in the way of a click, like one in the world: the player doesn't board.
        put(server, FRONT_RIGHT, Blocks.DIAMOND_BLOCK.defaultBlockState());
        context.waitTicks(5);
        aim(context, server, connection, new Vec3(-1.5, DeckGrid.TOP + 0.5, 2.0));
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(5);
        check(context.computeOnClient(client -> client.player != null && !client.player.isPassenger()),
                "Clicking a plain block should not board");
    }

    // A lever lights a lamp and moves a piston, and a tower is drawn when the ghast itself is out of view.
    private static void machines(ClientGameTestContext context, TestServerContext server,
            TestServerConnection connection) {
        clear(server);
        put(server, new BlockPos(0, 0, 1), Blocks.LEVER.defaultBlockState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        put(server, new BlockPos(1, 0, 1), Blocks.REDSTONE_LAMP.defaultBlockState());
        put(server, new BlockPos(-1, 0, 1), Blocks.STICKY_PISTON.defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.UP));
        put(server, new BlockPos(-1, 1, 1), Blocks.DIAMOND_BLOCK.defaultBlockState());
        standAt(context, server, new Vec3(0.0, DeckGrid.TOP, 3.4), 180.0F);
        select(context, 5);
        aim(context, server, connection, new Vec3(0.5, DeckGrid.TOP + 0.2, 1.5));
        context.getInput().pressKey(options -> options.keyUse);
        context.waitFor(client -> clientBlock(client, new BlockPos(-1, 2, 1)) instanceof DeckBlock diamond
                && diamond.state().is(Blocks.DIAMOND_BLOCK)
                && clientBlock(client, new BlockPos(1, 0, 1)) instanceof DeckBlock lamp
                && lamp.state().getValue(BlockStateProperties.LIT));
        context.getInput().lookAt(180.0F, 5.0F);
        context.waitTicks(3);
        context.takeScreenshot(TestScreenshotOptions.of("deck_machines"));
        context.waitTicks(20);
        check(has(server, new BlockPos(-1, 2, 1), Blocks.DIAMOND_BLOCK)
                && context.computeOnClient(client -> clientBlock(client, new BlockPos(-1, 2, 1)) != null),
                "The piston should stay out on both sides");
        clear(server);
        for (int y = 0; y < 20; y++) {
            put(server, new BlockPos(0, y, 0), Blocks.BRICKS.defaultBlockState());
        }
        standAt(context, server, new Vec3(0.0, 15.0, 8.0), 180.0F);
        context.getInput().lookAt(180.0F, -10.0F);
        context.waitTicks(10);
        context.takeScreenshot(TestScreenshotOptions.of("deck_tower"));
    }

    // On a ghast that faces another way, the outline, the blocks and their facing turn with it.
    private static void turned(ClientGameTestContext context, TestServerContext server,
            TestServerConnection connection) {
        clear(server);
        server.runOnServer(mc -> {
            ghast(mc).setYRot(37.0F);
            ghast(mc).yBodyRot = 37.0F;
            ghast(mc).yHeadRot = 37.0F;
        });
        give(context, server, "oak_planks", "furnace");
        standAt(context, server, new Vec3(0.0, DeckGrid.TOP, 4.2), 0.0F);
        // The client's ghast turns its body over some ticks. EntityCulling stops ghasts that are out of view.
        aim(context, server, connection, new Vec3(0.0, DeckGrid.TOP, 0.0));
        context.waitFor(client -> client.level != null && client.level.getEntities(EntityTypes.HAPPY_GHAST,
                new AABB(BlockPos.ZERO).inflate(1000.0), ghast ->
                        Math.abs(Mth.wrapDegrees(ghast.yBodyRot - 37.0F)) < 0.5F).size() == 1);
        place(context, server, connection, 1, new Vec3(0.5, DeckGrid.TOP, 1.5));
        check(server.computeOnServer(mc -> {
            BlockState furnace = DeckBlocks.of(ghast(mc)).stateAt(new BlockPos(0, 0, 1));
            return furnace.is(Blocks.FURNACE)
                    && furnace.getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.SOUTH;
        }), "The furnace should stand where it was aimed, facing the player: " + contents(server));
        select(context, 0);
        aim(context, server, connection, new Vec3(-0.5, DeckGrid.TOP, 1.2));
        check(Objects.equals(outlined(context), new BlockPos(-1, -1, 1)), "The turned top should be outlined, not "
                + outlined(context));
        context.waitTicks(5);
        context.takeScreenshot(TestScreenshotOptions.of("deck_turned"));
    }

    // Boards with an empty hand, then builds and mines from two seats.
    private static void fromTheSeats(ClientGameTestContext context, TestServerContext server,
            TestServerConnection connection) {
        clear(server);
        give(context, server, "glass", "chest");
        standAt(context, server, new Vec3(0.0, 0.0, 4.0), 0.0F);
        select(context, 0);
        aim(context, server, connection, new Vec3(0.0, 2.0, 2.0));
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(5);
        check(!isPassenger(context), "A block in hand should not board");
        select(context, 5);
        context.getInput().pressKey(options -> options.keyUse);
        context.waitFor(client -> client.player != null && client.player.isPassenger());
        context.waitTicks(10);
        // The ghast turns to where its pilot looks, so a pilot has to click right after looking.
        select(context, 1);
        look(context, server, connection, new Vec3(1.5, DeckGrid.TOP, 0.5));
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(5);
        check(blockCount(server) == 1, "The pilot should place a chest: " + contents(server));
        look(context, server, connection, new Vec3(0.5, DeckGrid.TOP, 1.95));
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(5);
        check(blockCount(server) == 1, "Nothing goes on the pilot's own seat: " + contents(server));
        server.runOnServer(mc -> connection.getServerPlayer().stopRiding());
        context.waitTicks(10);

        // The other riders can look around.
        clear(server);
        standAt(context, server, new Vec3(-4.0, 0.0, 0.0), 0.0F);
        select(context, 5);
        aim(context, server, connection, new Vec3(-2.0, 2.0, 0.0));
        context.getInput().pressKey(options -> options.keyUse);
        context.waitFor(client -> client.player != null && client.player.isPassenger());
        context.waitTicks(10);
        place(context, server, connection, 1, new Vec3(0.5, DeckGrid.TOP, 0.5));
        check(has(server, new BlockPos(0, 0, 0), Blocks.CHEST), "A passenger should place a chest: " + contents(server));
        place(context, server, connection, 0, new Vec3(0.5, DeckGrid.TOP, -0.5));
        check(has(server, new BlockPos(0, 0, -1), Blocks.GLASS), "A passenger should place glass: "
                + contents(server));
        aim(context, server, connection, new Vec3(0.3, DeckGrid.TOP + 0.8, 0.5));
        context.waitTicks(5);
        context.takeScreenshot(TestScreenshotOptions.of("deck_from_seat"));
        context.getInput().pressKey(options -> options.keyUse);
        context.waitFor(client -> client.player != null && client.player.containerMenu instanceof ChestMenu);
        context.getInput().pressKey(options -> options.keyInventory);
        context.waitFor(client -> client.gui.screen() == null);
        aim(context, server, connection, new Vec3(0.1, DeckGrid.TOP + 0.5, -0.5));
        // Riders mine five times slower, as in vanilla, because they don't stand on the ground.
        context.getInput().holdKeyFor(options -> options.keyAttack, 80);
        check(blockCount(server) == 1, "A passenger should mine the glass: " + contents(server));
        server.runOnServer(mc -> connection.getServerPlayer().stopRiding());
        context.waitTicks(10);
    }

    // The same ghast in the dark, without and then with lights on its deck.
    private static void lightAtNight(ClientGameTestContext context, TestServerContext server) {
        clear(server);
        // Its pilot turned it.
        server.runOnServer(mc -> {
            ghast(mc).setYRot(0.0F);
            ghast(mc).yBodyRot = 0.0F;
            ghast(mc).yHeadRot = 0.0F;
        });
        context.waitTicks(60);
        server.runCommand("time set midnight");
        // The platforms of the earlier steps would hide the ghast's face.
        server.runOnServer(mc -> BlockPos.betweenClosedStream(ghast(mc).getBoundingBox().inflate(6.0, 4.0, 6.0))
                .filter(pos -> mc.overworld().getBlockState(pos).is(Blocks.STONE))
                .forEach(pos -> mc.overworld().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState())));
        standAt(context, server, new Vec3(0.0, 6.0, 8.5), 180.0F);
        context.getInput().lookAt(180.0F, 25.0F);
        context.waitTicks(20);
        context.takeScreenshot(TestScreenshotOptions.of("deck_night_dark"));
        put(server, FRONT_LEFT, Blocks.LANTERN.defaultBlockState());
        put(server, FRONT_RIGHT, Blocks.GLOWSTONE.defaultBlockState());
        put(server, new BlockPos(1, 0, 0), Blocks.CAMPFIRE.defaultBlockState());
        put(server, new BlockPos(0, 0, -2), Blocks.ENCHANTING_TABLE.defaultBlockState());
        put(server, new BlockPos(1, 0, -2), Blocks.OAK_STAIRS.defaultBlockState());
        put(server, new BlockPos(-2, 0, -2), Blocks.GRASS_BLOCK.defaultBlockState());
        put(server, new BlockPos(-2, 0, 0), Blocks.BREWING_STAND.defaultBlockState());
        context.waitTicks(40);
        context.takeScreenshot(TestScreenshotOptions.of("deck_night_lit"));
    }

    private static HappyGhast ghast(MinecraftServer server) {
        for (HappyGhast ghast : server.overworld().getEntities(EntityTypes.HAPPY_GHAST, ghast -> true)) {
            return ghast;
        }
        throw new AssertionError("No ghast");
    }

    private static void set(MinecraftServer server, BlockPos cell, Block block) {
        server.overworld().setBlockAndUpdate(new DeckRegion(ghast(server)).anchor(cell), block.defaultBlockState());
    }

    private static void clear(TestServerContext server) {
        server.runOnServer(mc -> {
            for (DeckBlock block : List.copyOf(DeckBlocks.of(ghast(mc)).all())) {
                mc.overworld().setBlock(block.anchor(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS
                        | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
            }
        });
    }

    // Empties the inventory and puts a stack of each item in the hotbar, from the left.
    private static void give(ClientGameTestContext context, TestServerContext server, String... items) {
        server.runCommand("clear @p");
        for (String item : items) {
            server.runCommand("give @p minecraft:" + item + " 16");
        }
        context.waitTicks(5);
    }

    private static void select(ClientGameTestContext context, int hotbar) {
        context.getInput().pressKey(options -> options.keyHotbarSlots[hotbar]);
        context.waitTicks(2);
    }

    private static String contents(TestServerContext server) {
        return server.computeOnServer(mc -> GhastDeck.deck(ghast(mc)).fixtures().toString());
    }

    private static int blockCount(TestServerContext server) {
        return server.computeOnServer(mc -> DeckBlocks.of(ghast(mc)).count());
    }

    private static boolean has(TestServerContext server, BlockPos cell, Block block) {
        return server.computeOnServer(mc -> DeckBlocks.of(ghast(mc)).stateAt(cell).is(block));
    }

    private static boolean isPassenger(ClientGameTestContext context) {
        return context.computeOnClient(client -> client.player != null && client.player.isPassenger());
    }

    // The outlined cell of the ghast, or null if nothing on it is outlined.
    private static @Nullable BlockPos outlined(ClientGameTestContext context) {
        return context.computeOnClient(client -> {
            BlockOutlineRenderState outline =
                    client.gameRenderer.gameRenderState().levelRenderState.blockOutlineRenderState;
            DeckRegion region = client.level != null && outline != null
                    ? DeckRegion.at(client.level, outline.pos()) : null;
            return region != null && outline != null ? region.cell(outline.pos()) : null;
        });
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
        look(context, server, connection, local);
        context.waitTicks(3);
    }

    // Looks at a point in the ghast's frame at once.
    private static void look(ClientGameTestContext context, TestServerContext server, TestServerConnection connection,
            Vec3 local) {
        float[] rotation = server.computeOnServer(mc -> {
            ServerPlayer player = connection.getServerPlayer();
            Vec3 toTarget = GhastFrame.toWorld(ghast(mc), local).subtract(player.getEyePosition());
            float yaw = (float) Math.toDegrees(Mth.atan2(toTarget.z, toTarget.x)) - 90.0F;
            float pitch = (float) -Math.toDegrees(Mth.atan2(toTarget.y, toTarget.horizontalDistance()));
            return new float[] {yaw, pitch};
        });
        context.getInput().lookAt(rotation[0], rotation[1]);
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

    private static void put(TestServerContext server, BlockPos cell, BlockState state) {
        server.runOnServer(mc -> mc.overworld().setBlockAndUpdate(new DeckRegion(ghast(mc)).anchor(cell), state));
    }

    private static @Nullable DeckBlock clientBlock(Minecraft client, BlockPos cell) {
        if (client.level != null) {
            for (HappyGhast ghast : client.level.getEntities(EntityTypes.HAPPY_GHAST,
                    new AABB(BlockPos.ZERO).inflate(1000.0), ghast -> true)) {
                return DeckBlocks.of(ghast).get(cell);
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
