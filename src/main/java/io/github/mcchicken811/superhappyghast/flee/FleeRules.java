package io.github.mcchicken811.superhappyghast.flee;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.mcchicken811.superhappyghast.config.ConfigOption;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Flee mode's configurable rules. The server decides them and tells each client, whose pilot predicts their effect.
 *
 * @param allowShooting whether a fleeing pilot can shoot fireballs
 * @param staminaDrainMultiplier how fast fleeing drains stamina: 1 is normal, 2 twice as fast, 0 not at all
 */
public record FleeRules(boolean allowShooting, double staminaDrainMultiplier) {
    /** Highest accepted drain multiplier. */
    public static final double MAX_DRAIN_MULTIPLIER = 100.0;

    /** No shooting, at the normal drain. */
    public static final FleeRules DEFAULT = new FleeRules(false, 1.0);

    /** Reads and writes the config file. */
    public static final Codec<FleeRules> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ConfigOption.of(Codec.BOOL, "allowShooting", DEFAULT.allowShooting).forGetter(FleeRules::allowShooting),
            ConfigOption.of(Codec.doubleRange(0.0, MAX_DRAIN_MULTIPLIER), "staminaDrainMultiplier",
                    DEFAULT.staminaDrainMultiplier).forGetter(FleeRules::staminaDrainMultiplier)).apply(instance, FleeRules::new));

    /** Tells clients the server's rules. */
    public static final StreamCodec<ByteBuf, FleeRules> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, FleeRules::allowShooting,
            ByteBufCodecs.DOUBLE, FleeRules::staminaDrainMultiplier,
            FleeRules::new);

    /**
     * Returns whether fleeing uses stamina at all. When it doesn't, even an exhausted ghast can flee, and its stamina
     * refills meanwhile.
     *
     * @return true unless the multiplier is 0
     */
    public boolean usesStamina() {
        return staminaDrainMultiplier > 0.0;
    }

    /**
     * Returns whether a ghast has the stamina to start fleeing.
     *
     * @param stamina its stamina from 0 to 1
     * @return true if it can start
     */
    public boolean canStart(double stamina) {
        return !usesStamina() || stamina >= FleeStamina.MIN_TO_START;
    }

    /**
     * Returns whether a fleeing ghast must stop.
     *
     * @param stamina its stamina
     * @return true when fleeing uses stamina and none is left
     */
    public boolean exhausted(FleeStamina stamina) {
        return usesStamina() && stamina.level() <= 0.0;
    }

    /**
     * Returns the stamina after one tick of fleeing.
     *
     * @param stamina the stamina before
     * @param cost the tick's normal cost
     * @param now the game time
     * @return the new stamina, unchanged and still refilling when fleeing uses none
     */
    public FleeStamina drain(FleeStamina stamina, double cost, long now) {
        return usesStamina() ? stamina.spend(cost * staminaDrainMultiplier, now) : stamina;
    }
}
