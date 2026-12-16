package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.mcchicken811.superhappyghast.GhastFrame;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.deck.DeckBlock;
import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckGrid;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import io.github.mcchicken811.superhappyghast.deck.GhastDeck;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.model.animal.ghast.HappyGhastModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.HappyGhastRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HappyGhastRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.SortedSet;

/**
 * Draws the blocks on Happy Ghasts' decks as they look in the world, with their block entities' own renderers, lights
 * the ghast with the light they give off, and lets the crosshair aim at them.
 */
public final class GhastDeckClient {
    private static final RenderStateDataKey<List<DrawnBlock>> DECK =
            RenderStateDataKey.create(() -> SuperHappyGhast.MOD_ID + ":deck");
    private static final Matrix4fc IDENTITY = new Matrix4f();
    // Any fixed number: it picks one look for blocks whose models vary at random.
    private static final long MODEL_SEED = 42L;
    private static final int TRANSLUCENT = 1;
    // Room around the crosshair's ray for a ghast that moves between ticks, in blocks.
    private static final double NEAR = 1.0;
    private static final double SAME_POINT = 1.0E-3;

    // Client thread only. What vanilla's crosshair hit, while it aims at a ghast's top face.
    private static @Nullable HitResult behindTopFace;

    private GhastDeckClient() {}

    static void register() {
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (type == EntityTypes.HAPPY_GHAST && renderer instanceof HappyGhastRenderer ghastRenderer) {
                helper.register(new DeckLayer(ghastRenderer));
            }
        });
    }

    /**
     * Copies a ghast's deck blocks into its render state.
     *
     * @param ghast the ghast
     * @param state its render state
     * @param partialTick the frame's partial tick
     */
    public static void extract(HappyGhast ghast, HappyGhastRenderState state, float partialTick) {
        List<DrawnBlock> drawn = new ArrayList<>();
        DeckBlocks blocks = DeckBlocks.of(ghast);
        for (DeckBlock block : blocks.all()) {
            Set<Direction> hidden = hiddenFaces(blocks, block);
            int crack = crack(block.anchor());
            drawn.add(new DrawnBlock(block.cell(), extractModel(block.state(), hidden),
                    extractEntity(ghast, block, partialTick), LightCoordsUtil.pack(block.state().getLightEmission(), 0),
                    crack, crack < 0 ? List.of() : modelParts(block.state(), hidden)));
        }
        state.setData(DECK, drawn);
        // Vanilla pushes an empty ghast's goggles up onto its head, through anything standing at the front.
        state.isRidden |= drawn.stream().anyMatch(block -> block.cell.getZ() >= DeckGrid.MAX && block.cell.getY() >= 0
                && block.cell.getY() <= 1 && block.cell.getX() >= DeckGrid.MIN && block.cell.getX() <= DeckGrid.MAX);
    }

    // Faces against another block or the ghast's body, as chunks leave them out. Panes of glass would show them.
    private static Set<Direction> hiddenFaces(DeckBlocks blocks, DeckBlock block) {
        Set<Direction> hidden = EnumSet.noneOf(Direction.class);
        for (Direction direction : Direction.values()) {
            BlockPos beside = block.cell().relative(direction);
            BlockState neighbour = DeckGrid.isBody(beside) ? Blocks.DIRT.defaultBlockState() : blocks.stateAt(beside);
            if (!neighbour.isAir() && !Block.shouldRenderFace(block.state(), neighbour, direction)) {
                hidden.add(direction);
            }
        }
        return hidden;
    }

    // As chunks draw the block. Vanilla's own models for blocks on entities would draw a chest twice, because they
    // stand in for its block entity.
    private static BlockModelRenderState extractModel(BlockState state, Set<Direction> hidden) {
        BlockModelRenderState model = new BlockModelRenderState();
        if (state.getRenderShape() == RenderShape.MODEL) {
            Minecraft minecraft = Minecraft.getInstance();
            BlockStateModel shape = minecraft.getModelManager().getBlockStateModelSet().get(state);
            // Vanilla's material flag for models with see-through parts.
            model.setupModel(IDENTITY, shape.hasMaterialFlag(TRANSLUCENT)).addAll(modelParts(state, hidden));
            for (BlockTintSource tint : minecraft.getBlockColors().getTintSources(state)) {
                model.tintLayers().add(tint.color(state));
            }
            model.blockLightCoords = state.emissiveRendering() ? LightCoordsUtil.FULL_BRIGHT
                    : LightCoordsUtil.pack(state.getLightEmission(), 0);
        }
        return model;
    }

    private static List<BlockStateModelPart> modelParts(BlockState state, Set<Direction> hidden) {
        List<BlockStateModelPart> parts = new ArrayList<>();
        if (state.getRenderShape() == RenderShape.MODEL) {
            Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state)
                    .collectParts(RandomSource.create(MODEL_SEED), parts);
            if (!hidden.isEmpty()) {
                parts.replaceAll(part -> new PartlyHidden(part, hidden));
            }
        }
        return parts;
    }

    // How far a player has got breaking a block, from 0 to 9, or -1 if nobody is.
    private static int crack(BlockPos anchor) {
        ClientLevel level = Minecraft.getInstance().level;
        SortedSet<BlockDestructionProgress> breaking =
                level != null ? level.destructionProgress().get(anchor.asLong()) : null;
        return breaking != null && !breaking.isEmpty() ? breaking.last().getProgress() : -1;
    }

    private static @Nullable BlockEntityRenderState extractEntity(HappyGhast ghast, DeckBlock block,
            float partialTick) {
        BlockEntity entity = block.entity();
        if (entity == null) {
            return null;
        }
        Minecraft minecraft = Minecraft.getInstance();
        BlockEntityRenderer<BlockEntity, BlockEntityRenderState> renderer =
                minecraft.getBlockEntityRenderDispatcher().getRenderer(entity);
        if (renderer == null) {
            return null;
        }
        Vec3 camera = block.region().fromWorld(minecraft.gameRenderer.mainCamera().position());
        BlockEntityRenderState state = renderer.createRenderState();
        renderer.extractRenderState(entity, state, partialTick, camera, null);
        return state;
    }

    /**
     * Returns the block light on an entity, raised by the deck blocks of the ghast it is or rides. Every renderer and
     * shader pack lights an entity from this, so they need nothing else to show it.
     *
     * @param entity the entity
     * @param light the block light where it is
     * @return the light to draw it in, from 0 to 15
     */
    public static int blockLight(Entity entity, int light) {
        HappyGhast ghast = entity instanceof HappyGhast self ? self
                : entity.getVehicle() instanceof HappyGhast mount ? mount : null;
        // One block away, as the light of a placed block falls.
        return ghast == null ? light : Math.max(light, DeckBlocks.of(ghast).light() - 1);
    }

    /**
     * Returns a hit on the nearest block on a ghast along the crosshair, or with a block in hand on a ghast's top face,
     * if it is nearer than what the crosshair hit. In the pilot's third-person view, their own ghast is searched along
     * the camera's line of sight instead of from their eyes, as far as their hands reach. In fly mode that view has the
     * ghast behind the cross, so clicks go past it to the world, as shots do.
     *
     * @param player this client's player
     * @param camera the camera entity
     * @param partialTick the frame's partial tick
     * @param current what vanilla's crosshair hit
     * @return the hit in the ghast's region, or null to keep {@code current}
     */
    public static @Nullable HitResult pick(LocalPlayer player, Entity camera, float partialTick, HitResult current) {
        behindTopFace = null;
        double range = player.blockInteractionRange();
        Vec3 from = camera.getEyePosition(partialTick);
        PilotPick.Sight sight = PilotPick.sight();
        HappyGhast own = sight != null && player.getVehicle() instanceof HappyGhast mount ? mount : null;
        if (sight != null && own != null && !FlightControls.inFlyMode()) {
            BlockHitResult hit = clipOwn(player, own, sight, from, range, partialTick);
            if (hit != null) {
                behindTopFace = isTopFace(player.level(), hit) ? current : null;
                return hit;
            }
        }
        Vec3 to = from.add(camera.getViewVector(partialTick).scale(range));
        AABB ray = new AABB(from, to);
        Set<HappyGhast> ghasts = new LinkedHashSet<>(DeckBlocks.near(player.level(), ray.inflate(NEAR)));
        boolean building = GhastDeck.isBuilding(player);
        if (building) {
            ghasts.addAll(player.level().getEntities(EntityTypes.HAPPY_GHAST, ray.inflate(NEAR), GhastDeck::canBuildOn));
        }
        if (own != null) {
            ghasts.remove(own);
        }
        if (ghasts.isEmpty()) {
            return null;
        }
        double nearest = Math.min(range * range, limit(current, from, to, ghasts));
        BlockHitResult best = null;
        for (HappyGhast ghast : ghasts) {
            BlockHitResult hit = GhastDeck.clip(ghast, from, to, ghast.getPosition(partialTick),
                    GhastFrame.rotation(ghast, partialTick), CollisionContext.of(camera), building);
            if (hit == null) {
                continue;
            }
            double distance = new DeckRegion(ghast).toLocal(hit.getLocation()).distanceToSqr(GhastFrame.toLocal(ghast,
                    from, ghast.getPosition(partialTick), GhastFrame.rotation(ghast, partialTick)));
            if (distance < nearest) {
                nearest = distance;
                best = hit;
            }
        }
        if (best != null && isTopFace(player.level(), best)) {
            behindTopFace = current;
        }
        return best;
    }

    // What the crosshair covers on the pilot's own ghast, if they can reach it and nothing in the world is in front.
    private static @Nullable BlockHitResult clipOwn(LocalPlayer player, HappyGhast ghast, PilotPick.Sight sight,
            Vec3 eyes, double range, float partialTick) {
        Vec3 position = ghast.getPosition(partialTick);
        Quaterniond rotation = GhastFrame.rotation(ghast, partialTick);
        BlockHitResult hit = GhastDeck.clip(ghast, sight.camera(), sight.covered(), position, rotation,
                CollisionContext.of(player), GhastDeck.isBuilding(player));
        return hit != null && new DeckRegion(ghast).toLocal(hit.getLocation())
                .closerThan(GhastFrame.toLocal(ghast, eyes, position, rotation), range) ? hit : null;
    }

    // How far the crosshair reaches, squared. Vanilla stops at the ghasts' upright hit boxes, even out of reach, but
    // clip compares with their bodies as they are drawn.
    private static double limit(HitResult current, Vec3 from, Vec3 to, Set<HappyGhast> ghasts) {
        double distance = current.getLocation().distanceToSqr(from);
        if (current instanceof EntityHitResult entity && entity.getEntity() instanceof HappyGhast ghast
                && ghasts.contains(ghast)) {
            return Double.MAX_VALUE;
        }
        if (current.getType() == HitResult.Type.MISS && ghasts.stream().anyMatch(ghast ->
                ghast.getBoundingBox().clip(from, to).filter(hit ->
                        Math.abs(hit.distanceToSqr(from) - distance) < SAME_POINT).isPresent())) {
            return Double.MAX_VALUE;
        }
        return distance;
    }

    private static boolean isTopFace(Level level, BlockHitResult hit) {
        DeckRegion region = DeckRegion.at(level, hit.getBlockPos());
        return region != null && DeckGrid.isBody(region.cell(hit.getBlockPos()));
    }

    /**
     * Returns what the crosshair would hit without the top face of a ghast, which is only there for building.
     *
     * @param aimed what the crosshair hit
     * @return the same, unless it is a top face
     */
    public static @Nullable HitResult behindTopFace(@Nullable HitResult aimed) {
        Level level = Minecraft.getInstance().level;
        return behindTopFace != null && level != null && aimed instanceof BlockHitResult hit && isTopFace(level, hit)
                ? behindTopFace : aimed;
    }

    /**
     * Moves a pose from a block's position in a ghast's region to where it is on the ghast, for drawing the crosshair's outline.
     *
     * @param poseStack the pose, at the camera
     * @param pos the outlined block
     * @param camera the camera's position
     * @return false if the position isn't a deck block, leaving the pose alone
     */
    public static boolean moveToBlock(PoseStack poseStack, BlockPos pos, Vec3 camera) {
        Minecraft minecraft = Minecraft.getInstance();
        DeckRegion region = minecraft.level != null ? DeckRegion.at(minecraft.level, pos) : null;
        if (region == null) {
            return false;
        }
        float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        HappyGhast ghast = region.ghast();
        Quaterniond rotation = GhastFrame.rotation(ghast, partialTick);
        Vec3 corner = ghast.getPosition(partialTick)
                .add(GhastFrame.fromFeet(ghast, region.toLocal(Vec3.atLowerCornerOf(pos)), rotation)).subtract(camera);
        poseStack.translate(corner.x, corner.y, corner.z);
        poseStack.rotateAround(new Quaternionf(rotation), 0.0F, 0.0F, 0.0F);
        // Plants stand in the middle of their cell, not shifted at random.
        Vec3 shift = ghast.level().getBlockState(pos).getOffset(pos);
        poseStack.translate(-shift.x, -shift.y, -shift.z);
        return true;
    }

    // A model without some of its faces.
    private record PartlyHidden(BlockStateModelPart part, Set<Direction> hidden) implements BlockStateModelPart {
        @Override
        public List<BakedQuad> getQuads(@Nullable Direction direction) {
            return direction != null && hidden.contains(direction) ? List.of() : part.getQuads(direction);
        }

        @Override
        public boolean useAmbientOcclusion() {
            return part.useAmbientOcclusion();
        }

        @Override
        public Material.Baked particleMaterial() {
            return part.particleMaterial();
        }

        @Override
        public int materialFlags() {
            return part.materialFlags();
        }
    }

    private record DrawnBlock(BlockPos cell, BlockModelRenderState model, @Nullable BlockEntityRenderState entity,
            int light, int crack, List<BlockStateModelPart> crackedParts) {}

    private static final class DeckLayer extends RenderLayer<HappyGhastRenderState, HappyGhastModel> {
        // The model's origin sits this far above the feet, with +y pointing down.
        private static final float MODEL_ORIGIN = 1.501F;

        DeckLayer(RenderLayerParent<HappyGhastRenderState, HappyGhastModel> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords,
                HappyGhastRenderState state, float yRot, float xRot) {
            List<DrawnBlock> deck = state.getData(DECK);
            if (state.isBaby || deck == null) {
                return;
            }
            for (DrawnBlock block : deck) {
                poseStack.pushPose();
                // The model already turns with the drawn body, the frame the deck uses, so blocks move with it frame
                // by frame. Model x is the ghast's left, y is down from the origin, and -z is its face.
                poseStack.translate(0.0F, MODEL_ORIGIN, 0.0F);
                poseStack.rotateDegrees(Axis.XP, 180.0F);
                poseStack.translate(block.cell.getX(), block.cell.getY() + DeckGrid.TOP, block.cell.getZ());
                block.model.submit(poseStack, collector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
                if (!block.crackedParts.isEmpty()) {
                    // Strictly after the block, which Sodium would otherwise draw over them.
                    collector.order(1).submitBreakingBlockModel(poseStack, block.crackedParts, block.crack, false);
                }
                if (block.entity != null) {
                    block.entity.breakProgress = block.crack < 0 ? null
                            : new ModelFeatureRenderer.CrumblingOverlay(block.crack, poseStack.last());
                    block.entity.lightCoords = LightCoordsUtil.max(lightCoords, block.light);
                    Minecraft minecraft = Minecraft.getInstance();
                    minecraft.getBlockEntityRenderDispatcher().submit(block.entity, poseStack, collector,
                            minecraft.gameRenderer.gameRenderState().levelRenderState.cameraRenderState);
                }
                poseStack.popPose();
            }
        }
    }
}
