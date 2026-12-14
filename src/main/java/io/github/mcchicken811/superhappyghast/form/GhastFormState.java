package io.github.mcchicken811.superhappyghast.form;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A Happy Ghast's form, its feeding streak and any transformation in progress. Instances are immutable.
 *
 * @param form the current form
 * @param streakForm the form the current feeding streak leads to
 * @param streak how many of that form's food the ghast has eaten in a row
 * @param transformTo the form being changed into, meaningful only while transforming
 * @param transformStart the game time the transformation started, or {@link #NOT_TRANSFORMING}
 */
public record GhastFormState(GhastForm form, GhastForm streakForm, int streak, GhastForm transformTo,
        long transformStart) {
    /** Consecutive feeds of one food that trigger a transformation. */
    public static final int FEEDS_TO_TRANSFORM = 64;

    /** Length of the transformation, in ticks. The form changes halfway through. */
    public static final int TRANSFORM_TICKS = 60;

    /** Marks a ghast that is not transforming. */
    public static final long NOT_TRANSFORMING = -1L;

    /** A normal ghast with no streak. */
    public static final GhastFormState DEFAULT =
            new GhastFormState(GhastForm.NORMAL, GhastForm.NORMAL, 0, GhastForm.NORMAL, NOT_TRANSFORMING);

    /** Saves the state with the ghast. */
    public static final Codec<GhastFormState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GhastForm.CODEC.fieldOf("form").forGetter(GhastFormState::form),
            GhastForm.CODEC.fieldOf("streak_form").forGetter(GhastFormState::streakForm),
            Codec.INT.fieldOf("streak").forGetter(GhastFormState::streak),
            GhastForm.CODEC.fieldOf("transform_to").forGetter(GhastFormState::transformTo),
            Codec.LONG.fieldOf("transform_start").forGetter(GhastFormState::transformStart)
    ).apply(instance, GhastFormState::new));

    /** Sends the state to clients, which need the form and the transformation timing. */
    public static final StreamCodec<ByteBuf, GhastFormState> STREAM_CODEC = StreamCodec.composite(
            GhastForm.STREAM_CODEC, GhastFormState::form,
            GhastForm.STREAM_CODEC, GhastFormState::streakForm,
            ByteBufCodecs.VAR_INT, GhastFormState::streak,
            GhastForm.STREAM_CODEC, GhastFormState::transformTo,
            ByteBufCodecs.VAR_LONG, GhastFormState::transformStart,
            GhastFormState::new);

    /**
     * Reports whether a transformation is running.
     *
     * @return true from the start of a transformation until it finishes
     */
    public boolean transforming() {
        return transformStart != NOT_TRANSFORMING;
    }

    /**
     * Checks whether a food toward a form would do anything.
     *
     * @param food the form the food leads to
     * @return false while transforming, or when the ghast already has, or is becoming, that form
     */
    public boolean accepts(GhastForm food) {
        return !transforming() && food != form;
    }

    /**
     * Records one feed toward a form. Switching foods restarts the streak.
     *
     * @param food the form the food leads to
     * @param gameTime the current game time, used if the feed starts a transformation
     * @return the new state, transforming if the streak reached {@link #FEEDS_TO_TRANSFORM}
     */
    public GhastFormState fed(GhastForm food, long gameTime) {
        int count = food == streakForm ? streak + 1 : 1;
        if (count >= FEEDS_TO_TRANSFORM) {
            return new GhastFormState(form, food, 0, food, gameTime);
        }
        return new GhastFormState(form, food, count, transformTo, transformStart);
    }

    /**
     * Records a feed of a food that leads to no form, which breaks the streak.
     *
     * @return the state with no streak
     */
    public GhastFormState streakBroken() {
        return new GhastFormState(form, form, 0, transformTo, transformStart);
    }

    /**
     * Returns how far the streak is toward a transformation.
     *
     * @return the fraction of {@link #FEEDS_TO_TRANSFORM} eaten, from 0 to 1
     */
    public float streakProgress() {
        return Math.min(streak, FEEDS_TO_TRANSFORM) / (float) FEEDS_TO_TRANSFORM;
    }

    /**
     * Returns how far the transformation has run.
     *
     * @param gameTime the current game time
     * @param partialTick the fraction of the current tick, for smooth rendering
     * @return a value from 0 to 1, or 0 when not transforming
     */
    public float transformProgress(long gameTime, float partialTick) {
        if (!transforming()) {
            return 0.0F;
        }
        float elapsed = (gameTime - transformStart) + partialTick;
        return Math.clamp(elapsed / TRANSFORM_TICKS, 0.0F, 1.0F);
    }

    /**
     * Returns the extra body yaw of the transformation's full turn. It eases in and out.
     *
     * @param gameTime the current game time
     * @param partialTick the fraction of the current tick
     * @return degrees from 0 to 360
     */
    public float spinDegrees(long gameTime, float partialTick) {
        float t = transformProgress(gameTime, partialTick);
        return 360.0F * t * t * (3.0F - 2.0F * t);
    }

    /**
     * Advances the transformation to the given time.
     *
     * @param gameTime the current game time
     * @return the state with the new form from halfway on, and without a transformation once it ends
     */
    public GhastFormState advancedTo(long gameTime) {
        if (!transforming()) {
            return this;
        }
        long elapsed = gameTime - transformStart;
        if (elapsed >= TRANSFORM_TICKS) {
            return new GhastFormState(transformTo, streakForm, streak, transformTo, NOT_TRANSFORMING);
        }
        if (elapsed >= TRANSFORM_TICKS / 2 && form != transformTo) {
            return new GhastFormState(transformTo, streakForm, streak, transformTo, transformStart);
        }
        return this;
    }
}
