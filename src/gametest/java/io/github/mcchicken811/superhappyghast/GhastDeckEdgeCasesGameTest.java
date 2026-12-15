package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.deck.Deck;
import io.github.mcchicken811.superhappyghast.deck.DeckBlock;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import io.github.mcchicken811.superhappyghast.deck.GhastDeck;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Consumer;

/** Ways in which a Happy Ghast's blocks could lose or double things, or reach beyond their ghast. */
public class GhastDeckEdgeCasesGameTest {
    private static final BlockPos INNER = new BlockPos(0, 0, 0);

    private static HappyGhast ghast(GameTestHelper test) {
        HappyGhast ghast = test.spawnWithNoFreeWill(EntityTypes.HAPPY_GHAST, 3, 1, 2);
        ghast.setYRot(0.0F);
        ghast.yBodyRot = 0.0F;
        ghast.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.HARNESS.white()));
        return ghast;
    }

    private static BlockPos anchor(HappyGhast ghast, BlockPos cell) {
        return new DeckRegion(ghast).anchor(cell);
    }

    private static void put(GameTestHelper test, HappyGhast ghast, BlockPos cell, BlockState state) {
        test.assertTrue(test.getLevel().setBlockAndUpdate(anchor(ghast, cell), state), "Could not put " + state);
    }

    private static void put(GameTestHelper test, HappyGhast ghast, BlockPos cell, Block block) {
        put(test, ghast, cell, block.defaultBlockState());
    }

    private static BlockState at(HappyGhast ghast, BlockPos cell) {
        return DeckBlocks.of(ghast).stateAt(cell);
    }

    private static Container container(GameTestHelper test, HappyGhast ghast, BlockPos cell) {
        if (ghast.level().getBlockEntity(anchor(ghast, cell)) instanceof Container container) {
            return container;
        }
        throw test.assertionException("No container at " + cell);
    }

    private static void withServerPlayer(GameTestHelper test, HappyGhast ghast, Consumer<ServerPlayer> check) {
        ServerPlayer player = test.makeMockServerPlayerInLevel();
        try {
            Vec3 front = GhastFrame.toWorld(ghast, new Vec3(0.0, 4.0, 4.0));
            player.snapTo(front.x, front.y, front.z, 180.0F, 0.0F);
            player.setGameMode(GameType.SURVIVAL);
            check.accept(player);
        } finally {
            player.closeContainer();
            test.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    private static int dropped(GameTestHelper test, Item item) {
        return test.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem)
                .filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static HappyGhast reload(GameTestHelper test, HappyGhast ghast) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
                test.getLevel().registryAccess());
        ghast.saveWithoutId(output);
        CompoundTag tag = output.buildResult();
        ghast.discard();
        HappyGhast loaded = ghast(test);
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, test.getLevel().registryAccess(), tag));
        return loaded;
    }

    /** Vanilla ignores clicks on a pressed button, so one that never came back up would be stuck for good. */
    @GameTest(maxTicks = 80)
    public void waitingBlocksGoOnAfterReloading(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        put(test, ghast, INNER, Blocks.STONE_BUTTON.defaultBlockState()
                .setValue(ButtonBlock.FACE, AttachFace.FLOOR));
        test.getLevel().getBlockState(anchor(ghast, INNER)).useWithoutItem(test.getLevel(),
                test.makeMockPlayer(GameType.SURVIVAL), new BlockHitResult(Vec3.atCenterOf(anchor(ghast, INNER)),
                        Direction.UP, anchor(ghast, INNER), false));
        test.assertTrue(at(ghast, INNER).getValue(ButtonBlock.POWERED), "The button should be pressed");
        HappyGhast twice = reload(test, reload(test, ghast));
        test.assertTrue(at(twice, INNER).getValue(ButtonBlock.POWERED), "The button should still be pressed");
        test.runAfterDelay(40, () -> {
            test.assertFalse(at(twice, INNER).getValue(ButtonBlock.POWERED), "The button should come back up");
            test.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void hoppersPickUpItemsAboveThem(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        put(test, ghast, INNER, Blocks.HOPPER);
        Vec3 above = GhastFrame.toWorld(ghast, new Vec3(0.5, 5.2, 0.5));
        ItemEntity item = new ItemEntity(test.getLevel(), above.x, above.y, above.z,
                new ItemStack(Items.DIAMOND, 3), 0.0, 0.0, 0.0);
        test.getLevel().addFreshEntity(item);
        test.succeedWhen(() -> {
            test.assertTrue(container(test, ghast, INNER).countItem(Items.DIAMOND) == 3, "The hopper should fill");
            test.assertTrue(item.isRemoved(), "The item should be gone");
        });
    }

    @GameTest(maxTicks = 200)
    public void hoppersLoseNothingWhenAChestIsReplaced(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        put(test, ghast, INNER, Blocks.CHEST);
        put(test, ghast, INNER.above(), Blocks.HOPPER);
        put(test, ghast, INNER.above(2), Blocks.BARREL);
        container(test, ghast, INNER.above(2)).setItem(0, new ItemStack(Items.DIAMOND, 12));
        test.runAfterDelay(40, () -> {
            put(test, ghast, INNER, Blocks.AIR);
            put(test, ghast, INNER, Blocks.CHEST);
        });
        test.runAfterDelay(180, () -> {
            int inChest = container(test, ghast, INNER).countItem(Items.DIAMOND);
            int dropped = dropped(test, Items.DIAMOND);
            test.assertTrue(inChest > 0 && dropped > 0 && inChest + dropped == 12,
                    "Twelve diamonds went in, " + dropped + " dropped and " + inChest + " are in the new chest");
            test.succeed();
        });
    }

    @GameTest(maxTicks = 40)
    public void dispensersShootTheWayTheyFaceOnATurnedGhast(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        ghast.setYRot(40.0F);
        ghast.yBodyRot = 40.0F;
        BlockPos front = new BlockPos(0, 0, 1);
        put(test, ghast, front, Blocks.DISPENSER.defaultBlockState()
                .setValue(DispenserBlock.FACING, Direction.SOUTH));
        container(test, ghast, front).setItem(0, new ItemStack(Items.ARROW));
        put(test, ghast, front.west(), Blocks.REDSTONE_BLOCK);
        test.succeedWhen(() -> {
            List<AbstractArrow> arrows = test.getLevel().getEntitiesOfClass(AbstractArrow.class,
                    ghast.getBoundingBox().inflate(30.0));
            test.assertTrue(arrows.size() == 1, "One arrow should fly, not " + arrows);
            Vec3 at = GhastFrame.toLocal(ghast, arrows.getFirst().position());
            test.assertTrue(at.z > 5.0 && Math.abs(at.x - 0.5) < 0.5,
                    "The arrow should fly out of the ghast's face, not be at " + at);
            arrows.getFirst().discard();
        });
    }

    @GameTest(maxTicks = 80)
    public void sandSettlesOnTheBlockBelow(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        put(test, ghast, INNER, Blocks.OAK_PLANKS);
        put(test, ghast, INNER.above(), Blocks.OAK_PLANKS);
        put(test, ghast, INNER.above(2), Blocks.SAND);
        put(test, ghast, INNER.above(3), Blocks.SAND);
        put(test, ghast, INNER.above(), Blocks.AIR);
        test.succeedWhen(() -> {
            test.assertTrue(at(ghast, INNER.above()).is(Blocks.SAND) && at(ghast, INNER.above(2)).is(Blocks.SAND)
                    && DeckBlocks.of(ghast).count() == 3, "The sand should stack again, not be "
                    + GhastDeck.deck(ghast).fixtures().keySet() + " with " + dropped(test, Items.SAND) + " dropped");
            test.assertTrue(test.getEntities(EntityTypes.FALLING_BLOCK).isEmpty(), "Nothing should still fall");
        });
    }

    @GameTest
    public void contentsMoveToAnotherDimensionOnce(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        put(test, ghast, INNER, Blocks.CHEST);
        container(test, ghast, INNER).setItem(0, new ItemStack(Items.DIAMOND, 5));
        BlockPos before = anchor(ghast, INNER);
        ServerLevel nether = test.getLevel().getServer().getLevel(Level.NETHER);
        if (nether == null) {
            throw test.assertionException("No Nether");
        }
        withServerPlayer(test, ghast, player -> {
            player.gameMode.useItemOn(player, player.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(before), Direction.SOUTH, before, false));
            test.assertTrue(player.containerMenu instanceof ChestMenu, "The chest should open");
            HappyGhast there = ghast.teleport(new TeleportTransition(nether, new Vec3(8.5, 100.0, 8.5), Vec3.ZERO,
                    0.0F, 0.0F, TeleportTransition.DO_NOTHING)) instanceof HappyGhast arrived ? arrived : null;
            if (there == null) {
                throw test.assertionException("The ghast should arrive");
            }
            test.assertFalse(player.containerMenu.stillValid(player), "The old chest's menu should close");
            // Nobody is in the Nether, so the ghast isn't loaded far enough for others to find it there.
            test.assertTrue(DeckBlocks.of(there).get(INNER) instanceof DeckBlock chest
                    && chest.entity() instanceof Container moved && moved.countItem(Items.DIAMOND) == 5,
                    "The diamonds should move");
            test.assertTrue(test.getLevel().getBlockState(before).isAir()
                    || test.getLevel().getBlockState(before).is(Blocks.VOID_AIR), "Nothing should stay behind");
            test.assertTrue(dropped(test, Items.DIAMOND) == 0, "Nothing should drop");
            there.discard();
        });
        test.succeed();
    }

    @GameTest
    public void aDyingGhastShowsNoBlocks(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        put(test, ghast, INNER, Blocks.CHEST);
        container(test, ghast, INNER).setItem(0, new ItemStack(Items.DIAMOND, 5));
        GhastDeck.deck(ghast);
        ghast.kill(test.getLevel());
        test.assertTrue(dropped(test, Items.CHEST) == 1 && dropped(test, Items.DIAMOND) == 5, "The chest should drop");
        test.assertTrue(ghast.getAttachedOrElse(GhastDeck.DECK, Deck.EMPTY)
                .fixtures().isEmpty(), "Clients should see the blocks go when they drop");
        test.succeed();
    }

    /** What a modified client could ask for: building or mining on a ghast out of reach, and mining its body. */
    @GameTest
    public void theServerChecksReachAndBody(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        put(test, ghast, INNER, Blocks.DIRT);
        BlockPos block = anchor(ghast, INNER);
        BlockPos body = anchor(ghast, new BlockPos(1, -1, 1));
        withServerPlayer(test, ghast, player -> {
            // A joining player was moved once or twice, and the server waits for their client to agree.
            for (int id = 1; id <= 2; id++) {
                player.connection.handleAcceptTeleportPacket(new ServerboundAcceptTeleportationPacket(id,
                        player.getX(), player.getY(), player.getZ(), 180.0F, 0.0F));
            }
            player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE, 8));
            Vec3 near = GhastFrame.toWorld(ghast, new Vec3(0.0, 4.0, 4.0));
            player.snapTo(near.x + 20.0, near.y, near.z);
            buildOn(player, block);
            mine(player, block);
            test.assertTrue(DeckBlocks.of(ghast).count() == 1 && at(ghast, INNER).is(Blocks.DIRT),
                    "Nobody should reach 20 blocks");
            player.snapTo(near.x, near.y, near.z);
            mine(player, body);
            test.assertTrue(test.getLevel().getBlockState(body).is(Blocks.DIRT) && dropped(test, Items.DIRT) == 0,
                    "The body isn't a block to mine");
            buildOn(player, block);
            test.assertTrue(DeckBlocks.of(ghast).count() == 2, "The same click should build within reach");
        });
        test.succeed();
    }

    private static void buildOn(ServerPlayer player, BlockPos block) {
        player.connection.handleUseItemOn(new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atBottomCenterOf(block.above()), Direction.UP, block, false), 1));
    }

    private static void mine(ServerPlayer player, BlockPos block) {
        player.setGameMode(GameType.CREATIVE);
        player.connection.handlePlayerAction(new ServerboundPlayerActionPacket(
                ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, block, Direction.UP, 2));
        player.connection.handlePlayerAction(new ServerboundPlayerActionPacket(
                ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK, block, Direction.UP, 3));
        player.setGameMode(GameType.SURVIVAL);
    }

    /** Block code that looks for chunks must not load or make any around a region, millions of blocks away. */
    @GameTest(maxTicks = 40)
    public void regionsLoadNoChunks(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        int i = 0;
        for (Block block : List.of(Blocks.BEACON, Blocks.CAMPFIRE, Blocks.SPONGE, Blocks.OBSERVER, Blocks.OAK_LEAVES,
                Blocks.COMPARATOR, Blocks.DAYLIGHT_DETECTOR, Blocks.BELL, Blocks.JUKEBOX,
                Blocks.BREWING_STAND, Blocks.LECTERN)) {
            put(test, ghast, new BlockPos(i % 4 - 2, 0, i / 4 - 2), block);
            i++;
        }
        BlockPos middle = anchor(ghast, INNER);
        test.runAfterDelay(20, () -> {
            for (int cx = -5; cx <= 5; cx++) {
                for (int cz = -5; cz <= 5; cz++) {
                    test.assertFalse(test.getLevel().getChunkSource().hasChunk((middle.getX() >> 4) + cx,
                            (middle.getZ() >> 4) + cz), "A chunk was loaded at the region");
                }
            }
            test.succeed();
        });
    }

    /** A player can only be where the ghast is, so nothing near the region itself may find them. */
    @GameTest
    public void menusCloseWhenTheGhastIsGone(GameTestHelper test) {
        HappyGhast ghast = ghast(test);
        put(test, ghast, INNER, Blocks.BARREL);
        BlockPos barrel = anchor(ghast, INNER);
        withServerPlayer(test, ghast, player -> {
            player.gameMode.useItemOn(player, player.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(barrel), Direction.SOUTH, barrel, false));
            test.assertTrue(player.containerMenu instanceof ChestMenu, "The barrel should open");
            ghast.discard();
            test.assertFalse(player.containerMenu.stillValid(player), "The menu should close with the ghast");
            test.assertTrue(player.level().getEntitiesOfClass(ServerPlayer.class, new AABB(barrel).inflate(8.0))
                    .isEmpty(), "Nobody is near the region");
            player.closeContainer();
            test.assertTrue(player.containerMenu instanceof InventoryMenu, "No menu should be left");
        });
        test.succeed();
    }
}
