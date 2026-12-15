package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.mcchicken811.superhappyghast.GhastFrame;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.flight.FlyPayload;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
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
import net.minecraft.util.Mth;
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
    private static final RenderStateDataKey<Rockets> ROCKETS =
            RenderStateDataKey.create(() -> SuperHappyGhast.MOD_ID + ":rockets");
    private static final Rockets NONE = new Rockets(0.0F, 0.0F);
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "textures/entity/ghast_rocket.png");

    // As an elytra rocket pulls its player: some speed at once, and half the gap to the full speed, every tick.
    private static final double PUSH = 0.1;
    private static final double PULL = 0.5;
    // Share of a turn made each tick, by the push and by the drawn rockets.
    private static final float TURN = 0.3F;
    // The model is about 1.6 blocks long at size 1.
    private static final float SIZE = 1.5F;
    // From a rocket's middle to its nozzle, in blocks.
    private static final double NOZZLE = 0.7 * SIZE;
    private static final int SPARKS = 2;
    private static final double SPARK_SPEED = 0.35;

    // Client thread only. Each boosting ghast's rockets.
    private static final Map<HappyGhast, Burn> BURNS = new WeakHashMap<>();

    private GhastRocketsClient() {}

    static void register() {
        GhastRockets.setPilotClient(new GhastRockets.PilotClient() {
            @Override
            public boolean supported() {
                return ClientPlayNetworking.canSend(FlyPayload.TYPE);
            }

            @Override
            public boolean burning(HappyGhast ghast) {
                return isBurning(ghast);
            }

            @Override
            public void start(HappyGhast ghast, int duration) {
                Float angle = GhastRockets.movementAngle(ghast, ghast.getDeltaMovement());
                BURNS.put(ghast, new Burn(null, duration, angle != null ? angle : 0.0F));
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
     * Returns how large a ghast's rockets are drawn this tick.
     *
     * @param ghast the ghast
     * @return 0 without rockets to 1 when fully out
     */
    public static double drawnSize(HappyGhast ghast) {
        Burn burn = BURNS.get(ghast);
        return burn == null ? 0.0 : RocketBoost.mounted(burn.elapsed, burn.duration);
    }

    /**
     * Returns the forward speed a ghast's rockets add in fly mode.
     *
     * @param ghast the ghast
     * @return blocks per tick, 0 without a boost
     */
    static double flySpeed(HappyGhast ghast) {
        return isBurning(ghast) ? GhastRockets.FLY_SPEED : 0.0;
    }

    /**
     * Pushes a ghast in hover mode, before vanilla moves it. The push keeps to the plane of the left and right faces
     * and follows the pilot's keys within it.
     *
     * @param ghast the ghast this client's player may be piloting
     * @param input the pilot's movement in the ghast's frame: left, up and forward
     */
    public static void pushHovering(HappyGhast ghast, Vec3 input) {
        Burn burn = BURNS.get(ghast);
        if (burn == null || !burn.burning() || ghast.getControllingPassenger() != Minecraft.getInstance().player) {
            return;
        }
        if (Math.hypot(input.y, input.z) > 1.0E-3) {
            burn.target = RocketBoost.angleOf(input.y, input.z);
        }
        Vec3 direction = direction(ghast, turnToward(burn.angle, burn.target));
        Vec3 movement = ghast.getDeltaMovement();
        ghast.setDeltaMovement(movement.add(direction.scale(PUSH))
                .add(direction.scale(GhastRockets.HOVER_SPEED).subtract(movement).scale(PULL)));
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
            if (burn != null && FlightControls.flies(ghast)) {
                burn.target = 0.0F;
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
            burn.target = boost.angle();
        }
        if (burn == null) {
            return;
        }
        burn.tick();
        if (burn.burning()) {
            spray(ghast, burn.angle);
        }
    }

    private static void spray(HappyGhast ghast, float angle) {
        Vec3 back = direction(ghast, angle).scale(-1.0);
        Vec3 moved = ghast.position().subtract(ghast.xo, ghast.yo, ghast.zo);
        RandomSource random = ghast.getRandom();
        for (Vec3 mount : GhastRockets.MOUNTS) {
            Vec3 nozzle = GhastFrame.toWorld(ghast, mount).add(back.scale(NOZZLE));
            for (int i = 0; i < SPARKS; i++) {
                // Spread along the tick's path, so a fast ghast leaves an even trail.
                Vec3 at = nozzle.subtract(moved.scale((double) i / SPARKS));
                ghast.level().addParticle(ParticleTypes.FIREWORK, at.x, at.y, at.z,
                        back.x * SPARK_SPEED + random.nextGaussian() * 0.04,
                        back.y * SPARK_SPEED + random.nextGaussian() * 0.04,
                        back.z * SPARK_SPEED + random.nextGaussian() * 0.04);
            }
        }
    }

    /**
     * Copies a ghast's rockets into its render state.
     *
     * @param ghast the ghast
     * @param state its render state
     * @param partialTick the frame's partial tick
     */
    public static void extract(HappyGhast ghast, HappyGhastRenderState state, float partialTick) {
        Burn burn = BURNS.get(ghast);
        // Render states can be reused, so write the value every frame. The last tick's count is elapsed - 1.
        state.setData(ROCKETS, burn == null ? NONE : new Rockets(Mth.rotLerp(partialTick, burn.lastAngle, burn.angle),
                (float) RocketBoost.mounted(burn.elapsed - 1.0 + partialTick, burn.duration)));
    }

    // The world direction of an angle in the plane of the left and right faces.
    private static Vec3 direction(HappyGhast ghast, float angle) {
        double radians = Math.toRadians(angle);
        Vec3 ahead = new Vec3(0.0, Math.sin(radians), Math.cos(radians));
        return GhastFrame.toWorld(ghast, ahead).subtract(GhastFrame.toWorld(ghast, Vec3.ZERO)).normalize();
    }

    private static float turnToward(float from, float to) {
        return from + Mth.wrapDegrees(to - from) * TURN;
    }

    private static LayerDefinition rocketModel() {
        MeshDefinition mesh = new MeshDefinition();
        // Points toward -z, the way the ghast's model faces, centred on its middle.
        mesh.getRoot().addOrReplaceChild("rocket", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5F, -3.5F, -9.0F, 7.0F, 7.0F, 18.0F)
                .texOffs(0, 25).addBox(-2.5F, -2.5F, -12.0F, 5.0F, 5.0F, 3.0F)
                .texOffs(16, 25).addBox(-1.5F, -1.5F, -14.0F, 3.0F, 3.0F, 2.0F)
                .texOffs(26, 25).addBox(-0.5F, -0.5F, -15.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(0, 33).addBox(-4.0F, -4.0F, -8.5F, 8.0F, 8.0F, 2.0F)
                .texOffs(0, 33).addBox(-4.0F, -4.0F, 6.0F, 8.0F, 8.0F, 2.0F)
                .texOffs(20, 33).addBox(-2.5F, -2.5F, 9.0F, 5.0F, 5.0F, 2.0F), PartPose.ZERO);
        for (int fin = 0; fin < 4; fin++) {
            mesh.getRoot().addOrReplaceChild("fin" + fin, CubeListBuilder.create()
                    .texOffs(34, 33).addBox(-0.5F, -7.5F, 4.0F, 1.0F, 4.0F, 6.0F),
                    PartPose.rotation(0.0F, 0.0F, (float) (Math.PI / 4.0 + fin * Math.PI / 2.0)));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** One boost, counted in this client's ticks. */
    private static final class Burn {
        /** When the server started another player's boost, which tells boosts apart, or null for this player's own. */
        final @Nullable Long startedAt;
        final int duration;
        int elapsed;
        float lastAngle;
        float angle;
        float target;

        Burn(@Nullable Long startedAt, int duration, float angle) {
            this.startedAt = startedAt;
            this.duration = duration;
            lastAngle = angle;
            this.angle = angle;
            target = angle;
        }

        boolean burning() {
            return elapsed < duration;
        }

        void tick() {
            elapsed++;
            lastAngle = angle;
            angle = turnToward(angle, target);
        }
    }

    private record Rockets(float angle, float size) {}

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
            @Nullable Rockets rockets = state.getData(ROCKETS);
            if (rockets == null || rockets.size <= 0.0F) {
                return;
            }
            for (Vec3 mount : GhastRockets.MOUNTS) {
                poseStack.pushPose();
                // Model x is the ghast's left, y is down from the origin, and -z is its face.
                poseStack.translate(mount.x, MODEL_ORIGIN - mount.y, -mount.z);
                poseStack.rotateDegrees(Axis.XP, -rockets.angle);
                float size = rockets.size * SIZE;
                poseStack.scale(size, size, size);
                collector.submitModel(rocket, Unit.INSTANCE, poseStack, TEXTURE, lightCoords,
                        OverlayTexture.NO_OVERLAY, state.outlineColor);
                poseStack.popPose();
            }
        }
    }
}
