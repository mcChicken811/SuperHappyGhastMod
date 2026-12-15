package io.github.mcchicken811.superhappyghast.shield;

import com.mojang.serialization.Codec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The shields mounted on a ghast, by slot, with one entry per position including the mouth's, which stays empty. Empty slots hold {@link ItemStack#EMPTY}.
 *
 * <p>Changes go through {@link #with}, which returns a new value, so that setting it on the ghast syncs it to
 * clients.
 *
 * @param stacks one stack per slot, as numbered by {@link ShieldSide}
 */
public record ShieldMounts(List<ItemStack> stacks) {
    /** No shields. */
    public static final ShieldMounts EMPTY = new ShieldMounts(Collections.nCopies(ShieldSide.SLOTS, ItemStack.EMPTY));

    /** Saved with the ghast. */
    public static final Codec<ShieldMounts> CODEC =
            ItemStack.OPTIONAL_CODEC.listOf().xmap(ShieldMounts::new, ShieldMounts::stacks);

    /** Synced to every client that sees the ghast. */
    public static final StreamCodec<RegistryFriendlyByteBuf, ShieldMounts> STREAM_CODEC =
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(ShieldSide.SLOTS))
                    .map(ShieldMounts::new, ShieldMounts::stacks);

    /** Pads or trims to twelve positions, so saves from other versions still load. */
    public ShieldMounts {
        List<ItemStack> slots = new ArrayList<>(Collections.nCopies(ShieldSide.SLOTS, ItemStack.EMPTY));
        for (int i = 0; i < Math.min(stacks.size(), ShieldSide.SLOTS); i++) {
            slots.set(i, stacks.get(i));
        }
        stacks = Collections.unmodifiableList(slots);
    }

    /**
     * Returns a slot's shield.
     *
     * @param slot the slot
     * @return the shield, or an empty stack
     */
    public ItemStack get(int slot) {
        return stacks.get(slot);
    }

    /**
     * Returns these shields with one slot replaced.
     *
     * @param slot the slot
     * @param stack the new contents, or an empty stack
     * @return the new value
     */
    public ShieldMounts with(int slot, ItemStack stack) {
        List<ItemStack> copy = new ArrayList<>(stacks);
        copy.set(slot, stack);
        return new ShieldMounts(copy);
    }

    /**
     * Returns whether any shield is mounted.
     *
     * @return true if at least one slot holds a shield
     */
    public boolean any() {
        return stacks.stream().anyMatch(stack -> !stack.isEmpty());
    }
}
