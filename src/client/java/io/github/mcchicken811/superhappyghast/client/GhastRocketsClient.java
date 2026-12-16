package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.mcchicken811.superhappyghast.GhastFrame;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import io.github.mcchicken811.superhappyghast.inertia.GhastInertia;
import io.github.mcchicken811.superhappyghast.rocket.AimRocketsPayload;
import io.github.mcchicken811.superhappyghast.rocket.GhastRockets;
import io.github.mcchicken811.superhappyghast.rocket.RocketBoost;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.animal.ghast.HappyGhastModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.HappyGhastRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HappyGhastRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The client's side of rocket boosts: pushes the ghast this player pilots in hover mode, draws the rockets on every
 * boosting ghast, and sprays sparks out behind them.
 *
 * <p>Each boost runs on this client's own count of ticks, never on the game time the server started it at. While the
 * server lags, the two clocks can be seconds apart, which would hide the rockets or end the boost before it began.
 */
public final class GhastRocketsClient {
    private static final RenderStateDataKey<Float> ROCKET_ANGLE =
            RenderStateDataKey.create(() -> SuperHappyGhast.MOD_ID + ":rockets");
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "textures/entity/ghast_rocket.png");

    // As an elytra rocket pulls its player: some speed at once, and half the gap to the full speed, every tick.
    private static final double PUSH = 0.1;
    private static final double PULL = 0.5;
    // The model is 15 pixels long, so this makes it about a block and a half.
    private static final float SIZE = 1.56F;
    // From a rocket's middle to the end of its fuse, in blocks.
    private static final double FUSE_END = 8.0 / 16.0 * SIZE;
    private static final int SPARKS = 2;
    private static final double SPARK_SPEED = 0.35;

    // Client thread only. Each boosting ghast's rockets.
    private static final Map<HappyGhast, Burn> BURNS = new WeakHashMap<>();

    private GhastRocketsClient() {}

    static void register() {
        GhastRockets.setPilotClient(new GhastRockets.PilotClient() {
            @Override
            public boolean supported() {
                return ClientPlayNetworking.canSend(AimRocketsPayload.TYPE);
            }

            @Override
            public boolean burning(HappyGhast ghast) {
                return isBurning(ghast);
            }

            @Override
            public void start(HappyGhast ghast, int duration) {
                float angle = FlightControls.flies(ghast) ? 0.0F : pilotsAngle();
                BURNS.put(ghast, new Burn(null, duration, angle));
                // Goes out before the use of the rockets that starts the server's side.
                ClientPlayNetworking.send(new AimRocketsPayload(angle));
            }
        });
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (type == EntityTypes.HAPPY_GHAST && renderer instanceof HappyGhastRenderer ghastRenderer) {
                helper.register(new RocketLayer(ghastRenderer));
            }
        });
    }

    /**
     * Returns whether a ghast's rockets burn, by this client's count.
     *
     * @param ghast the ghast
     * @return true during a boost
     */
    public static boolean isBurning(HappyGhast ghast) {
        Burn burn = BURNS.get(ghast);
        return burn != null && burn.burning();
    }

    /**
     * Returns the speed a ghast's rockets add in fly mode.
     *
     * @param ghast the ghast
     * @return blocks per tick along the rockets in the ghast's frame, zero without a boost
     */
    static Vec3 flyPush(HappyGhast ghast) {
        Burn burn = BURNS.get(ghast);
        return burn != null && burn.burning() ? localDirection(burn.angle).scale(GhastRockets.FLY_SPEED) : Vec3.ZERO;
    }

    /**
     * Pushes a ghast along its rockets in hover mode, before vanilla moves it.
     *
     * @param ghast the ghast this client's player may be piloting
     */
    public static void pushHovering(HappyGhast ghast) {
        Burn burn = BURNS.get(ghast);
        if (burn == null || !burn.burning() || ghast.getControllingPassenger() != Minecraft.getInstance().player) {
            return;
        }
        Vec3 direction = direction(ghast, burn.angle);
        Vec3 movement = ghast.getDeltaMovement();
        Vec3 change = direction.scale(PUSH).add(direction.scale(GhastRockets.HOVER_SPEED).subtract(movement).scale(PULL));
        ghast.setDeltaMovement(movement.add(change.scale(1.0 / GhastInertia.handling(ghast).slowdown())));
    }

    /**
     * Advances a boosting ghast's rockets and sprays their sparks. Called every tick for every ghast, after it moved.
     *
     * @param ghast the ghast
     */
    public static void tick(HappyGhast ghast) {
        LocalPlayer player = Minecraft.getInstance().player;
        Burn burn = BURNS.get(ghast);
        if (player != null && GhastFlight.pilotedMount(player) == ghast) {
            // This player's boosts start with the key press, so what the server says about them is old news.
            if (burn != null && (burn.startedAt != null || !burn.burning())) {
                BURNS.remove(ghast);
                return;
            }
        } else {
            RocketBoost boost = ghast.getAttached(GhastRockets.BOOST);
            if (boost == null) {
                BURNS.remove(ghast);
                return;
            }
            // Keep a burned-out one until the server removes it, so it doesn't start over.
            if (burn == null || !Long.valueOf(boost.startedAt()).equals(burn.startedAt)) {
                burn = new Burn(boost.startedAt(), boost.duration(), boost.angle());
                BURNS.put(ghast, burn);
            }
        }
        if (burn == null) {
            return;
        }
        burn.elapsed++;
        if (burn.burning()) {
            spray(ghast, burn.angle);
        }
    }

    private static void spray(HappyGhast ghast, float angle) {
        Vec3 back = direction(ghast, angle).scale(-1.0);
        Vec3 moved = ghast.position().subtract(ghast.xo, ghast.yo, ghast.zo);
        RandomSource random = ghast.getRandom();
        for (Vec3 mount : GhastRockets.MOUNTS) {
            Vec3 fuse = GhastFrame.toWorld(ghast, mount).add(back.scale(FUSE_END));
            for (int i = 0; i < SPARKS; i++) {
                // Spread along the tick's path, so a fast ghast leaves an even trail.
                Vec3 at = fuse.subtract(moved.scale((double) i / SPARKS));
                ghast.level().addParticle(ParticleTypes.FIREWORK, at.x, at.y, at.z,
                        back.x * SPARK_SPEED + random.nextGaussian() * 0.04,
                        back.y * SPARK_SPEED + random.nextGaussian() * 0.04,
                        back.z * SPARK_SPEED + random.nextGaussian() * 0.04);
            }
        }
    }

    /**
     * Copies a ghast's rockets into its render state. They are there or not, with nothing in between.
     *
     * @param ghast the ghast
     * @param state its render state
     */
    public static void extract(HappyGhast ghast, HappyGhastRenderState state) {
        Burn burn = BURNS.get(ghast);
        // Render states can be reused, so write the value every frame.
        state.setData(ROCKET_ANGLE, burn != null && burn.burning() ? burn.angle : Float.NaN);
    }

    // Where the pilot's keys and look point now. Read from the keys, because the player's own input is a tick old.
    private static float pilotsAngle() {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null) {
            return 0.0F;
        }
        int ahead = (client.options.keyUp.isDown() ? 1 : 0) - (client.options.keyDown.isDown() ? 1 : 0);
        int rise = (client.options.keyJump.isDown() ? 1 : 0) - (RiderControls.isDescending(player) ? 1 : 0);
        return RocketBoost.angleFor(ahead, rise, player.getXRot());
    }

    // The world direction of an angle in the plane of the left and right faces.
    private static Vec3 direction(HappyGhast ghast, float angle) {
        return GhastFrame.toWorld(ghast, localDirection(angle)).subtract(GhastFrame.toWorld(ghast, Vec3.ZERO))
                .normalize();
    }

    private static Vec3 localDirection(float angle) {
        double radians = Math.toRadians(angle);
        return new Vec3(0.0, Math.sin(radians), Math.cos(radians));
    }

    // Vanilla's rocket sprite in three dimensions, pixel for pixel: a 3 by 3 tube 8 long, a cap stepping from 5 to 3 to 1
    // pixel wide, and a fuse. It points toward -z, the way the ghast's model faces.
    private static LayerDefinition rocketModel() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("rocket", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.5F, -1.5F, -3.0F, 3.0F, 3.0F, 8.0F)
                .texOffs(0, 11).addBox(-2.5F, -2.5F, -5.0F, 5.0F, 5.0F, 2.0F)
                .texOffs(14, 11).addBox(-1.5F, -1.5F, -6.0F, 3.0F, 3.0F, 1.0F)
                .texOffs(22, 11).addBox(-0.5F, -0.5F, -7.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(14, 15).addBox(-0.5F, -0.5F, 5.0F, 1.0F, 1.0F, 3.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 32, 32);
    }

    /** One boost, counted in this client's ticks. */
    private static final class Burn {
        /** When the server started another player's boost, which tells boosts apart, or null for this player's own. */
        final @Nullable Long startedAt;
        final int duration;
        final float angle;
        int elapsed;

        Burn(@Nullable Long startedAt, int duration, float angle) {
            this.startedAt = startedAt;
            this.duration = duration;
            this.angle = angle;
        }

        boolean burning() {
            return elapsed < duration;
        }
    }

    private static final class RocketLayer extends RenderLayer<HappyGhastRenderState, HappyGhastModel> {
        // The model's origin sits this far above the feet, with +y pointing down.
        private static final float MODEL_ORIGIN = 1.501F;

        private final Model<Unit> rocket;

        RocketLayer(RenderLayerParent<HappyGhastRenderState, HappyGhastModel> parent) {
            super(parent);
            ModelPart root = rocketModel().bakeRoot();
            rocket = new Model.Simple(root, RenderTypes::entityCutout);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords,
                HappyGhastRenderState state, float yRot, float xRot) {
            float angle = state.getDataOrDefault(ROCKET_ANGLE, Float.NaN);
            if (Float.isNaN(angle)) {
                return;
            }
            for (Vec3 mount : GhastRockets.MOUNTS) {
                poseStack.pushPose();
                // Model x is the ghast's left, y is down from the origin, and -z is its face.
                poseStack.translate(mount.x, MODEL_ORIGIN - mount.y, -mount.z);
                poseStack.rotateDegrees(Axis.XP, -angle);
                poseStack.scale(SIZE, SIZE, SIZE);
                collector.submitModel(rocket, Unit.INSTANCE, poseStack, TEXTURE, lightCoords,
                        OverlayTexture.NO_OVERLAY, state.outlineColor);
                poseStack.popPose();
            }
        }
    }
}
