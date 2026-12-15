package io.github.mcchicken811.superhappyghast.flee;

import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Tells a client the server's flee rules, when it joins and whenever they are reloaded.
 *
 * @param rules the rules
 */
public record FleeRulesPayload(FleeRules rules) implements CustomPacketPayload {
    /** Channel for the server's flee rules. Clients without the mod do not receive them. */
    public static final Type<FleeRulesPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "flee_rules"));

    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE,
                FleeRules.STREAM_CODEC.map(FleeRulesPayload::new, FleeRulesPayload::rules).cast());
    }

    @Override
    public Type<FleeRulesPayload> type() {
        return TYPE;
    }
}
