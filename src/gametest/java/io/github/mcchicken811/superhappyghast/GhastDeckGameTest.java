package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.deck.Deck;
import io.github.mcchicken811.superhappyghast.deck.DeckBlock;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckGrid;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import io.github.mcchicken811.superhappyghast.deck.GhastDeck;
import io.github.mcchicken811.superhappyghast.seat.GhastSeats;
import io.github.mcchicken811.superhappyghast.seat.SeatChoice;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Building on a Happy Ghast, with the server's own click, placing, mining and menu code. */
public final class GhastDeckGameTest {
    private static final BlockPos FRONT_LEFT = new BlockPos(1, 0, 1);
    private static final BlockPos FRONT_RIGHT = new BlockPos(-2, 0, 1);
    private static final BlockPos BACK_RIGHT = new BlockPos(-2, 0, -2);
    private static final BlockPos INNER = new BlockPos(0, 0, 0);

    private static HappyGhast ghast(GameTestHelper test, boolean harnessed) {
        HappyGhast ghast = test.spawnWithNoFreeWill(EntityTypes.HAPPY_GHAST, 3, 1, 2);
        ghast.setYRot(0.0F);
        ghast.yBodyRot = 0.0F;
        if (harnessed) {
            ghast.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.HARNESS.white()));
        }
        return ghast;
    }

    private static BlockPos anchor(HappyGhast ghast, BlockPos cell) {
        return new DeckRegion(ghast).anchor(cell);
    }

    private static DeckBlock block(GameTestHelper test, HappyGhast ghast, BlockPos cell) {
        DeckBlock block = DeckBlocks.of(ghast).get(cell);
        if (block == null) {
            throw test.assertionException("Nothing stands at " + cell);
        }
        return block;
    }

    private static void put(GameTestHelper test, HappyGhast ghast, BlockPos cell, BlockState state) {
        test.assertTrue(test.getLevel().setBlockAndUpdate(anchor(ghast, cell), state),
                "Could not put " + state + " at " + cell);
    }

    private static void put(GameTestHelper test, HappyGhast ghast, BlockPos cell, Block block) {
        put(test, ghast, cell, block.defaultBlockState());
    }

    private static Container container(GameTestHelper test, HappyGhast ghast, BlockPos cell) {
        if (block(test, ghast, cell).entity() instanceof Container container) {
            return container;
        }
        throw test.assertionException("No container at " + cell);
    }

    /** Runs a check with a player who is really on the server, level with the ghast's top, in front and facing it. */
    private static void withServerPlayer(GameTestHelper test, HappyGhast ghast, Consumer<ServerPlayer> check) {
        ServerPlayer player = test.makeMockServerPlayerInLevel();
        try {
            Vec3 front = GhastFrame.toWorld(ghast, new Vec3(0.0, 4.0, 4.0));
            player.snapTo(front.x, front.y, front.z, 180.0F, 0.0F);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setGameMode(GameType.SURVIVAL);
            check.accept(player);
        } finally {
            player.closeContainer();
            test.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    /** Clicks a face of a cell's block, or of the ghast's body, as the server handles a click from the client. */
    private static InteractionResult click(ServerPlayer player, HappyGhast ghast, BlockPos cell, Direction face) {
        BlockPos anchor = anchor(ghast, cell);
        Vec3 at = Vec3.atCenterOf(anchor).add(Vec3.atLowerCornerOf(face.getUnitVec3i()).scale(0.5));
        return player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(at, face, anchor, false));
    }

    private static InteractionResult use(ServerPlayer player, HappyGhast ghast, BlockPos cell) {
        return click(player, ghast, cell, Direction.SOUTH);
    }

    /** Clicks the ghast's top under a cell of the first layer, holding four of an item. */
    private static InteractionResult place(ServerPlayer player, HappyGhast ghast, Item item, BlockPos cell) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 4));
        return click(player, ghast, cell.below(), Direction.UP);
    }

    private static int dropped(GameTestHelper test, Item item) {
        return test.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem)
                .filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    @GameTest
    public void blocksGoOnTheAimedSquareAndOnEachOther(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        withServerPlayer(test, ghast, player -> {
            test.assertTrue(place(player, ghast, Items.CHEST, FRONT_LEFT).consumesAction(), "Placing failed");
            BlockState chest = block(test, ghast, FRONT_LEFT).state();
            test.assertTrue(chest.is(Blocks.CHEST) && chest.getValue(BlockStateProperties.HORIZONTAL_FACING)
                    == Direction.SOUTH, "The chest should face the player in front, but is " + chest);
            test.assertTrue(player.getMainHandItem().getCount() == 3, "Placing should use one chest");
            test.assertTrue(GhastDeck.deck(ghast).get(FRONT_LEFT) != null, "The chest should be synced");

            // On top of a block, against its side past the ghast's edge, and down from there.
            place(player, ghast, Items.STONE, INNER);
            click(player, ghast, INNER, Direction.UP);
            test.assertTrue(block(test, ghast, INNER.above()).state().is(Blocks.STONE), "Stone should stack");
            place(player, ghast, Items.STONE, FRONT_RIGHT);
            click(player, ghast, FRONT_RIGHT, Direction.WEST);
            click(player, ghast, FRONT_RIGHT.west(), Direction.DOWN);
            test.assertTrue(DeckBlocks.of(ghast).get(new BlockPos(-3, -1, 1)) != null,
                    "Blocks should hang beside the ghast");
            test.assertTrue(player.getMainHandItem().getCount() == 1, "Three stones should be used");

            // Below the harness, the body's sides take nothing.
            test.assertFalse(click(player, ghast, new BlockPos(1, -3, 0), Direction.EAST).consumesAction(),
                    "The sides take blocks only where the harness covers them");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SHOVEL));
            test.assertFalse(click(player, ghast, BACK_RIGHT.below(), Direction.UP).consumesAction(),
                    "The body isn't ground to dig");
            player.gameMode.destroyBlock(anchor(ghast, BACK_RIGHT.below()));
            test.assertTrue(dropped(test, Items.DIRT) == 0, "The body can't be mined");
            test.assertTrue(DeckBlocks.of(ghast).count() == 6, "Expected six blocks");
        });
        test.succeed();
    }

    /** Where a ray from a point beside the ghast, in its frame, meets something to build against. */
    private static @Nullable BlockHitResult aim(HappyGhast ghast, Vec3 from, Vec3 to, boolean building) {
        return GhastDeck.clip(ghast, GhastFrame.toWorld(ghast, from), GhastFrame.toWorld(ghast, to), ghast.position(),
                GhastFrame.rotation(ghast), CollisionContext.empty(), building);
    }

    private static void assertAims(GameTestHelper test, HappyGhast ghast, Vec3 from, Vec3 to, BlockPos cell,
            Direction face, String what) {
        BlockHitResult hit = aim(ghast, from, to, true);
        test.assertTrue(hit != null && hit.getBlockPos().equals(anchor(ghast, cell)) && hit.getDirection() == face,
                what + " should aim at " + face + " of " + cell + ", not "
                        + (hit == null ? "nothing" : hit.getDirection() + " of " + hit.getBlockPos()));
    }

    @GameTest
    public void theHarnessedSidesAndBackTakeBlocks(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);

        // The crosshair finds the top, and the left, right and back as far down as the harness covers them.
        assertAims(test, ghast, new Vec3(0.5, 8.0, 0.5), new Vec3(0.5, -2.0, 0.5), new BlockPos(0, -1, 0),
                Direction.UP, "From above, the top");
        assertAims(test, ghast, new Vec3(6.0, 3.5, -0.5), new Vec3(-6.0, 3.5, -0.5), new BlockPos(1, -1, -1),
                Direction.EAST, "From the left, the harness");
        assertAims(test, ghast, new Vec3(-6.0, 2.5, 0.5), new Vec3(6.0, 2.5, 0.5), new BlockPos(-2, -2, 0),
                Direction.WEST, "From the right, the harness's lower row");
        assertAims(test, ghast, new Vec3(0.5, 2.5, -6.0), new Vec3(0.5, 2.5, 6.0), new BlockPos(0, -2, -2),
                Direction.NORTH, "From behind, the harness");
        test.assertTrue(aim(ghast, new Vec3(6.0, 1.5, -0.5), new Vec3(-6.0, 1.5, -0.5), true) == null,
                "Below the harness, the side takes nothing");
        test.assertTrue(aim(ghast, new Vec3(0.5, 3.5, 6.0), new Vec3(0.5, 3.5, -6.0), true) == null,
                "The front, with the mouth, takes nothing");
        test.assertTrue(aim(ghast, new Vec3(6.0, 3.5, -0.5), new Vec3(-6.0, 3.5, -0.5), false) == null,
                "Without a block in hand, the side is only the ghast");

        withServerPlayer(test, ghast, player -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE, 8));
            test.assertTrue(click(player, ghast, new BlockPos(1, -1, 0), Direction.EAST).consumesAction()
                    && block(test, ghast, new BlockPos(2, -1, 0)).state().is(Blocks.STONE),
                    "Stone should go against the left side");
            test.assertTrue(click(player, ghast, new BlockPos(-2, -2, 1), Direction.WEST).consumesAction()
                    && block(test, ghast, new BlockPos(-3, -2, 1)).state().is(Blocks.STONE),
                    "Stone should go against the right side's lower row");
            test.assertTrue(click(player, ghast, new BlockPos(0, -1, -2), Direction.NORTH).consumesAction()
                    && block(test, ghast, new BlockPos(0, -1, -3)).state().is(Blocks.STONE),
                    "Stone should go against the back");
            test.assertFalse(click(player, ghast, new BlockPos(0, -1, 1), Direction.SOUTH).consumesAction(),
                    "The front takes nothing");
            test.assertFalse(click(player, ghast, new BlockPos(1, -3, 0), Direction.EAST).consumesAction(),
                    "Below the harness takes nothing");
            test.assertFalse(click(player, ghast, new BlockPos(0, -4, 0), Direction.DOWN).consumesAction(),
                    "The underside takes nothing");
            test.assertTrue(DeckBlocks.of(ghast).count() == 3 && player.getMainHandItem().getCount() == 5,
                    "Three stones should be used");

            // The body holds what hangs on it, as ground does.
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH));
            click(player, ghast, new BlockPos(1, -2, -1), Direction.EAST);
            BlockState torch = block(test, ghast, new BlockPos(2, -2, -1)).state();
            test.assertTrue(torch.is(Blocks.WALL_TORCH)
                    && torch.getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.EAST,
                    "A torch should hang on the side, but is " + torch);
        });
        test.succeed();
    }

    @GameTest
    public void blocksTurnToThePlayerInTheGhastsFrame(GameTestHelper test) {
        // An empty ghast's body lags its yaw. Here the yaw faces south and the body west (yaw 90).
        HappyGhast ghast = ghast(test, true);
        ghast.yBodyRot = 90.0F;
        Vec3 corner = new DeckRegion(ghast).centre(anchor(ghast, FRONT_LEFT)).subtract(ghast.position());
        // Facing west, the body's front is -x and its left is +z.
        test.assertTrue(corner.distanceTo(new Vec3(-1.5, 4.5, 1.5)) < 1.0E-6, "Front-left should follow the body: "
                + corner);
        withServerPlayer(test, ghast, player -> {
            // East, from in front of the ghast toward its back.
            player.snapTo(player.getX(), player.getY(), player.getZ(), -90.0F, 20.0F);
            place(player, ghast, Items.FURNACE, FRONT_LEFT);
            place(player, ghast, Items.OAK_LOG, INNER);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.PISTON, 4));
            player.snapTo(player.getX(), player.getY(), player.getZ(), 0.0F, 0.0F);
            click(player, ghast, BACK_RIGHT.below(), Direction.UP);
            test.assertTrue(player.getYRot() == 0.0F && player.getXRot() == 0.0F, "The player should still look south");
        });
        test.assertTrue(block(test, ghast, FRONT_LEFT).state().getValue(BlockStateProperties.HORIZONTAL_FACING)
                == Direction.SOUTH, "The furnace should face out of the ghast's face");
        // South is toward the ghast's left, so the piston faces back to its right.
        test.assertTrue(block(test, ghast, BACK_RIGHT).state().getValue(BlockStateProperties.FACING)
                == Direction.WEST, "The piston should face the player, but is "
                + block(test, ghast, BACK_RIGHT).state());
        test.succeed();
    }

    @GameTest
    public void heavyAndForbiddenBlocksAreRefused(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        withServerPlayer(test, ghast, player -> {
            for (Item item : List.of(Items.OBSIDIAN, Items.CRYING_OBSIDIAN, Items.BEDROCK, Items.NETHERITE_BLOCK,
                    Items.RESPAWN_ANCHOR, Items.REINFORCED_DEEPSLATE, Items.HEAVY_CORE, Items.DRAGON_EGG)) {
                test.assertFalse(place(player, ghast, item, INNER).consumesAction(), item + " should be refused");
                test.assertTrue(player.getMainHandItem().getCount() == 4, item + " should not be used up");
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
            click(player, ghast, INNER.below(), Direction.UP);
            test.assertTrue(player.getMainHandItem().is(Items.WATER_BUCKET), "Water should stay in its bucket");
        });
        test.assertTrue(GhastDeck.deck(ghast).fixtures().isEmpty(), "Nothing should be placed");
        test.assertTrue(refusal(ghast, INNER, Blocks.OBSIDIAN).contains("too_heavy"), "Obsidian needs the weight hint");
        test.assertTrue(refusal(ghast, INNER, Blocks.DRAGON_EGG).contains("cannot_place"), "The egg needs a hint");
        test.succeed();
    }

    private static String refusal(HappyGhast ghast, BlockPos cell, Block block) {
        Component refusal = GhastDeck.refusal(ghast, cell, block.defaultBlockState(), Component.literal("It"));
        return refusal != null && refusal.getContents() instanceof TranslatableContents message ? message.getKey() : "";
    }

    @GameTest
    public void aGhastCarriesFiftyBlocks(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        // Three layers of sixteen and one more make 49.
        for (int i = 0; i < 49; i++) {
            put(test, ghast, new BlockPos(i % 4 - 2, i / 16, i / 4 % 4 - 2), Blocks.GLASS);
        }
        withServerPlayer(test, ghast, player -> {
            BlockPos high = new BlockPos(1, 3, 1);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.OAK_DOOR, 2));
            test.assertFalse(click(player, ghast, high.below(), Direction.UP).consumesAction(),
                    "A door is two blocks, and only one fits");
            test.assertTrue(DeckBlocks.of(ghast).get(high) == null, "Half a door should not be placed");
            test.assertTrue(refusal(ghast, high, Blocks.OAK_DOOR).contains("full"), "The limit needs a hint");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CANDLE, 4));
            test.assertTrue(click(player, ghast, high.below(), Direction.UP).consumesAction(), "The 50th should fit");
            test.assertTrue(click(player, ghast, high, Direction.UP).consumesAction(),
                    "A second candle in the same place isn't another block");
            test.assertTrue(block(test, ghast, high).state().getValue(BlockStateProperties.CANDLES) == 2,
                    "Two candles should stand there");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
            test.assertFalse(click(player, ghast, new BlockPos(-2, 2, 1), Direction.UP).consumesAction(),
                    "The 51st should not fit");
        });
        test.assertTrue(DeckBlocks.of(ghast).count() == DeckGrid.LIMIT, "The ghast should be full");
        test.assertFalse(test.getLevel().setBlockAndUpdate(anchor(ghast, new BlockPos(-2, 3, 1)),
                Blocks.STONE.defaultBlockState()), "Nothing else can add a block either");
        test.succeed();
    }

    @GameTest(maxTicks = 400)
    public void everyBlockCanBePlacedTickedSavedAndDropped(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        withServerPlayer(test, ghast, player -> {
            int placed = 0;
            List<Item> refused = new ArrayList<>();
            for (Item item : BuiltInRegistries.ITEM) {
                if (!(item instanceof BlockItem)) {
                    continue;
                }
                if (!place(player, ghast, item, INNER).consumesAction()) {
                    test.assertTrue(GhastDeck.deck(ghast).fixtures().isEmpty(), item + " was refused but left a block");
                    refused.add(item);
                    continue;
                }
                placed++;
                for (int i = 0; i < 3; i++) {
                    GhastDeck.tick(ghast);
                }
                DeckBlock block = block(test, ghast, INNER);
                test.assertFalse(block.isBroken(), item + " failed to tick");
                BlockState state = block.state();
                int expected = state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                        || state.hasProperty(BlockStateProperties.BED_PART) ? 2 : 1;
                test.assertTrue(DeckBlocks.of(ghast).count() == expected, item + " should fill " + expected
                        + " cells, not " + GhastDeck.deck(ghast).fixtures());
                test.assertFalse(save(test, ghast).isEmpty(), item + " failed to save");
                GhastDeck.dropAll(ghast, test.getLevel());
                test.assertTrue(GhastDeck.deck(ghast).fixtures().isEmpty(), item + " should be gone");
                int back = dropped(test, item);
                test.assertTrue(back == 1, item + " should drop once, not " + back + " times");
                test.getEntities(EntityTypes.ITEM).forEach(Entity::discard);
            }
            SuperHappyGhast.LOGGER.info("{} block items can stand on a Happy Ghast. Not these: {}", placed, refused);
            test.assertTrue(placed > 1000, "Only " + placed + " blocks could be placed");
        });
        test.succeed();
    }

    @GameTest
    public void doorsAndBedsStandWhole(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        BlockPos inBed = new BlockPos(0, 0, -1);
        withServerPlayer(test, ghast, player -> {
            place(player, ghast, Items.OAK_DOOR, FRONT_LEFT);
            test.assertTrue(block(test, ghast, FRONT_LEFT.above()).state().is(Blocks.OAK_DOOR), "No upper half");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            use(player, ghast, FRONT_LEFT.above());
            test.assertTrue(block(test, ghast, FRONT_LEFT).state().getValue(BlockStateProperties.OPEN),
                    "Opening one half should open the other");

            place(player, ghast, Items.BED.red(), INNER);
            test.assertTrue(block(test, ghast, inBed).state().getValue(BlockStateProperties.BED_PART) == BedPart.HEAD,
                    "The bed should point away from the player");

            place(player, ghast, Items.SPAWNER, FRONT_RIGHT);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.OAK_LEAVES));
            click(player, ghast, FRONT_RIGHT, Direction.WEST);
            test.assertTrue(block(test, ghast, FRONT_RIGHT.west()).state().is(Blocks.OAK_LEAVES),
                    "Blocks should go against one that is only for show");

            test.assertTrue(player.gameMode.destroyBlock(anchor(ghast, FRONT_LEFT)), "The door should break");
            test.assertTrue(player.gameMode.destroyBlock(anchor(ghast, INNER)), "The bed should break");
        });
        test.assertTrue(DeckBlocks.of(ghast).count() == 2, "Both halves should go: " + GhastDeck.deck(ghast));
        test.succeed();
    }

    @GameTest
    public void neighboursJoinAndAffectEachOther(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        withServerPlayer(test, ghast, player -> {
            place(player, ghast, Items.CHEST, new BlockPos(0, 0, 0));
            place(player, ghast, Items.CHEST, new BlockPos(1, 0, 0));
            test.assertTrue(block(test, ghast, new BlockPos(0, 0, 0)).state().getValue(BlockStateProperties.CHEST_TYPE)
                    != ChestType.SINGLE, "The chests should join");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            use(player, ghast, new BlockPos(0, 0, 0));
            test.assertTrue(player.containerMenu instanceof ChestMenu menu && menu.getRowCount() == 6,
                    "A double chest should open");
            player.closeContainer();

            // A torch falls off a wall that goes.
            put(test, ghast, new BlockPos(-2, 0, -2), Blocks.STONE);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH));
            player.snapTo(player.getX(), player.getY(), player.getZ(), 90.0F, 0.0F);
            click(player, ghast, new BlockPos(-2, 0, -2), Direction.EAST);
            test.assertTrue(block(test, ghast, new BlockPos(-1, 0, -2)).state().is(Blocks.WALL_TORCH),
                    "The torch should hang on the stone");
            player.gameMode.destroyBlock(anchor(ghast, new BlockPos(-2, 0, -2)));
            test.assertTrue(DeckBlocks.of(ghast).get(new BlockPos(-1, 0, -2)) == null, "The torch should fall off");
        });
        // Nothing of this shows in the world, and the world doesn't show here.
        test.assertTrue(test.getLevel().getBlockState(ghast.blockPosition().above(4)).isAir(), "The world changed");
        test.succeed();
    }

    @GameTest(maxTicks = 60)
    public void redstoneAndPistonsWork(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        BlockPos lever = new BlockPos(1, 0, 0);
        BlockPos lamp = new BlockPos(0, 0, 0);
        BlockPos piston = new BlockPos(1, 0, -1);
        put(test, ghast, lever, Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE,
                AttachFace.FLOOR));
        put(test, ghast, lamp, Blocks.REDSTONE_LAMP);
        put(test, ghast, piston, Blocks.STICKY_PISTON.defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.UP));
        put(test, ghast, piston.above(), Blocks.CHISELED_STONE_BRICKS);
        withServerPlayer(test, ghast, player -> use(player, ghast, lever));
        test.assertTrue(block(test, ghast, lamp).state().getValue(BlockStateProperties.LIT), "The lamp should light");
        test.runAfterDelay(8, () -> {
            test.assertTrue(block(test, ghast, piston).state().getValue(BlockStateProperties.EXTENDED)
                    && block(test, ghast, piston.above()).state().is(Blocks.PISTON_HEAD)
                    && block(test, ghast, piston.above(2)).state().is(Blocks.CHISELED_STONE_BRICKS),
                    "The piston should lift the bricks: " + GhastDeck.deck(ghast));
            test.assertTrue(DeckBlocks.of(ghast).count() == 4, "The piston's head isn't another block");
            withServerPlayer(test, ghast, player -> use(player, ghast, lever));
        });
        test.runAfterDelay(20, () -> {
            test.assertFalse(block(test, ghast, lamp).state().getValue(BlockStateProperties.LIT),
                    "The lamp should go out");
            test.assertTrue(block(test, ghast, piston.above()).state().is(Blocks.CHISELED_STONE_BRICKS)
                    && DeckBlocks.of(ghast).get(piston.above(2)) == null,
                    "The sticky piston should pull the bricks back: " + GhastDeck.deck(ghast));
            test.succeed();
        });
    }

    @GameTest(maxTicks = 60)
    public void pistonsWorkOnAFullGhastAndLeaveItsBodyAlone(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        for (int i = 0; i < 47; i++) {
            put(test, ghast, new BlockPos(i % 4 - 2, i / 16, i / 4 % 4 - 2), Blocks.GLASS);
        }
        // Out from the side, one pushes a block and the other would push the body.
        put(test, ghast, new BlockPos(2, 0, 0), Blocks.PISTON.defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        put(test, ghast, new BlockPos(3, 0, 0), Blocks.STONE);
        put(test, ghast, new BlockPos(2, -1, 0), Blocks.PISTON.defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST));
        withServerPlayer(test, ghast, player -> {
            player.gameMode.destroyBlock(anchor(ghast, new BlockPos(1, 0, 0)));
            put(test, ghast, new BlockPos(1, 0, 0), Blocks.REDSTONE_BLOCK);
        });
        test.assertTrue(DeckBlocks.of(ghast).count() == DeckGrid.LIMIT, "The ghast should be full");
        test.runAfterDelay(8, () -> {
            test.assertTrue(block(test, ghast, new BlockPos(4, 0, 0)).state().is(Blocks.STONE),
                    "The piston should push the stone: " + GhastDeck.deck(ghast));
            test.assertFalse(block(test, ghast, new BlockPos(2, -1, 0)).state()
                    .getValue(BlockStateProperties.EXTENDED), "The body should not move");
            test.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void hoppersFillChests(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        put(test, ghast, INNER, Blocks.CHEST);
        put(test, ghast, INNER.above(), Blocks.HOPPER);
        put(test, ghast, INNER.above(2), Blocks.BARREL);
        container(test, ghast, INNER.above(2)).setItem(0, new ItemStack(Items.DIAMOND, 3));
        test.succeedWhen(() -> test.assertTrue(container(test, ghast, INNER).countItem(Items.DIAMOND) == 3,
                "The diamonds should pass through the hopper into the chest"));
    }

    @GameTest
    public void bookshelvesHelpAnEnchantingTable(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        int best = 0;
        for (boolean shelves : new boolean[] {false, true}) {
            if (shelves) {
                for (int i = -2; i <= 2; i++) {
                    for (int y = 0; y <= 1; y++) {
                        put(test, ghast, new BlockPos(i, y, -2), Blocks.BOOKSHELF);
                        put(test, ghast, new BlockPos(i, y, 2), Blocks.BOOKSHELF);
                    }
                }
            } else {
                put(test, ghast, INNER, Blocks.ENCHANTING_TABLE);
            }
            int[] cost = {0};
            withServerPlayer(test, ghast, player -> {
                use(player, ghast, INNER);
                if (!(player.containerMenu instanceof EnchantmentMenu menu)) {
                    throw test.assertionException("No enchanting menu");
                }
                // The offers depend on the player's seed, so try some.
                for (int seed = 0; seed < 20; seed++) {
                    menu.getSlot(0).set(ItemStack.EMPTY);
                    menu.getSlot(0).set(new ItemStack(Items.DIAMOND_SWORD));
                    cost[0] = Math.max(cost[0], menu.costs[2]);
                }
                menu.getSlot(0).set(ItemStack.EMPTY);
            });
            test.assertTrue(cost[0] > best, "Enchanting should cost more with shelves: " + best + ", " + cost[0]);
            best = cost[0];
        }
        test.assertTrue(best >= 15, "Fifteen shelves should offer strong enchantments, not " + best);
        test.succeed();
    }

    @GameTest
    public void buildingNeedsAHarnessAndRoom(GameTestHelper test) {
        HappyGhast ghast = ghast(test, false);
        withServerPlayer(test, ghast, player -> {
            test.assertFalse(place(player, ghast, Items.STONE, INNER).consumesAction(), "No harness, no building");
            ghast.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.HARNESS.white()));
            Pig pig = test.spawnWithNoFreeWill(EntityTypes.PIG, 1, 1, 1);
            Vec3 on = GhastFrame.toWorld(ghast, new Vec3(0.5, DeckGrid.TOP, 0.5));
            pig.snapTo(on.x, on.y, on.z, 0.0F, 0.0F);
            test.assertFalse(place(player, ghast, Items.STONE, INNER).consumesAction(), "A pig stands there");
            test.assertTrue(place(player, ghast, Items.STONE, INNER.west(2)).consumesAction(),
                    "Beside the pig there is room");
            pig.discard();
            test.assertTrue(place(player, ghast, Items.STONE, INNER).consumesAction(), "The pig is gone");
        });
        test.succeed();
    }

    @GameTest
    public void boardingNeedsAnEmptyHand(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        Player player = MockPlayers.survival(test);
        Vec3 front = GhastFrame.toWorld(ghast, new Vec3(0.0, 0.0, 4.0));
        player.snapTo(front.x, front.y, front.z, 180.0F, 0.0F);
        for (Item item : List.of(Items.STONE, Items.IRON_SWORD)) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
            ghast.mobInteract(player, InteractionHand.MAIN_HAND);
            ghast.mobInteract(player, InteractionHand.OFF_HAND);
            test.assertFalse(player.isPassenger(), "Nobody boards with " + item + " in hand");
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
        ghast.mobInteract(player, InteractionHand.MAIN_HAND);
        test.assertTrue(player.getVehicle() == ghast, "An empty main hand boards");
        test.succeed();
    }

    @GameTest
    public void blocksAndRidersKeepEachOtherOffSeats(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        // Either square closes a seat, and so does the space for the rider's head.
        put(test, ghast, new BlockPos(1, 0, -1), Blocks.CHEST);
        test.assertFalse(GhastSeats.isOpen(ghast, SeatChoice.LEFT), "A chest on one of its squares closes a seat");
        put(test, ghast, new BlockPos(-3, 1, 0), Blocks.STONE);
        test.assertTrue(GhastSeats.isOpen(ghast, SeatChoice.RIGHT), "A block past the edge closes nothing");
        put(test, ghast, new BlockPos(-2, 1, 0), Blocks.STONE);
        test.assertFalse(GhastSeats.isOpen(ghast, SeatChoice.RIGHT), "A block at head height closes the seat");

        Player rider = MockPlayers.survival(test);
        Vec3 behind = ghast.getBoundingBox().getCenter().add(0, -rider.getEyeHeight(), -4);
        rider.snapTo(behind.x, behind.y, behind.z, 0.0F, 0.0F);
        test.assertTrue(GhastSeats.board(ghast, rider), "Rider could not board the back seat");
        withServerPlayer(test, ghast, player -> {
            test.assertFalse(place(player, ghast, Items.CHEST, new BlockPos(-1, 0, -2)).consumesAction(),
                    "A chest should not go under a rider");
            test.assertTrue(refusal(ghast, new BlockPos(0, 1, -2), Blocks.STONE).contains("seat_taken"),
                    "The taken seat needs a hint");
            test.assertTrue(place(player, ghast, Items.CHEST, new BlockPos(0, 0, -1)).consumesAction(),
                    "A chest should go beside a rider");
        });

        Player pilot = MockPlayers.survival(test);
        test.assertTrue(pilot.startRiding(ghast, true, false), "Pilot should take the open front seat");
        test.assertTrue(GhastSeats.seatOf(ghast, pilot) == SeatChoice.FRONT, "Pilot should sit in front");
        Player extra = MockPlayers.survival(test);
        test.assertFalse(extra.startRiding(ghast), "No open seat should be left");
        test.succeed();
    }

    @GameTest
    public void chestsStoreItemsAndEnderChestsOpenThePlayersOwn(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        put(test, ghast, FRONT_LEFT, Blocks.CHEST);
        put(test, ghast, FRONT_RIGHT, Blocks.ENDER_CHEST);
        withServerPlayer(test, ghast, player -> {
            test.assertTrue(use(player, ghast, FRONT_LEFT).consumesAction(), "Opening failed");
            test.assertTrue(player.containerMenu instanceof ChestMenu, "A chest menu should open");
            test.assertTrue(player.containerMenu.stillValid(player), "The menu should stay open");
            player.containerMenu.getSlot(0).set(new ItemStack(Items.DIAMOND, 5));
            test.assertTrue(container(test, ghast, FRONT_LEFT).countItem(Items.DIAMOND) == 5,
                    "The chest should store the diamonds");
            // Carried out of reach, the menu closes.
            Vec3 near = ghast.position();
            ghast.setPos(near.add(0.0, 20.0, 0.0));
            test.assertFalse(player.containerMenu.stillValid(player), "The menu should close out of reach");
            ghast.setPos(near);
            player.closeContainer();

            player.getEnderChestInventory().setItem(0, new ItemStack(Items.EMERALD));
            use(player, ghast, FRONT_RIGHT);
            test.assertTrue(player.containerMenu instanceof ChestMenu menu
                    && menu.getSlot(0).getItem().is(Items.EMERALD), "The ender chest should show the player's own");
        });
        test.succeed();
    }

    @GameTest
    public void craftingTablesCraft(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        put(test, ghast, FRONT_LEFT, Blocks.CRAFTING_TABLE);
        withServerPlayer(test, ghast, player -> {
            use(player, ghast, FRONT_LEFT);
            test.assertTrue(player.containerMenu instanceof CraftingMenu, "A crafting menu should open");
            test.assertTrue(player.containerMenu.stillValid(player), "The menu should stay open");
            player.containerMenu.getSlot(1).set(new ItemStack(Items.OAK_LOG));
            test.assertTrue(player.containerMenu.getSlot(0).getItem().is(Items.OAK_PLANKS),
                    "A log should craft into planks");
            player.containerMenu.getSlot(1).set(ItemStack.EMPTY);
        });
        test.succeed();
    }

    @GameTest(maxTicks = 300)
    public void furnacesSmeltWhileTheGhastMoves(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        put(test, ghast, INNER, Blocks.FURNACE);
        Container furnace = container(test, ghast, INNER);
        furnace.setItem(0, new ItemStack(Items.RAW_IRON));
        furnace.setItem(1, new ItemStack(Items.COAL));
        test.runAfterDelay(5, () -> {
            var synced = GhastDeck.deck(ghast).get(INNER);
            test.assertTrue(synced != null && synced.state().getValue(BlockStateProperties.LIT),
                    "The furnace should burn, and clients should see it");
            ghast.setPos(ghast.position().add(0.0, 1.0, 0.0));
        });
        test.succeedWhen(() -> test.assertTrue(furnace.getItem(2).is(Items.IRON_INGOT), "No ingot yet"));
    }

    @GameTest
    public void itemsWorkOnBlocksAndChangeThem(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        BlockPos log = new BlockPos(-1, 0, 0);
        put(test, ghast, INNER, Blocks.CAULDRON);
        put(test, ghast, log, Blocks.OAK_LOG);
        put(test, ghast, BACK_RIGHT, Blocks.TNT);
        withServerPlayer(test, ghast, player -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
            use(player, ghast, INNER);
            BlockState cauldron = block(test, ghast, INNER).state();
            test.assertTrue(cauldron.is(Blocks.WATER_CAULDRON) && cauldron.getValue(LayeredCauldronBlock.LEVEL) == 3,
                    "The cauldron should fill, but is " + cauldron);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
            use(player, ghast, log);
            test.assertTrue(block(test, ghast, log).state().is(Blocks.STRIPPED_OAK_LOG),
                    "The axe should strip the log");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
            use(player, ghast, BACK_RIGHT);
            test.assertTrue(DeckBlocks.of(ghast).get(BACK_RIGHT) == null, "Flint and steel should light the TNT");
            List<PrimedTnt> lit = test.getEntities(EntityTypes.TNT);
            test.assertTrue(lit.size() == 1, "One TNT should be lit, not " + lit);
            lit.forEach(Entity::discard);
        });
        test.succeed();
    }

    @GameTest(maxTicks = 60)
    public void scheduledTicksRun(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        withServerPlayer(test, ghast, player -> {
            test.assertTrue(place(player, ghast, Items.STONE_BUTTON, INNER).consumesAction(),
                    "A button should stand on the ghast");
            use(player, ghast, INNER);
        });
        // Sand that loses its support falls off as a falling block, past the ghast.
        put(test, ghast, new BlockPos(3, 0, 0), Blocks.SAND);
        test.assertTrue(block(test, ghast, INNER).state().getValue(ButtonBlock.POWERED),
                "The button should be pressed");
        test.runAfterDelay(5, () -> test.assertTrue(DeckBlocks.of(ghast).get(new BlockPos(3, 0, 0)) == null,
                "Sand should fall"));
        test.runAfterDelay(25, () -> {
            test.assertFalse(block(test, ghast, INNER).state().getValue(ButtonBlock.POWERED),
                    "The button should come back up");
            test.succeed();
        });
    }

    @GameTest
    public void minedBlocksDropAtTheGhast(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        put(test, ghast, INNER, Blocks.BARREL);
        container(test, ghast, INNER).setItem(3, new ItemStack(Items.APPLE, 6));
        withServerPlayer(test, ghast, player -> {
            // Sneaking with an empty hand no longer takes a block back.
            player.setShiftKeyDown(true);
            use(player, ghast, INNER);
            test.assertTrue(DeckBlocks.of(ghast).get(INNER) != null, "Only mining removes a block");
            test.assertTrue(player.gameMode.destroyBlock(anchor(ghast, INNER)), "Breaking failed");
        });
        test.assertTrue(GhastDeck.deck(ghast).fixtures().isEmpty(), "The barrel should be gone");
        test.runAfterDelay(1, () -> {
            test.assertTrue(dropped(test, Items.BARREL) == 1, "The barrel should drop");
            test.assertTrue(dropped(test, Items.APPLE) == 6, "Its contents should drop");
            test.succeed();
        });
    }

    @GameTest
    public void blocksAndContentsDropOnDeath(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        put(test, ghast, INNER, Blocks.CHEST);
        put(test, ghast, BACK_RIGHT, Blocks.GLASS);
        put(test, ghast, BACK_RIGHT.above(), Blocks.TORCH);
        container(test, ghast, INNER).setItem(0, new ItemStack(Items.APPLE, 3));
        ghast.kill(test.getLevel());
        test.runAfterDelay(1, () -> {
            test.assertTrue(dropped(test, Items.CHEST) == 1, "The chest should drop");
            test.assertTrue(dropped(test, Items.GLASS) == 1, "The glass should drop");
            test.assertTrue(dropped(test, Items.TORCH) == 1, "The torch should drop once");
            test.assertTrue(dropped(test, Items.APPLE) == 3, "The contents should drop");
            test.succeed();
        });
    }

    private static CompoundTag save(GameTestHelper test, HappyGhast ghast) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
                test.getLevel().registryAccess());
        ghast.saveWithoutId(output);
        return output.buildResult();
    }

    private static HappyGhast load(GameTestHelper test, CompoundTag tag) {
        HappyGhast loaded = ghast(test, true);
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, test.getLevel().registryAccess(), tag));
        return loaded;
    }

    @GameTest
    public void blocksAndContentsAreSaved(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        BlockPos far = new BlockPos(4, -2, 0);
        put(test, ghast, far, Blocks.SMOKER);
        container(test, ghast, far).setItem(0, new ItemStack(Items.BEEF, 9));
        // Saved at once, before the ghast ticks.
        CompoundTag tag = save(test, ghast);
        ghast.discard();
        tag.remove("UUID");
        HappyGhast loaded = load(test, tag);
        test.assertTrue(block(test, loaded, far).state().is(Blocks.SMOKER), "The smoker should load");
        test.assertTrue(container(test, loaded, far).countItem(Items.BEEF) == 9, "Its beef should load");
        // Saving twice without a tick in between keeps the contents.
        HappyGhast again = load(test, save(test, loaded));
        test.assertTrue(container(test, again, far).countItem(Items.BEEF) == 9, "Its beef should load again");
        test.succeed();
    }

    private static HappyGhast loadOld(GameTestHelper test, String attachments) {
        CompoundTag old;
        try {
            old = TagParser.parseCompoundFully("{\"fabric:attachments\":" + attachments + "}");
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new IllegalStateException(e);
        }
        HappyGhast ghast = ghast(test, true);
        CompoundTag whole = save(test, ghast);
        ghast.discard();
        whole.remove("UUID");
        whole.merge(old);
        return load(test, whole);
    }

    @GameTest
    public void theFirstChestsKeepTheirContents(GameTestHelper test) {
        HappyGhast ghast = loadOld(test, """
                {"superhappyghast:deck":{LEFT:{type:"superhappyghast:chest",
                   item:{id:"minecraft:trapped_chest",count:1},facing:1}},
                 "superhappyghast:deck_storage":{LEFT:[{id:"minecraft:emerald",count:12}]}}""");
        BlockPos left = new BlockPos(1, 0, 0);
        BlockState chest = block(test, ghast, left).state();
        test.assertTrue(chest.is(Blocks.TRAPPED_CHEST)
                && chest.getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.EAST,
                "The old chest should load facing left, but is " + chest);
        test.assertTrue(container(test, ghast, left).countItem(Items.EMERALD) == 12, "Its emeralds should load");
        test.succeed();
    }

    @GameTest
    public void blocksFromTheFifteenSpotsMoveToSquares(GameTestHelper test) {
        HappyGhast ghast = loadOld(test, """
                {"superhappyghast:deck":{
                   BACK_RIGHT:{state:{id:"minecraft:barrel"},placed_by:{id:"minecraft:barrel",count:1}},
                   BACK:{state:{id:"minecraft:barrel"},placed_by:{id:"minecraft:barrel",count:1}},
                   GAP_FRONT_LEFT:{state:{id:"minecraft:lantern"}},
                   GAP_BACK_RIGHT:{state:{id:"minecraft:decorated_pot"}}},
                 "superhappyghast:deck_data":{
                   BACK_RIGHT:{Items:[{Slot:0b,id:"minecraft:gold_ingot",count:1}]},
                   BACK:{Items:[{Slot:0b,id:"minecraft:gold_ingot",count:2}]},
                   GAP_BACK_RIGHT:{item:{id:"minecraft:gold_ingot",count:3}}}}""");
        test.assertTrue(container(test, ghast, BACK_RIGHT).countItem(Items.GOLD_INGOT) == 1,
                "The corner's barrel should stay, with its gold");
        test.assertTrue(container(test, ghast, new BlockPos(0, 0, -2)).countItem(Items.GOLD_INGOT) == 2,
                "The back's barrel should move half a block, with its gold");
        test.assertTrue(container(test, ghast, new BlockPos(-1, 0, -2)).countItem(Items.GOLD_INGOT) == 3,
                "The pot should take the square beside them, with its gold");
        test.assertTrue(DeckBlocks.of(ghast).count() == 4 && GhastSeats.isOpen(ghast, SeatChoice.FRONT),
                "The lantern beside the pilot should leave the seat open: " + GhastDeck.deck(ghast));
        // The new places are saved.
        HappyGhast again = load(test, save(test, ghast));
        test.assertTrue(container(test, again, BACK_RIGHT).countItem(Items.GOLD_INGOT) == 1, "The gold should stay");
        test.assertTrue(GhastDeck.deck(again).fixtures().keySet().equals(GhastDeck.deck(ghast).fixtures().keySet()),
                "Blocks should not move again");
        test.succeed();
    }

    @GameTest
    public void regionsAreEmptyWithoutABlock(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        DeckRegion region = new DeckRegion(ghast);
        for (BlockPos cell : List.of(INNER, new BlockPos(-52, -54, -52), new BlockPos(51, 49, 51))) {
            BlockPos anchor = region.anchor(cell);
            test.assertTrue(region.equals(DeckRegion.at(test.getLevel(), anchor)), cell + " should be in the region");
            test.assertTrue(region.cell(anchor).equals(cell), "The anchor should lead back to " + cell);
            test.assertTrue(test.getLevel().getBlockState(anchor).isAir(), "An empty cell should be air");
        }
        test.assertTrue(test.getLevel().getBlockState(region.anchor(INNER.below())).is(Blocks.DIRT),
                "The body should be ground");
        test.assertFalse(test.getLevel().setBlockAndUpdate(region.anchor(INNER.below()),
                Blocks.STONE.defaultBlockState()), "The body should not change");
        test.assertFalse(test.getLevel().setBlockAndUpdate(new BlockPos(12, 1990, 12),
                Blocks.STONE.defaultBlockState()), "Nothing can be built outside the regions");
        test.assertTrue(GhastDeck.deck(ghast) == Deck.EMPTY, "Nothing should be placed");
        test.assertTrue(DeckBlocks.near(test.getLevel(), ghast.getBoundingBox().inflate(5.0)).stream()
                .noneMatch(near -> near == ghast), "Only ghasts with blocks should be found");
        put(test, ghast, new BlockPos(12, 0, 0), Blocks.STONE);
        Vec3 far = region.centre(region.anchor(new BlockPos(12, 0, 0)));
        test.assertTrue(DeckBlocks.near(test.getLevel(), AABB.ofSize(far, 0.1, 0.1, 0.1)).contains(ghast),
                "A ghast should be found by a block far from it");
        test.succeed();
    }
}
