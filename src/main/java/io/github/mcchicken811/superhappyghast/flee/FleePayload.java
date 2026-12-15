package io.github.mcchicken811.superhappyghast.flee;

import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;

/**
 * The pilot's flee state. The pilot's client sends it every tick while fleeing, and once when it stops. Vanilla's
 * vehicle packet carries the movement itself.
 *
 * @param fleeing whether the pilot is fleeing
 * @param attitude the ghast's attitude, from its body frame to the world
 * @param throttle 1 forward, -1 backward, 0 cruising
 * @param boost whether the boost is held
 */
public record FleePayload(boolean fleeing, Quaternionfc attitude, int throttle, boolean boost)
        implements CustomPacketPayload {
    /** Stops fleeing. */
    public static final FleePayload STOP = new FleePayload(false, new Quaternionf(), 0, false);

    /** Channel advertised by servers that support flee mode. */
    public static final Type<FleePayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "flee"));

    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, StreamCodec.composite(
                ByteBufCodecs.BOOL, FleePayload::fleeing,
                ByteBufCodecs.QUATERNIONF, FleePayload::attitude,
                ByteBufCodecs.VAR_INT, FleePayload::throttle,
                ByteBufCodecs.BOOL, FleePayload::boost,
                FleePayload::new));
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (request, context) ->
                GhastFlee.request(context.player(), request));
    }

    @Override
    public Type<FleePayload> type() {
        return TYPE;
    }
}
