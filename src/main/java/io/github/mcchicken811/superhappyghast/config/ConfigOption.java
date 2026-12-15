package io.github.mcchicken811.superhappyghast.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import java.util.Optional;

/**
 * Describes options in the config file. It stays apart from {@link ModConfig}, whose codec is built from the option
 * classes that use this.
 */
public final class ConfigOption {
    private ConfigOption() {}

    /**
     * Describes an option that may be left out of the file, but is always written, so a new file lists every option.
     *
     * @param codec the option's values
     * @param name its name in the file
     * @param defaultValue its value when left out
     * @param <T> the type of value
     * @return the option's codec
     */
    public static <T> MapCodec<T> of(Codec<T> codec, String name, T defaultValue) {
        return codec.optionalFieldOf(name).xmap(value -> value.orElse(defaultValue), Optional::of);
    }
}
