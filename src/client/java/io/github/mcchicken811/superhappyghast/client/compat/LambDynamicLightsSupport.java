package io.github.mcchicken811.superhappyghast.client.compat;

import com.mojang.serialization.MapCodec;
import dev.lambdaurora.lambdynlights.api.DynamicLightsContext;
import dev.lambdaurora.lambdynlights.api.DynamicLightsInitializer;
import dev.lambdaurora.lambdynlights.api.entity.luminance.EntityLuminance;
import dev.lambdaurora.lambdynlights.api.item.ItemLightSourceManager;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;

/**
 * Lights the world around a Happy Ghast with the blocks on its deck when LambDynamicLights is installed. That mod
 * creates this class. Without it, only the ghast and its riders brighten.
 */
public final class LambDynamicLightsSupport implements DynamicLightsInitializer {
    /** Creates the support. */
    public LambDynamicLightsSupport() {}

    @Override
    public void onInitializeDynamicLights(DynamicLightsContext context) {
        context.entityLightSourceManager().onRegisterEvent().register(
                registry -> registry.register(EntityTypes.HAPPY_GHAST, DeckLuminance.INSTANCE));
    }

    private enum DeckLuminance implements EntityLuminance {
        INSTANCE;

        private static final EntityLuminance.Type TYPE = EntityLuminance.Type.register(
                Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "deck"), MapCodec.unit(INSTANCE));

        @Override
        public EntityLuminance.Type type() {
            return TYPE;
        }

        @Override
        public int getLuminance(ItemLightSourceManager items, Entity entity) {
            return entity instanceof HappyGhast ghast ? DeckBlocks.of(ghast).light() : 0;
        }
    }
}
