package io.github.mcchicken811.superhappyghast.flight;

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
 * The pilot's fly mode state. The pilot's client sends it every tick in fly mode, and once on going back to
 * hovering. Vanilla's
 * vehicle packet carries the movement itself.
 *
 * @param flying true in fly mode, false to hover
 * @param attitude the ghast's attitude, from its body frame to the world
 * @param boost whether the ghast is boosting, which uses stamina
 */
public record FlyPayload(boolean flying, Quaternionfc attitude, boolean boost)
        implements CustomPacketPayload {
    /** Goes back to hovering. */
    public static final FlyPayload HOVER = new FlyPayload(false, new Quaternionf(), false);

    /** Channel advertised by servers that support fly mode. */
    public static final Type<FlyPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "fly"));

    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, StreamCodec.composite(
                ByteBufCodecs.BOOL, FlyPayload::flying,
                ByteBufCodecs.QUATERNIONF, FlyPayload::attitude,
                ByteBufCodecs.BOOL, FlyPayload::boost,
                FlyPayload::new));
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (request, context) ->
                GhastFlight.request(context.player(), request));
    }

    @Override
    public Type<FlyPayload> type() {
        return TYPE;
    }
}
