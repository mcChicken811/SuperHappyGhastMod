package io.github.mcchicken811.superhappyghast.form;

import com.mojang.serialization.Codec;
import io.github.mcchicken811.superhappyghast.ChargedDragonFireball;
import io.github.mcchicken811.superhappyghast.ChargedFireball;
import io.github.mcchicken811.superhappyghast.SoulFireball;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.PowerParticleOption;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * The look and attack of a Happy Ghast. Feeding enough of a form's food turns the ghast into that form.
 *
 * <p>Each form owns its food, its feeding particle and the projectile it fires, so a new form needs no changes
 * elsewhere in the server code. Its textures live in the client.
 */
public enum GhastForm implements StringRepresentable {
    /** The vanilla look. Fires charged fireballs. Snow blocks turn a ghast back into this form. */
    NORMAL("normal", Items.SNOW_BLOCK, ParticleTypes.FLAME, ChargedFireball::new),
    /** A skeletal ghast with blue eyes and mouth. Fires soul fireballs. Fed bone blocks. */
    BONE("bone", Items.BONE_BLOCK, ParticleTypes.SOUL_FIRE_FLAME, SoulFireball::new),
    /** A black ghast with purple eyes and mouth. Fires dragon fireballs that leave dragon's breath. */
    DRAGON("dragon", Items.DRAGON_BREATH, PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0F),
            ChargedDragonFireball::new);

    /** Saves forms by name. */
    public static final Codec<GhastForm> CODEC = StringRepresentable.fromEnum(GhastForm::values);

    /** Sends forms by index. */
    public static final StreamCodec<ByteBuf, GhastForm> STREAM_CODEC =
            ByteBufCodecs.idMapper(index -> values()[index], Enum::ordinal);

    private final String name;
    private final Item food;
    private final ParticleOptions feedParticle;
    private final ShotFactory shot;

    GhastForm(String name, Item food, ParticleOptions feedParticle, ShotFactory shot) {
        this.name = name;
        this.food = food;
        this.feedParticle = feedParticle;
        this.shot = shot;
    }

    /**
     * Finds the form a food item leads to.
     *
     * @param stack the item being fed
     * @return the form, or null when the item does not transform a ghast
     */
    public static @Nullable GhastForm transformedBy(ItemStack stack) {
        for (GhastForm form : values()) {
            if (stack.is(form.food)) {
                return form;
            }
        }
        return null;
    }

    /**
     * Returns the item that leads to this form.
     *
     * @return the food item
     */
    public Item food() {
        return food;
    }

    /**
     * Returns the particle shown when feeding toward this form and during the transformation into it.
     *
     * @return the particle
     */
    public ParticleOptions feedParticle() {
        return feedParticle;
    }

    /**
     * Returns how this form creates its projectile.
     *
     * @return the shot factory
     */
    public ShotFactory shot() {
        return shot;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
