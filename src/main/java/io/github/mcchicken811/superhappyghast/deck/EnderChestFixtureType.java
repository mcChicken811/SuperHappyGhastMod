package io.github.mcchicken811.superhappyghast.deck;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** An ender chest on the deck. It opens the player's own ender chest, as a placed one does. */
final class EnderChestFixtureType implements DeckFixtureType {
    private final Identifier id;

    EnderChestFixtureType(Identifier id) {
        this.id = id;
    }

    @Override
    public Identifier id() {
        return id;
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return stack.is(Items.ENDER_CHEST);
    }

    @Override
    public void use(ServerPlayer player, HappyGhast ghast, DeckSpot spot, DeckFixture fixture) {
        DeckContainer enderChest = new DeckContainer(player.getEnderChestInventory(), ghast, spot, fixture,
                SoundEvents.ENDER_CHEST_OPEN, SoundEvents.ENDER_CHEST_CLOSE);
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> ChestMenu.threeRows(id, inventory, enderChest),
                Component.translatable("container.enderchest")));
        player.awardStat(Stats.OPEN_ENDERCHEST);
    }
}
