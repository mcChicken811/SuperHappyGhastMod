package io.github.mcchicken811.superhappyghast.deck;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/** A chest on the deck, storing 27 stacks in the vanilla chest menu. */
final class ChestFixtureType implements DeckFixtureType {
    private static final int SLOTS = 27;

    private final Identifier id;
    private final Predicate<ItemStack> items;

    ChestFixtureType(Identifier id, Predicate<ItemStack> items) {
        this.id = id;
        this.items = items;
    }

    @Override
    public Identifier id() {
        return id;
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return items.test(stack);
    }

    @Override
    public int storageSize() {
        return SLOTS;
    }

    @Override
    public void use(ServerPlayer player, HappyGhast ghast, DeckSpot spot, DeckFixture fixture) {
        DeckContainer chest = new DeckContainer(new SpotStorageContainer(ghast, spot, SLOTS), ghast, spot, fixture,
                SoundEvents.CHEST_OPEN, SoundEvents.CHEST_CLOSE);
        // A renamed chest keeps its name, as a placed block does.
        Component title = fixture.item().has(DataComponents.CUSTOM_NAME)
                ? fixture.item().getHoverName() : Component.translatable("container.chest");
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> ChestMenu.threeRows(id, inventory, chest),
                title));
    }
}
