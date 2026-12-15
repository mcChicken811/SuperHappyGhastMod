package io.github.mcchicken811.superhappyghast.deck;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * The container behind a deck fixture's menu. It forwards to the fixture's items, plays its open and close sounds,
 * and closes the menu when the fixture is taken away, the ghast dies or the player moves out of reach.
 */
final class DeckContainer implements Container {
    private static final double REACH = 4.0;

    private final Container items;
    private final HappyGhast ghast;
    private final DeckSpot spot;
    private final DeckFixture fixture;
    private final SoundEvent openSound;
    private final SoundEvent closeSound;

    DeckContainer(Container items, HappyGhast ghast, DeckSpot spot, DeckFixture fixture, SoundEvent openSound,
            SoundEvent closeSound) {
        this.items = items;
        this.ghast = ghast;
        this.spot = spot;
        this.fixture = fixture;
        this.openSound = openSound;
        this.closeSound = closeSound;
    }

    @Override
    public int getContainerSize() {
        return items.getContainerSize();
    }

    @Override
    public boolean isEmpty() {
        return items.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.getItem(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        return items.removeItem(slot, count);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return items.removeItemNoUpdate(slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.setItem(slot, stack);
    }

    @Override
    public void setChanged() {
        items.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return ghast.isAlive() && GhastDeck.deck(ghast).get(spot) == fixture
                && player.isWithinEntityInteractionRange(ghast.getBoundingBox().expandTowards(0, 1, 0), REACH)
                && items.stillValid(player);
    }

    @Override
    public void startOpen(ContainerUser user) {
        items.startOpen(user);
        playSound(openSound);
    }

    @Override
    public void stopOpen(ContainerUser user) {
        items.stopOpen(user);
        playSound(closeSound);
    }

    @Override
    public void clearContent() {
        items.clearContent();
    }

    private void playSound(SoundEvent sound) {
        Vec3 at = GhastDeck.spotPosition(ghast, spot);
        ghast.level().playSound(null, at.x, at.y, at.z, sound, ghast.getSoundSource(), 0.5F,
                ghast.level().getRandom().nextFloat() * 0.1F + 0.9F);
    }
}
