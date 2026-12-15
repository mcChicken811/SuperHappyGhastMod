package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.deck.Deck;
import io.github.mcchicken811.superhappyghast.deck.DeckBlock;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckCell;
import io.github.mcchicken811.superhappyghast.deck.DeckPreview;
import io.github.mcchicken811.superhappyghast.deck.DeckRules;
import io.github.mcchicken811.superhappyghast.deck.DeckSpot;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class GhastDeckGameTest {
    private static HappyGhast ghast(GameTestHelper test, boolean harnessed) {
        HappyGhast ghast = test.spawnWithNoFreeWill(EntityTypes.HAPPY_GHAST, 3, 1, 2);
        ghast.setYRot(0.0F);
        ghast.yBodyRot = 0.0F;
        if (harnessed) {
            ghast.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.HARNESS.white()));
        }
        return ghast;
    }

    /** A sneaking survival player standing in front of the ghast, holding some of an item. */
    private static Player sneaker(GameTestHelper test, HappyGhast ghast, Item item) {
        Player player = MockPlayers.survival(test);
        Vec3 front = GhastFrame.toWorld(ghast, new Vec3(0.0, 0.0, 5.0));
        player.snapTo(front.x, front.y, front.z, 180.0F, 0.0F);
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 4));
        return player;
    }

    /** A point on the ghast's top above a spot, where a player aims to place there. */
    private static Vec3 topOf(HappyGhast ghast, double left, double forward) {
        return GhastFrame.toWorld(ghast, new Vec3(left, DeckSpot.TOP, forward));
    }

    private static Vec3 topOf(HappyGhast ghast, DeckSpot spot) {
        return topOf(ghast, spot.left(), spot.forward());
    }

    private static InteractionResult place(Player player, HappyGhast ghast, Item item, Vec3 aimed) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 4));
        return GhastDeck.place(player, InteractionHand.MAIN_HAND, ghast, aimed);
    }

    private static DeckBlock block(GameTestHelper test, HappyGhast ghast, DeckSpot spot) {
        DeckBlock block = DeckBlocks.of(ghast).get(spot);
        if (block == null) {
            throw test.assertionException("Nothing stands on " + spot);
        }
        return block;
    }

    private static void put(GameTestHelper test, HappyGhast ghast, DeckSpot spot, Block block) {
        test.assertTrue(test.getLevel().setBlockAndUpdate(new DeckCell(ghast, spot).anchor(),
                block.defaultBlockState()), "Could not put " + block + " on " + spot);
    }

    /** Runs a check with a player who is really on the server, standing in front of the ghast's top. */
    private static void withServerPlayer(GameTestHelper test, HappyGhast ghast, Consumer<ServerPlayer> check) {
        ServerPlayer player = test.makeMockServerPlayerInLevel();
        try {
            Vec3 front = GhastFrame.toWorld(ghast, new Vec3(0.0, 3.0, 4.0));
            player.snapTo(front.x, front.y, front.z, 180.0F, 0.0F);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setGameMode(GameType.SURVIVAL);
            check.accept(player);
        } finally {
            player.closeContainer();
            test.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    /** Uses the held item on a deck block as a click on it does, through vanilla's own code and Fabric's events. */
    private static InteractionResult use(ServerPlayer player, DeckBlock block) {
        BlockPos anchor = block.anchor();
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(anchor), Direction.UP, anchor, false);
        return player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                hit);
    }

    private static int dropped(GameTestHelper test, Item item) {
        return test.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem)
                .filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    @GameTest
    public void sneakUsingABlockPlacesItOnTheAimedSpot(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        Player player = sneaker(test, ghast, Items.CHEST);
        // Aim a little off the corner: the nearest spot wins.
        test.assertTrue(place(player, ghast, Items.CHEST, topOf(ghast, 1.2, 1.1)) == InteractionResult.SUCCESS,
                "Placing failed");
        BlockState chest = block(test, ghast, DeckSpot.FRONT_LEFT).state();
        test.assertTrue(chest.is(Blocks.CHEST), "No chest on the front-left corner");
        test.assertTrue(chest.getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.SOUTH,
                "The chest should face the player in front");
        test.assertTrue(player.getMainHandItem().getCount() == 3, "Placing should use one chest");
        test.assertTrue(GhastDeck.deck(ghast).get(DeckSpot.FRONT_LEFT) != null, "The chest should be synced");

        // Any block places. A taken spot and the pilot's seat don't take one.
        place(player, ghast, Items.DIRT, topOf(ghast, DeckSpot.BACK));
        test.assertTrue(block(test, ghast, DeckSpot.BACK).state().is(Blocks.DIRT), "Dirt should place");
        test.assertTrue(place(player, ghast, Items.CHEST, topOf(ghast, 0.0, 1.5)) == InteractionResult.FAIL,
                "The pilot's seat at the front middle takes no block");
        test.assertTrue(place(player, ghast, Items.CHEST, topOf(ghast, DeckSpot.FRONT_LEFT))
                == InteractionResult.FAIL, "A taken spot takes no second block");
        test.assertTrue(place(player, ghast, Items.STICK, topOf(ghast, DeckSpot.LEFT)) == InteractionResult.PASS,
                "A stick is not a block");
        test.assertTrue(GhastDeck.deck(ghast).fixtures().size() == 2, "Expected two blocks");
        test.succeed();
    }

    @GameTest
    public void heavyAndLargeBlocksAreRefused(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        Player player = sneaker(test, ghast, Items.CHEST);
        for (Item item : List.of(Items.OBSIDIAN, Items.CRYING_OBSIDIAN, Items.BEDROCK, Items.NETHERITE_BLOCK,
                Items.RESPAWN_ANCHOR, Items.REINFORCED_DEEPSLATE, Items.OAK_DOOR, Items.BED.red(), Items.SUNFLOWER,
                Items.DRAGON_EGG, Items.HEAVY_CORE)) {
            test.assertTrue(place(player, ghast, item, topOf(ghast, DeckSpot.LEFT)) == InteractionResult.FAIL,
                    item + " should be refused");
            test.assertTrue(player.getMainHandItem().getCount() == 4, item + " should not be used up");
        }
        test.assertTrue(GhastDeck.deck(ghast).fixtures().isEmpty(), "Nothing should be placed");
        test.succeed();
    }

    @GameTest(maxTicks = 200)
    public void everyBlockThatFitsCanBePlacedTickedAndTakenBack(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        Player player = sneaker(test, ghast, Items.CHEST);
        int placed = 0;
        List<String> decorations = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (!(item instanceof BlockItem)) {
                continue;
            }
            // The outline shown beforehand is of exactly what the click then places, if anything.
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 4));
            DeckPreview preview = GhastDeck.preview(player, InteractionHand.MAIN_HAND, ghast,
                    topOf(ghast, DeckSpot.BACK_LEFT));
            test.assertTrue(GhastDeck.deck(ghast).fixtures().isEmpty(), "The preview of " + item + " changed the deck");
            if (place(player, ghast, item, topOf(ghast, DeckSpot.BACK_LEFT)) != InteractionResult.SUCCESS) {
                test.assertTrue(preview == null, item + " was refused, but its preview was " + preview);
                continue;
            }
            placed++;
            BlockState stands = block(test, ghast, DeckSpot.BACK_LEFT).state();
            // Vines that grow from their tip start at a random age, which doesn't show in their outline.
            boolean same = preview != null && (preview.state() == stands
                    || stands.hasProperty(BlockStateProperties.AGE_25) && preview.state().is(stands.getBlock()));
            if (preview == null || preview.cell().spot() != DeckSpot.BACK_LEFT || !same) {
                throw test.assertionException("Placed " + stands + " after previewing " + preview);
            }
            test.assertFalse(preview.outline(CollisionContext.empty()).isEmpty(), item + " has no outline");
            if (DeckRules.isDecoration(Block.byItem(item).defaultBlockState())) {
                decorations.add(item.toString());
            }
            DeckBlock block = block(test, ghast, DeckSpot.BACK_LEFT);
            for (int i = 0; i < 3; i++) {
                GhastDeck.tick(ghast);
            }
            test.assertFalse(block.isBroken(), item + " failed to tick");
            // It survives a save.
            CompoundTag saved = save(test, ghast);
            test.assertFalse(saved.isEmpty(), item + " failed to save");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.getInventory().clearContent();
            GhastDeck.takeBack(player, block);
            test.assertTrue(GhastDeck.deck(ghast).get(DeckSpot.BACK_LEFT) == null, item + " should be gone");
            test.assertTrue(player.getInventory().countItem(item) == 1, item + " should come back, but the player has "
                    + player.getInventory().getNonEquipmentItems().stream().filter(stack -> !stack.isEmpty()).toList());
        }
        SuperHappyGhast.LOGGER.info("{} block items can stand on the deck, {} of them in the gaps: {}", placed,
                decorations.size(), String.join(", ", decorations));
        test.assertTrue(placed > 700, "Only " + placed + " blocks could be placed");
        test.succeed();
    }

    @GameTest
    public void smallDecorationsFitBetweenBlocks(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        Player player = sneaker(test, ghast, Items.LANTERN);
        // Full blocks on every spot leave the gaps free, and the gaps don't affect seats.
        for (DeckSpot spot : DeckSpot.values()) {
            Item item = !spot.small() ? Items.GLASS : switch (spot) {
                case GAP_FRONT_LEFT -> Items.LANTERN;
                case GAP_FRONT_RIGHT -> Items.TORCH;
                case GAP_LEFT_FRONT -> Items.SKELETON_SKULL;
                case GAP_LEFT_BACK -> Items.FLOWER_POT;
                case GAP_BACK_LEFT -> Items.PLAYER_HEAD;
                case GAP_BACK_RIGHT -> Items.CANDLE;
                case GAP_RIGHT_BACK -> Items.POPPY;
                default -> Items.PIGLIN_HEAD;
            };
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 4));
            DeckPreview preview = GhastDeck.preview(player, InteractionHand.MAIN_HAND, ghast, topOf(ghast, spot));
            test.assertTrue(preview != null && preview.cell().spot() == spot, "Wrong preview for " + spot);
            test.assertTrue(place(player, ghast, item, topOf(ghast, spot)) == InteractionResult.SUCCESS,
                    item + " should go on " + spot);
            test.assertTrue(GhastDeck.preview(player, InteractionHand.MAIN_HAND, ghast, topOf(ghast, spot)) == null,
                    spot + " is taken, so it should have no preview");
            test.assertTrue(block(test, ghast, spot).state().is(Block.byItem(item)), "Wrong block on " + spot);
        }
        test.assertTrue(GhastSeats.isOpen(ghast, SeatChoice.FRONT), "The pilot's seat should stay open");
        // The skull looks at the player in front, and torches stand instead of leaning on a wall.
        test.assertTrue(block(test, ghast, DeckSpot.GAP_FRONT_RIGHT).state().is(Blocks.TORCH), "The torch should stand");

        // A plant goes into the pot, and both come back.
        withServerPlayer(test, ghast, potter -> {
            potter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DANDELION));
            use(potter, block(test, ghast, DeckSpot.GAP_LEFT_BACK));
        });
        DeckBlock pot = block(test, ghast, DeckSpot.GAP_LEFT_BACK);
        test.assertTrue(pot.state().is(Blocks.POTTED_DANDELION), "The dandelion should be in the pot");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.getInventory().clearContent();
        GhastDeck.takeBack(player, pot);
        test.assertTrue(player.getInventory().countItem(Items.FLOWER_POT) == 1
                && player.getInventory().countItem(Items.DANDELION) == 1, "The pot and the plant should come back");

        // A full block aimed at a gap goes to the spot beside it, which is taken here.
        test.assertTrue(place(player, ghast, Items.STONE, topOf(ghast, DeckSpot.GAP_LEFT_BACK))
                == InteractionResult.FAIL, "Stone should not fit in a gap");
        // A block in a gap can't turn into a larger one.
        test.assertFalse(test.getLevel().setBlockAndUpdate(new DeckCell(ghast, DeckSpot.GAP_LEFT_BACK).anchor(),
                Blocks.STONE.defaultBlockState()), "Nothing should put stone in a gap");
        test.succeed();
    }

    @GameTest
    public void theDeckFollowsTheDrawnBodyNotTheYaw(GameTestHelper test) {
        // An empty ghast's body lags its yaw. Here the yaw faces south and the body west (yaw 90).
        HappyGhast ghast = ghast(test, true);
        ghast.yBodyRot = 90.0F;
        Vec3 corner = GhastDeck.spotPosition(ghast, DeckSpot.FRONT_LEFT).subtract(ghast.position());
        // Facing west, the body's front is -x and its left is +z.
        Vec3 expected = new Vec3(-DeckSpot.EDGE, DeckSpot.TOP + 0.5, DeckSpot.EDGE);
        test.assertTrue(corner.distanceTo(expected) < 1.0E-6, "Front-left should follow the body: " + corner);

        Player player = sneaker(test, ghast, Items.CHEST);
        Vec3 aimed = ghast.position().add(-1.4, DeckSpot.TOP, 1.2);
        test.assertTrue(place(player, ghast, Items.CHEST, aimed) == InteractionResult.SUCCESS, "Placing failed");
        test.assertTrue(GhastDeck.deck(ghast).get(DeckSpot.FRONT_LEFT) != null,
                "Aiming at the body's front-left corner should place there");
        test.succeed();
    }

    @GameTest
    public void onlyAHarnessedGhastAndASneakingPlayerPlace(GameTestHelper test) {
        HappyGhast bare = ghast(test, false);
        Player player = sneaker(test, bare, Items.CHEST);
        test.assertTrue(place(player, bare, Items.CHEST, topOf(bare, DeckSpot.LEFT)) == InteractionResult.PASS,
                "A ghast without a harness has no deck");
        bare.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.HARNESS.white()));
        player.setShiftKeyDown(false);
        test.assertTrue(place(player, bare, Items.CHEST, topOf(bare, DeckSpot.LEFT)) == InteractionResult.PASS,
                "Without sneaking the click is left to boarding");
        test.assertTrue(GhastDeck.deck(bare).fixtures().isEmpty(), "Nothing should be placed");
        test.succeed();
    }

    @GameTest
    public void blocksAndRidersKeepEachOtherOffSeats(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        Player player = sneaker(test, ghast, Items.CHEST);
        place(player, ghast, Items.CHEST, topOf(ghast, DeckSpot.LEFT));
        test.assertFalse(GhastSeats.isOpen(ghast, SeatChoice.LEFT), "A chest on the left seat should block it");

        // A rider in the back seat blocks a chest there.
        Player rider = MockPlayers.survival(test);
        Vec3 behind = ghast.getBoundingBox().getCenter().add(0, -rider.getEyeHeight(), -4);
        rider.snapTo(behind.x, behind.y, behind.z, 0.0F, 0.0F);
        test.assertTrue(GhastSeats.board(ghast, rider), "Rider could not board the back seat");
        test.assertTrue(place(player, ghast, Items.CHEST, topOf(ghast, DeckSpot.BACK)) == InteractionResult.FAIL,
                "A chest should not go under a rider");

        // With the front taken and chests on the right, nobody else can board.
        place(player, ghast, Items.CHEST, topOf(ghast, DeckSpot.RIGHT));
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
        put(test, ghast, DeckSpot.FRONT_LEFT, Blocks.CHEST);
        put(test, ghast, DeckSpot.FRONT_RIGHT, Blocks.ENDER_CHEST);
        withServerPlayer(test, ghast, player -> {
            DeckBlock chest = block(test, ghast, DeckSpot.FRONT_LEFT);
            test.assertTrue(use(player, chest).consumesAction(), "Opening failed");
            test.assertTrue(player.containerMenu instanceof ChestMenu, "A chest menu should open");
            test.assertTrue(player.containerMenu.stillValid(player), "The menu should stay open");
            player.containerMenu.getSlot(0).set(new ItemStack(Items.DIAMOND, 5));
            test.assertTrue(chest.entity() instanceof Container container
                    && container.getItem(0).is(Items.DIAMOND) && container.getItem(0).getCount() == 5,
                    "The chest should store the diamonds");
            // Carried out of reach, the menu closes.
            Vec3 near = ghast.position();
            ghast.setPos(near.add(0.0, 20.0, 0.0));
            test.assertFalse(player.containerMenu.stillValid(player), "The menu should close out of reach");
            ghast.setPos(near);
            player.closeContainer();

            player.getEnderChestInventory().setItem(0, new ItemStack(Items.EMERALD));
            use(player, block(test, ghast, DeckSpot.FRONT_RIGHT));
            test.assertTrue(player.containerMenu instanceof ChestMenu menu
                    && menu.getSlot(0).getItem().is(Items.EMERALD), "The ender chest should show the player's own");
        });
        test.succeed();
    }

    @GameTest
    public void craftingTablesCraft(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        put(test, ghast, DeckSpot.FRONT_LEFT, Blocks.CRAFTING_TABLE);
        withServerPlayer(test, ghast, player -> {
            use(player, block(test, ghast, DeckSpot.FRONT_LEFT));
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
        put(test, ghast, DeckSpot.BACK, Blocks.FURNACE);
        if (!(block(test, ghast, DeckSpot.BACK).entity() instanceof Container furnace)) {
            throw test.assertionException("The furnace should have a container");
        }
        furnace.setItem(0, new ItemStack(Items.RAW_IRON));
        furnace.setItem(1, new ItemStack(Items.COAL));
        test.runAfterDelay(5, () -> {
            test.assertTrue(block(test, ghast, DeckSpot.BACK).state().getValue(BlockStateProperties.LIT),
                    "The furnace should burn");
            var synced = GhastDeck.deck(ghast).get(DeckSpot.BACK);
            test.assertTrue(synced != null && synced.state().getValue(BlockStateProperties.LIT),
                    "Clients should see it burn");
            ghast.setPos(ghast.position().add(0.0, 1.0, 0.0));
        });
        test.succeedWhen(() -> test.assertTrue(furnace.getItem(2).is(Items.IRON_INGOT), "No ingot yet"));
    }

    @GameTest
    public void itemsWorkOnBlocksAndChangeThem(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        put(test, ghast, DeckSpot.LEFT, Blocks.CAULDRON);
        put(test, ghast, DeckSpot.RIGHT, Blocks.OAK_LOG);
        put(test, ghast, DeckSpot.BACK, Blocks.TNT);
        withServerPlayer(test, ghast, player -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
            use(player, block(test, ghast, DeckSpot.LEFT));
            BlockState cauldron = block(test, ghast, DeckSpot.LEFT).state();
            test.assertTrue(cauldron.is(Blocks.WATER_CAULDRON) && cauldron.getValue(LayeredCauldronBlock.LEVEL) == 3,
                    "The cauldron should fill, but is " + cauldron);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
            use(player, block(test, ghast, DeckSpot.RIGHT));
            test.assertTrue(block(test, ghast, DeckSpot.RIGHT).state().is(Blocks.STRIPPED_OAK_LOG),
                    "The axe should strip the log");
            // TNT is only for show.
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
            use(player, block(test, ghast, DeckSpot.BACK));
            test.assertTrue(block(test, ghast, DeckSpot.BACK).state().is(Blocks.TNT), "TNT should not light");
            // A block used on a deck block has nowhere to go.
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE, 3));
            test.assertFalse(use(player, block(test, ghast, DeckSpot.RIGHT)).consumesAction(),
                    "Nothing should place beside a deck block");
            test.assertTrue(player.getMainHandItem().getCount() == 3, "The stone should not be used up");
        });
        test.succeed();
    }

    @GameTest(maxTicks = 60)
    public void scheduledTicksRun(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        Player placer = sneaker(test, ghast, Items.STONE_BUTTON);
        test.assertTrue(place(placer, ghast, Items.STONE_BUTTON, topOf(ghast, DeckSpot.LEFT))
                == InteractionResult.SUCCESS, "A button should stand on the ghast");
        withServerPlayer(test, ghast, player -> use(player, block(test, ghast, DeckSpot.LEFT)));
        test.assertTrue(block(test, ghast, DeckSpot.LEFT).state().getValue(ButtonBlock.POWERED),
                "The button should be pressed");
        test.runAfterDelay(25, () -> {
            test.assertFalse(block(test, ghast, DeckSpot.LEFT).state().getValue(ButtonBlock.POWERED),
                    "The button should come back up");
            test.succeed();
        });
    }

    @GameTest
    public void breakingABlockDropsItAtTheGhast(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        put(test, ghast, DeckSpot.LEFT, Blocks.BARREL);
        if (block(test, ghast, DeckSpot.LEFT).entity() instanceof Container barrel) {
            barrel.setItem(3, new ItemStack(Items.APPLE, 6));
        }
        withServerPlayer(test, ghast, player -> test.assertTrue(
                player.gameMode.destroyBlock(block(test, ghast, DeckSpot.LEFT).anchor()), "Breaking failed"));
        test.assertTrue(GhastDeck.deck(ghast).fixtures().isEmpty(), "The barrel should be gone");
        test.runAfterDelay(1, () -> {
            test.assertTrue(dropped(test, Items.BARREL) == 1, "The barrel should drop");
            test.assertTrue(dropped(test, Items.APPLE) == 6, "Its contents should drop");
            test.succeed();
        });
    }

    @GameTest
    public void takingAChestBackDropsItsContents(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        Player player = sneaker(test, ghast, Items.CHEST);
        put(test, ghast, DeckSpot.BACK_RIGHT, Blocks.CHEST);
        DeckBlock chest = block(test, ghast, DeckSpot.BACK_RIGHT);
        if (chest.entity() instanceof Container container) {
            container.setItem(0, new ItemStack(Items.GOLD_INGOT, 7));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.getInventory().clearContent();
        GhastDeck.takeBack(player, chest);
        test.assertTrue(GhastDeck.deck(ghast).get(DeckSpot.BACK_RIGHT) == null, "The chest should be gone");
        test.assertTrue(player.getInventory().countItem(Items.CHEST) == 1, "The chest should come back");
        test.runAfterDelay(1, () -> {
            int gold = dropped(test, Items.GOLD_INGOT);
            test.assertTrue(gold == 7, "The contents should drop, found " + gold);
            test.succeed();
        });
    }

    @GameTest
    public void blocksAndContentsDropOnDeath(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        put(test, ghast, DeckSpot.LEFT, Blocks.CHEST);
        put(test, ghast, DeckSpot.BACK, Blocks.GLASS);
        if (block(test, ghast, DeckSpot.LEFT).entity() instanceof Container container) {
            container.setItem(0, new ItemStack(Items.APPLE, 3));
        }
        ghast.kill(test.getLevel());
        test.runAfterDelay(1, () -> {
            test.assertTrue(dropped(test, Items.CHEST) == 1, "The chest should drop");
            test.assertTrue(dropped(test, Items.GLASS) == 1, "The glass should drop");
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
        put(test, ghast, DeckSpot.FRONT_LEFT, Blocks.SMOKER);
        if (block(test, ghast, DeckSpot.FRONT_LEFT).entity() instanceof Container container) {
            container.setItem(0, new ItemStack(Items.BEEF, 9));
        }
        CompoundTag tag = save(test, ghast);
        ghast.discard();
        tag.remove("UUID");
        HappyGhast loaded = load(test, tag);
        DeckBlock smoker = block(test, loaded, DeckSpot.FRONT_LEFT);
        test.assertTrue(smoker.state().is(Blocks.SMOKER), "The smoker should load");
        test.assertTrue(smoker.entity() instanceof Container container && container.getItem(0).is(Items.BEEF)
                && container.getItem(0).getCount() == 9, "Its beef should load");
        // Saving twice without a tick in between keeps the contents.
        HappyGhast again = load(test, save(test, loaded));
        test.assertTrue(block(test, again, DeckSpot.FRONT_LEFT).entity() instanceof Container container
                && container.getItem(0).getCount() == 9, "Its beef should load again");
        test.succeed();
    }

    @GameTest
    public void chestsFromEarlierVersionsKeepTheirContents(GameTestHelper test) {
        CompoundTag tag;
        try {
            tag = TagParser.parseCompoundFully("""
                    {"fabric:attachments":{
                      "superhappyghast:deck":{LEFT:{type:"superhappyghast:chest",
                        item:{id:"minecraft:trapped_chest",count:1},facing:1}},
                      "superhappyghast:deck_storage":{LEFT:[{id:"minecraft:emerald",count:12}]}}}""");
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new IllegalStateException(e);
        }
        HappyGhast ghast = ghast(test, true);
        CompoundTag whole = save(test, ghast);
        ghast.discard();
        whole.remove("UUID");
        whole.merge(tag);
        DeckBlock chest = block(test, load(test, whole), DeckSpot.LEFT);
        test.assertTrue(chest.state().is(Blocks.TRAPPED_CHEST)
                && chest.state().getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.EAST,
                "The old chest should load facing left, but is " + chest.state());
        test.assertTrue(chest.entity() instanceof ChestBlockEntity container
                && container.getItem(0).is(Items.EMERALD) && container.getItem(0).getCount() == 12,
                "Its emeralds should load");
        test.succeed();
    }

    @GameTest
    public void cellsAreEmptyWithoutABlock(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        for (DeckSpot spot : DeckSpot.values()) {
            DeckCell cell = new DeckCell(ghast, spot);
            DeckCell found = DeckCell.at(test.getLevel(), cell.anchor());
            test.assertTrue(cell.equals(found), "The anchor of " + spot + " should lead back to it, not " + found);
            test.assertTrue(test.getLevel().getBlockState(cell.anchor()).isAir(), "An empty spot should be air");
        }
        BlockPos nowhere = new BlockPos(12, DeckCell.ANCHOR_Y, 12);
        test.assertFalse(test.getLevel().setBlockAndUpdate(nowhere, Blocks.STONE.defaultBlockState()),
                "Nothing can be built outside the cells");
        test.assertTrue(GhastDeck.deck(ghast) == Deck.EMPTY, "Nothing should be placed");
        test.succeed();
    }
}
