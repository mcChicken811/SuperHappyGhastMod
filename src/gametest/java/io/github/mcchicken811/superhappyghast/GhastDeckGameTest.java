package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.deck.DeckFixture;
import io.github.mcchicken811.superhappyghast.deck.DeckFixtureTypes;
import io.github.mcchicken811.superhappyghast.deck.DeckSpot;
import io.github.mcchicken811.superhappyghast.deck.DeckStorage;
import io.github.mcchicken811.superhappyghast.deck.GhastDeck;
import io.github.mcchicken811.superhappyghast.seat.GhastSeats;
import io.github.mcchicken811.superhappyghast.seat.SeatChoice;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.List;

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
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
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

    private static InteractionResult use(Player player, HappyGhast ghast, Vec3 aimed) {
        return GhastDeck.interact(player, InteractionHand.MAIN_HAND, ghast, aimed);
    }

    @GameTest
    public void sneakUsingAChestPlacesItOnTheAimedSpot(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        Player player = sneaker(test, ghast, Items.CHEST);
        // Aim a little off the corner: the nearest spot wins.
        test.assertTrue(use(player, ghast, topOf(ghast, 1.2, 1.1)) == InteractionResult.SUCCESS, "Placing failed");
        DeckFixture fixture = GhastDeck.deck(ghast).get(DeckSpot.FRONT_LEFT);
        test.assertTrue(fixture != null && fixture.type() == DeckFixtureTypes.CHEST, "No chest on the front-left corner");
        test.assertTrue(fixture != null && fixture.facing() == 0, "The chest should face the player in front");
        test.assertTrue(player.getMainHandItem().getCount() == 3, "Placing should use one chest");

        // Trapped and ender chests place too. Other items and the pilot's seat don't.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TRAPPED_CHEST));
        use(player, ghast, topOf(ghast, DeckSpot.FRONT_RIGHT));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.ENDER_CHEST));
        use(player, ghast, topOf(ghast, DeckSpot.BACK_LEFT));
        DeckFixture ender = GhastDeck.deck(ghast).get(DeckSpot.BACK_LEFT);
        test.assertTrue(GhastDeck.deck(ghast).get(DeckSpot.FRONT_RIGHT) != null
                && ender != null && ender.type() == DeckFixtureTypes.ENDER_CHEST,
                "Trapped and ender chests should place");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CHEST));
        test.assertTrue(use(player, ghast, topOf(ghast, 0.0, 1.5)) == InteractionResult.FAIL,
                "The pilot's seat at the front middle takes no chest");
        test.assertTrue(use(player, ghast, topOf(ghast, DeckSpot.FRONT_LEFT)) == InteractionResult.FAIL,
                "A taken spot takes no second chest");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT));
        test.assertTrue(use(player, ghast, topOf(ghast, DeckSpot.BACK)) == InteractionResult.PASS,
                "Dirt is not a deck fixture");
        test.assertTrue(GhastDeck.deck(ghast).fixtures().size() == 3, "Expected three fixtures");
        test.succeed();
    }

    @GameTest
    public void theDeckFollowsTheDrawnBodyNotTheYaw(GameTestHelper test) {
        // An empty ghast's body lags its yaw. Here the yaw faces south and the body west (yaw 90).
        HappyGhast ghast = ghast(test, true);
        ghast.yBodyRot = 90.0F;
        Vec3 corner = GhastDeck.spotPosition(ghast, DeckSpot.FRONT_LEFT).subtract(ghast.position());
        // Facing west, the body's front is -x and its left is +z.
        Vec3 expected = new Vec3(-DeckSpot.EDGE, DeckSpot.TOP + GhastDeck.HEIGHT / 2.0, DeckSpot.EDGE);
        test.assertTrue(corner.distanceTo(expected) < 1.0E-6, "Front-left should follow the body: " + corner);

        Player player = sneaker(test, ghast, Items.CHEST);
        Vec3 aimed = ghast.position().add(-1.4, DeckSpot.TOP, 1.2);
        test.assertTrue(use(player, ghast, aimed) == InteractionResult.SUCCESS, "Placing failed");
        test.assertTrue(GhastDeck.deck(ghast).get(DeckSpot.FRONT_LEFT) != null,
                "Aiming at the body's front-left corner should place there");
        test.succeed();
    }

    @GameTest
    public void onlyAHarnessedGhastAndASneakingPlayerPlace(GameTestHelper test) {
        HappyGhast bare = ghast(test, false);
        Player player = sneaker(test, bare, Items.CHEST);
        test.assertTrue(use(player, bare, topOf(bare, DeckSpot.LEFT)) == InteractionResult.PASS,
                "A ghast without a harness has no deck");
        bare.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.HARNESS.white()));
        player.setShiftKeyDown(false);
        test.assertTrue(use(player, bare, topOf(bare, DeckSpot.LEFT)) == InteractionResult.PASS,
                "Without sneaking the click is left to boarding");
        test.assertTrue(GhastDeck.deck(bare).fixtures().isEmpty(), "Nothing should be placed");
        test.succeed();
    }

    @GameTest
    public void chestsAndRidersKeepEachOtherOffSeats(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        Player player = sneaker(test, ghast, Items.CHEST);
        use(player, ghast, topOf(ghast, DeckSpot.LEFT));
        test.assertFalse(GhastSeats.isOpen(ghast, SeatChoice.LEFT), "A chest on the left seat should block it");

        // A rider in the back seat blocks a chest there.
        Player rider = test.makeMockPlayer(GameType.SURVIVAL);
        Vec3 behind = ghast.getBoundingBox().getCenter().add(0, -rider.getEyeHeight(), -4);
        rider.snapTo(behind.x, behind.y, behind.z, 0.0F, 0.0F);
        test.assertTrue(GhastSeats.board(ghast, rider), "Rider could not board the back seat");
        test.assertTrue(use(player, ghast, topOf(ghast, DeckSpot.BACK)) == InteractionResult.FAIL,
                "A chest should not go under a rider");

        // With the front taken and chests on the right, nobody else can board.
        use(player, ghast, topOf(ghast, DeckSpot.RIGHT));
        Player pilot = test.makeMockPlayer(GameType.SURVIVAL);
        test.assertTrue(pilot.startRiding(ghast, true, false), "Pilot should take the open front seat");
        test.assertTrue(GhastSeats.seatOf(ghast, pilot) == SeatChoice.FRONT, "Pilot should sit in front");
        Player extra = test.makeMockPlayer(GameType.SURVIVAL);
        test.assertFalse(extra.startRiding(ghast), "No open seat should be left");
        test.succeed();
    }

    @GameTest
    public void chestsStoreItemsAndEnderChestsOpenThePlayersOwn(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        ServerPlayer player = test.makeMockServerPlayerInLevel();
        try {
            Vec3 front = GhastFrame.toWorld(ghast, new Vec3(0.0, 2.0, 4.0));
            player.snapTo(front.x, front.y, front.z, 180.0F, 0.0F);
            ghast.setAttached(GhastDeck.DECK, GhastDeck.deck(ghast)
                    .with(DeckSpot.FRONT_LEFT, new DeckFixture(DeckFixtureTypes.CHEST, new ItemStack(Items.CHEST), 0))
                    .with(DeckSpot.FRONT_RIGHT,
                            new DeckFixture(DeckFixtureTypes.ENDER_CHEST, new ItemStack(Items.ENDER_CHEST), 0)));

            // Clicking the chest itself, not the top behind it, opens it.
            Vec3 onChest = GhastDeck.spotPosition(ghast, DeckSpot.FRONT_LEFT);
            test.assertTrue(use(player, ghast, onChest) == InteractionResult.SUCCESS, "Opening failed");
            test.assertTrue(player.containerMenu instanceof ChestMenu, "A chest menu should open");
            player.containerMenu.getSlot(0).set(new ItemStack(Items.DIAMOND, 5));
            List<ItemStack> stored = GhastDeck.storage(ghast).get(DeckSpot.FRONT_LEFT, 27);
            test.assertTrue(stored.getFirst().is(Items.DIAMOND) && stored.getFirst().getCount() == 5,
                    "The chest should store the diamonds");
            player.closeContainer();

            player.getEnderChestInventory().setItem(0, new ItemStack(Items.EMERALD));
            use(player, ghast, GhastDeck.spotPosition(ghast, DeckSpot.FRONT_RIGHT));
            test.assertTrue(player.containerMenu instanceof ChestMenu menu
                    && menu.getSlot(0).getItem().is(Items.EMERALD), "The ender chest should show the player's own");
            player.closeContainer();

            // Clicking the top away from any chest leaves the click to boarding.
            test.assertTrue(use(player, ghast, topOf(ghast, 0.0, -1.0)) == InteractionResult.PASS,
                    "A click beside the chests should pass");
        } finally {
            test.getLevel().getServer().getPlayerList().remove(player);
        }
        test.succeed();
    }

    @GameTest
    public void takingAChestBackDropsItsContents(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        Player player = sneaker(test, ghast, Items.CHEST);
        use(player, ghast, topOf(ghast, DeckSpot.BACK_RIGHT));
        ghast.setAttached(GhastDeck.STORAGE, DeckStorage.EMPTY.with(DeckSpot.BACK_RIGHT,
                List.of(new ItemStack(Items.GOLD_INGOT, 7))));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.getInventory().clearContent();
        test.assertTrue(use(player, ghast, topOf(ghast, DeckSpot.BACK_RIGHT)) == InteractionResult.SUCCESS,
                "Removing failed");
        test.assertTrue(GhastDeck.deck(ghast).get(DeckSpot.BACK_RIGHT) == null, "The chest should be gone");
        test.assertTrue(player.getInventory().countItem(Items.CHEST) == 1, "The chest should come back");
        test.runAfterDelay(1, () -> {
            int gold = test.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem)
                    .filter(stack -> stack.is(Items.GOLD_INGOT)).mapToInt(ItemStack::getCount).sum();
            test.assertTrue(gold == 7, "The contents should drop, found " + gold);
            test.succeed();
        });
    }

    @GameTest
    public void chestsAndContentsDropOnDeath(GameTestHelper test) {
        HappyGhast ghast = ghast(test, true);
        Player player = sneaker(test, ghast, Items.CHEST);
        use(player, ghast, topOf(ghast, DeckSpot.LEFT));
        ghast.setAttached(GhastDeck.STORAGE, DeckStorage.EMPTY.with(DeckSpot.LEFT,
                List.of(new ItemStack(Items.APPLE, 3))));
        ghast.kill(test.getLevel());
        test.runAfterDelay(1, () -> {
            var items = test.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).toList();
            test.assertTrue(items.stream().anyMatch(stack -> stack.is(Items.CHEST)), "The chest should drop");
            test.assertTrue(items.stream().filter(stack -> stack.is(Items.APPLE)).mapToInt(ItemStack::getCount).sum()
                    == 3, "Its contents should drop");
            test.succeed();
        });
    }
}
