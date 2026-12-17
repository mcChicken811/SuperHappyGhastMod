package io.github.mcchicken811.superhappyghast.deck;

import io.github.mcchicken811.superhappyghast.GhastFrame;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaterniond;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Makes the blocks on ghasts solid for players, mobs, dropped items and projectiles, and lets them act on who touches
 * them. {@link DeckTerrain} stops the blocks themselves at the world's.
 *
 * <p>Nobody stands on a ghast in fly mode, nor until it is level again, so its blocks aren't solid then. Projectiles
 * still hit them. A ghast's riders and the ghast itself never collide with its own blocks.
 */
public final class DeckCollision {
    private static final double EPSILON = 1.0E-5;
    // A block that has risen into someone's feet by less than this still carries them.
    private static final double SINKING = 0.25;
    // How much narrower the server takes blocks for a player's moves. Their client already collided with them, where it
    // saw the ghast.
    private static final double LENIENCE = 0.1;
    // As vanilla looks for players over a ghast's back.
    private static final double STANDING_MARGIN = 1.0;
    private static final double STANDING_HEIGHT = 2.0;

    private DeckCollision() {}

    /**
     * Returns the parts of blocks on ghasts that an entity collides with. Parts it is already inside don't hold it.
     *
     * @param level the level
     * @param source the entity, or null for anything
     * @param area where to look
     * @return upright boxes, empty at once when no ghast there carries a block
     */
    public static List<VoxelShape> colliders(Level level, @Nullable Entity source, AABB area) {
        List<HappyGhast> ghasts = DeckBlocks.near(level, area);
        if (ghasts.isEmpty()) {
            return List.of();
        }
        List<VoxelShape> colliders = new ArrayList<>();
        for (HappyGhast ghast : ghasts) {
            DeckPose pose = solidPose(ghast, source);
            if (pose == null) {
                continue;
            }
            AABB local = pose.toLocal(area);
            CollisionContext context = context(new DeckRegion(ghast), source);
            for (DeckBlock block : DeckBlocks.of(ghast).all()) {
                for (AABB part : block.solidParts(context)) {
                    if (part.intersects(local)) {
                        for (AABB box : held(pose.toWorld(part), source)) {
                            if (box.intersects(area)) {
                                colliders.add(Shapes.create(box));
                            }
                        }
                    }
                }
            }
        }
        return colliders;
    }

    // The boxes of one part as they hold an entity.
    private static List<AABB> held(List<AABB> boxes, @Nullable Entity source) {
        if (source == null) {
            return boxes;
        }
        AABB inside = source.getBoundingBox().deflate(EPSILON);
        double feet = source.getBoundingBox().minY;
        List<AABB> held = boxes;
        if (boxes.stream().anyMatch(inside::intersects)) {
            double top = boxes.getFirst().maxY;
            if (feet < top - SINKING || feet <= boxes.getFirst().minY) {
                return List.of();
            }
            held = boxes.stream().map(box -> box.setMaxY(feet)).toList();
        }
        return source instanceof ServerPlayer ? held.stream().map(box -> box.inflate(
                -Math.min(LENIENCE, box.getXsize() * 0.4), 0.0, -Math.min(LENIENCE, box.getZsize() * 0.4))).toList()
                : held;
    }

    // Null when the ghast's blocks aren't solid for an entity.
    private static @Nullable DeckPose solidPose(HappyGhast ghast, @Nullable Entity source) {
        if (!ghast.isAlive() || source != null && source.getRootVehicle() == ghast) {
            return null;
        }
        // As for the ghast's own back, only a player's client holds them on a ghast that hasn't stopped yet. The
        // server would see it elsewhere and pull them back.
        if (source instanceof ServerPlayer && !ghast.isOnStillTimeout()) {
            return null;
        }
        return DeckPose.of(ghast);
    }

    // Scaffolding and powder snow ask whether someone is above them, so their feet are moved to the block's region.
    private static CollisionContext context(DeckRegion region, @Nullable Entity source) {
        return source == null ? CollisionContext.empty() : new InRegion(region, source);
    }

    /**
     * Returns the block on a ghast that carries an entity, if it is nearer than the one in the world.
     *
     * @param entity the entity
     * @param below a thin box under its feet
     * @param inWorld the world's block there, or null
     * @return the position of the block to stand on, which can be in a ghast's region, or null for none
     */
    public static @Nullable BlockPos support(Entity entity, AABB below, @Nullable BlockPos inWorld) {
        BlockPos support = inWorld;
        double nearest = inWorld != null ? inWorld.distToCenterSqr(entity.position()) : Double.MAX_VALUE;
        for (HappyGhast ghast : DeckBlocks.near(entity.level(), below)) {
            DeckPose pose = solidPose(ghast, entity);
            if (pose == null) {
                continue;
            }
            Vec3 feet = pose.toLocal(entity.position());
            AABB local = pose.toLocal(below);
            CollisionContext context = context(new DeckRegion(ghast), entity);
            for (DeckBlock block : DeckBlocks.of(ghast).all()) {
                double distance = Vec3.atCenterOf(block.cell()).add(0.0, DeckGrid.TOP, 0.0).distanceToSqr(feet);
                if (distance < nearest && block.solidParts(context).stream().filter(local::intersects)
                        .anyMatch(part -> pose.toWorld(part).stream().anyMatch(below::intersects))) {
                    support = block.anchor();
                    nearest = distance;
                }
            }
        }
        return support;
    }

    /**
     * Returns the position of the block below an entity that stands on a ghast's block.
     *
     * @param entity the entity
     * @param support the block that carries it, from {@link #support}
     * @param depth how far below its feet to look
     * @return the position in the ghast's region, or null if the entity doesn't stand on a ghast's block
     */
    public static @Nullable BlockPos below(Entity entity, BlockPos support, double depth) {
        DeckRegion region = DeckRegion.at(entity.level(), support);
        if (region == null) {
            return null;
        }
        BlockState state = region.stateAt(support);
        // Vanilla's exception for blocks that are taller than their cell.
        if (depth <= EPSILON || state.is(BlockTags.WALLS) || depth <= 0.5 && state.is(BlockTags.FENCES)) {
            return support;
        }
        return support.atY(cell(region, entity.position().subtract(0.0, depth, 0.0)).getY());
    }

    /**
     * Returns the block on a ghast that an entity's feet are in, such as a ladder.
     *
     * @param entity the entity
     * @return the block, or null if there is none
     */
    public static @Nullable BlockState around(Entity entity) {
        for (HappyGhast ghast : DeckBlocks.near(entity.level(), entity.getBoundingBox())) {
            if (solidPose(ghast, entity) != null) {
                DeckRegion region = new DeckRegion(ghast);
                DeckBlock block = region.block(cell(region, entity.position()));
                if (block != null && !block.state().is(DeckRules.INERT)) {
                    return block.state();
                }
            }
        }
        return null;
    }

    /**
     * Returns where a falling block that came off a ghast's build comes to rest on that build.
     *
     * @param entity the falling block, on the ground
     * @param start the position it fell from
     * @return the position above the block or the ghast's back it landed on, or null if it landed anywhere else
     */
    public static @Nullable BlockPos settle(Entity entity, BlockPos start) {
        DeckRegion region = DeckRegion.at(entity.level(), start);
        if (region == null) {
            return null;
        }
        BlockPos resting = cell(region, entity.position());
        return DeckGrid.canHold(region.cell(resting)) && !region.stateAt(resting.below()).isAir() ? resting : null;
    }

    // A tiny lift makes up for rounding where feet are level with a block's top.
    private static BlockPos cell(DeckRegion region, Vec3 point) {
        DeckPose pose = DeckPose.of(region.ghast());
        Vec3 local = pose != null ? pose.toLocal(point) : GhastFrame.toLocal(region.ghast(), point);
        return BlockPos.containing(region.fromLocal(local.add(0.0, 1.0E-7, 0.0)));
    }

    /**
     * Lets blocks on ghasts act on an entity inside them, as cactus, cobwebs and pressure plates do.
     *
     * @param entity the entity
     * @param effects collects what they do
     */
    public static void touch(Entity entity, InsideBlockEffectApplier.StepBasedCollector effects) {
        AABB box = entity.getBoundingBox().deflate(EPSILON);
        int step = 0;
        for (HappyGhast ghast : DeckBlocks.near(entity.level(), box)) {
            DeckPose pose = entity == ghast ? null : solidPose(ghast, entity);
            if (pose == null) {
                continue;
            }
            AABB local = pose.toLocal(box).move(0.0, -DeckGrid.TOP, 0.0);
            for (DeckBlock block : List.copyOf(DeckBlocks.of(ghast).all())) {
                BlockState state = block.state();
                if (!entity.isAlive() || !local.intersects(new AABB(block.cell())) || state.is(DeckRules.INERT)) {
                    continue;
                }
                Vec3 corner = Vec3.atLowerCornerOf(block.cell()).add(0.0, DeckGrid.TOP, 0.0);
                boolean inside = state.getEntityInsideCollisionShape(entity.level(), block.anchor(), entity).toAabbs()
                        .stream().anyMatch(part -> pose.toWorld(part.move(corner)).stream().anyMatch(box::intersects));
                if (inside) {
                    effects.advanceStep(step++);
                    state.entityInside(entity.level(), block.anchor(), entity, effects, true);
                }
            }
        }
    }

    /**
     * Returns whether a player stands on a ghast's blocks or is about to land on them, so that it should hold still.
     *
     * @param ghast the ghast
     * @return true for a player with their feet over a block, or climbing one
     */
    public static boolean isStoodOn(HappyGhast ghast) {
        DeckPose pose = DeckPose.of(ghast);
        AABB bounds = DeckBlocks.of(ghast).worldBounds();
        if (pose == null || bounds == null) {
            return false;
        }
        AABB near = bounds.inflate(STANDING_MARGIN, STANDING_HEIGHT, STANDING_MARGIN);
        for (Player player : ghast.level().players()) {
            Vec3 position = player.getRootVehicle().position();
            if (player.isSpectator() || player.getRootVehicle() instanceof HappyGhast || !near.contains(position)
                    || DeckBeds.isCarried(ghast, player)) {
                continue;
            }
            Vec3 feet = pose.toLocal(position);
            for (DeckBlock block : DeckBlocks.of(ghast).all()) {
                for (AABB part : block.solidParts(CollisionContext.empty())) {
                    if (feet.y >= part.maxY - EPSILON && feet.y < part.maxY + STANDING_HEIGHT
                            && part.inflate(STANDING_MARGIN, STANDING_HEIGHT, STANDING_MARGIN).contains(feet)) {
                        return true;
                    }
                }
            }
            BlockState around = around(player);
            if (around != null && around.is(BlockTags.CLIMBABLE)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns where someone who gets off a ghast can stand: on its back, or above the blocks there.
     *
     * @param ghast the ghast
     * @param passenger who gets off
     * @param back where vanilla puts them, in the middle of the ghast's back
     * @return the same place, raised out of any blocks
     */
    public static Vec3 dismount(HappyGhast ghast, LivingEntity passenger, Vec3 back) {
        DeckPose pose = DeckPose.of(ghast);
        AABB bounds = DeckBlocks.of(ghast).worldBounds();
        if (pose == null || bounds == null) {
            return back;
        }
        List<AABB> parts = new ArrayList<>();
        for (DeckBlock block : DeckBlocks.of(ghast).all()) {
            block.solidParts(CollisionContext.empty()).forEach(part -> parts.addAll(pose.toWorld(part)));
        }
        Vec3 spot = back;
        while (spot.y < bounds.maxY) {
            AABB standing = passenger.getDimensions(passenger.getPose()).makeBoundingBox(spot).deflate(EPSILON);
            double top = parts.stream().filter(standing::intersects).mapToDouble(part -> part.maxY).max()
                    .orElse(spot.y);
            if (top <= spot.y) {
                return spot;
            }
            spot = new Vec3(spot.x, top, spot.z);
        }
        return spot;
    }

    /**
     * Finds the first block on a ghast that a projectile hits. The blocks of a ghast that its shooter rides, or that
     * shot it, let it pass.
     *
     * @param level the level
     * @param projectile the projectile
     * @param clip its way this tick
     * @param inWorld what it hits in the world
     * @return a hit at the place on the ghast, with the block's position in the ghast's region, or {@code inWorld}
     */
    public static BlockHitResult clip(Level level, Projectile projectile, ClipContext clip, BlockHitResult inWorld) {
        Vec3 from = clip.getFrom();
        Vec3 to = inWorld.getType() == HitResult.Type.MISS ? clip.getTo() : inWorld.getLocation();
        Entity shooter = projectile.getOwner();
        BlockHitResult best = inWorld;
        double nearest = from.distanceToSqr(to);
        for (HappyGhast ghast : DeckBlocks.near(level, new AABB(from, to))) {
            if (shooter != null && shooter.getRootVehicle() == ghast) {
                continue;
            }
            DeckRegion region = new DeckRegion(ghast);
            Quaterniond rotation = GhastFrame.rotation(ghast);
            Vec3 start = region.fromLocal(GhastFrame.toLocal(ghast, from, ghast.position(), rotation));
            Vec3 end = region.fromLocal(GhastFrame.toLocal(ghast, to, ghast.position(), rotation));
            for (DeckBlock block : DeckBlocks.of(ghast).all()) {
                BlockHitResult hit = clip.getBlockShape(block.state(), level, block.anchor())
                        .clip(start, end, block.anchor());
                if (hit != null && hit.getLocation().distanceToSqr(start) < nearest) {
                    nearest = hit.getLocation().distanceToSqr(start);
                    Vec3 at = hit.getLocation();
                    Vec3 face = region.directionToWorld(Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i()));
                    best = new BlockHitResult(region.toWorld(at.x, at.y, at.z),
                            Direction.getApproximateNearest(face.x, face.y, face.z), block.anchor(), hit.isInside());
                }
            }
        }
        return best;
    }

    /**
     * Returns what something in a ghast's region collides with, for block code that looks for room there.
     *
     * @param level the level
     * @param context who looks
     * @param box a box in the region
     * @return the shapes of the ghast's blocks and body that the box touches
     */
    public static List<VoxelShape> inRegion(Level level, CollisionContext context, AABB box) {
        List<VoxelShape> shapes = new ArrayList<>();
        VoxelShape space = Shapes.create(box);
        // Fences reach into the cell above theirs.
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY - 1.0, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos, context)
                    .move(pos.getX(), pos.getY(), pos.getZ());
            if (Shapes.joinIsNotEmpty(shape, space, BooleanOp.AND)) {
                shapes.add(shape);
            }
        }
        return shapes;
    }

    private static final class InRegion extends EntityCollisionContext {
        InRegion(DeckRegion region, Entity entity) {
            super(entity.isDescending(), false, region.fromWorld(entity.position()).y + 1.0E-7,
                    entity instanceof LivingEntity living ? living.getMainHandItem() : ItemStack.EMPTY, false, entity);
        }
    }
}
