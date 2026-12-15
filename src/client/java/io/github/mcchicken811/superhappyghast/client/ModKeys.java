package io.github.mcchicken811.superhappyghast.client;

import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

/** The mod's own group in the controls screen, which holds all its keys. */
final class ModKeys {
    /** The group, named by {@code key.category.superhappyghast.happy_ghast}. */
    static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "happy_ghast"));

    private ModKeys() {}
}
