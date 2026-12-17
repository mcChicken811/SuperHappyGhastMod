package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.deck.DeckBlocks;
import io.github.mcchicken811.superhappyghast.deck.DeckGrid;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.block.state.properties.SculkSensorPhase;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.BiConsumer;

/**
 * Builds the same things on a Happy Ghast and on the ground, sets both off in the same tick, and compares every change.
 * Run it with Lithium too: it reads blocks in ways of its own.
 */
public final class GhastDeckParityGameTest {
    private static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final BlockPos LEVER = new BlockPos(-2, 0, 0);
    // Far above the arenas. Tests side by side reach each other there, so they are in different batches or heights.
    private static final int FIRST_HEIGHT = 30;
    private static final int SPACING = 10;
    private static final int GROUND_ABOVE = 150;

    private static BlockPos at(int x, int y, int z) {
        return new BlockPos(x, y, z);
    }

    private static BlockState lever() {
        return Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
    }

    private static BlockState wire() {
        return Blocks.REDSTONE_WIRE.defaultBlockState();
    }

    private static BlockState lamp() {
        return Blocks.REDSTONE_LAMP.defaultBlockState();
    }

    private static BlockState facing(Block block, Direction direction) {
        BlockState state = block.defaultBlockState();
        return state.hasProperty(BlockStateProperties.FACING) ? state.setValue(BlockStateProperties.FACING, direction)
                : state.setValue(BlockStateProperties.HORIZONTAL_FACING, direction);
    }

    private static BlockState door(DoubleBlockHalf half) {
        return Blocks.IRON_DOOR.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, half);
    }

    private static BlockState rail() {
        return Blocks.POWERED_RAIL.defaultBlockState()
                .setValue(BlockStateProperties.RAIL_SHAPE_STRAIGHT, RailShape.EAST_WEST);
    }

    // Each has a lever or button, and most have dust.
    private static Map<String, Map<BlockPos, BlockState>> circuits() {
        Map<String, Map<BlockPos, BlockState>> circuits = new LinkedHashMap<>();
        circuits.put("dust round a corner", Map.of(LEVER, lever(), at(-1, 0, 0), wire(), at(0, 0, 0), wire(),
                at(0, 0, 1), wire(), at(1, 0, 1), wire(), at(2, 0, 1), lamp()));
        circuits.put("dust up a step", Map.of(LEVER, lever(), at(-1, 0, 0), wire(),
                at(0, 0, 0), Blocks.STONE.defaultBlockState(), at(0, 1, 0), wire(), at(1, 1, 0), lamp()));
        circuits.put("repeaters", Map.of(LEVER, lever(), at(-1, 0, 0), facing(Blocks.REPEATER, Direction.WEST)
                .setValue(BlockStateProperties.DELAY, 4), at(0, 0, 0), facing(Blocks.REPEATER, Direction.WEST),
                at(1, 0, 0), lamp()));
        circuits.put("a torch on a block", Map.of(at(-1, 0, 0), Blocks.STONE.defaultBlockState(),
                at(-1, 1, 0), lever(), at(0, 0, 0), facing(Blocks.REDSTONE_WALL_TORCH, Direction.EAST),
                at(1, 0, 0), lamp()));
        circuits.put("a comparator", Map.of(LEVER, lever(), at(-1, 0, 0), facing(Blocks.COMPARATOR, Direction.WEST),
                at(0, 0, 0), wire(), at(1, 0, 0), lamp()));
        circuits.put("a comparator at a barrel", Map.of(at(-1, 0, -1), Blocks.BARREL.defaultBlockState(),
                at(0, 0, -1), facing(Blocks.COMPARATOR, Direction.WEST), at(1, 0, -1), wire()));
        circuits.put("an observer", Map.of(LEVER, lever(), at(-1, 0, 0), lamp(),
                at(0, 0, 0), facing(Blocks.OBSERVER, Direction.WEST), at(1, 0, 0), wire(), at(1, 0, 1), lamp()));
        circuits.put("a sticky piston with slime", Map.of(LEVER, lever(), at(-1, 0, 0), wire(),
                at(0, 0, 0), facing(Blocks.STICKY_PISTON, Direction.UP), at(0, 1, 0),
                Blocks.SLIME_BLOCK.defaultBlockState(), at(1, 1, 0), Blocks.STONE.defaultBlockState()));
        circuits.put("iron doors", Map.of(LEVER, lever(), at(-1, 0, 0), wire(), at(0, 0, 0),
                door(DoubleBlockHalf.LOWER), at(0, 1, 0), door(DoubleBlockHalf.UPPER),
                at(-1, 0, 1), Blocks.IRON_TRAPDOOR.defaultBlockState()));
        circuits.put("powered rails", Map.of(LEVER, lever(), at(-1, 0, 0), rail(), at(0, 0, 0), rail(),
                at(1, 0, 0), rail()));
        circuits.put("a hopper and a note block", Map.of(LEVER, lever(), at(-1, 0, 0), wire(),
                at(0, 0, 0), Blocks.HOPPER.defaultBlockState(), at(1, 0, 0), Blocks.NOTE_BLOCK.defaultBlockState()));
        circuits.put("a latch", Map.of(LEVER, lever(), at(-1, 0, 0), facing(Blocks.REPEATER, Direction.WEST),
                at(0, 0, 0), wire(), at(0, 0, 1), facing(Blocks.REPEATER, Direction.NORTH), at(0, 0, 2), wire(),
                at(-1, 0, 2), lamp()));
        circuits.put("a button", Map.of(LEVER, Blocks.STONE_BUTTON.defaultBlockState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR), at(-1, 0, 0), wire(),
                at(0, 0, 0), lamp()));
        return circuits;
    }

    @GameTest(maxTicks = 100)
    public void redstoneRunsAsOnTheGround(GameTestHelper test) {
        List<Pair> pairs = new ArrayList<>();
        circuits().forEach((name, cells) -> pairs.add(new Pair(test, pairs.size(), name, cells)));
        for (int tick : new int[] {15, 45}) {
            test.runAfterDelay(tick, () -> pairs.forEach(pair -> pair.both(GhastDeckParityGameTest::toggle)));
        }
        finish(test, pairs, 80);
    }

    // Pulls a lever, presses a button, or fills or empties a barrel.
    private static void toggle(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof LeverBlock lever) {
            lever.pull(state, level, pos, null);
        } else if (state.getBlock() instanceof ButtonBlock button) {
            button.press(state, level, pos, null);
        } else if (state.is(Blocks.BARREL) && level.getBlockEntity(pos) instanceof Container barrel) {
            barrel.setItem(0, barrel.isEmpty() ? new ItemStack(Items.STONE, 64) : ItemStack.EMPTY);
        }
    }

    // In a batch of its own, because sensors would hear the other tests. Sensors drive a comparator and dust. One calibrated sensor listens for doors only, the other for something else.
    @GameTest(maxTicks = 120, environment = "superhappyghast-test:hearing")
    public void sculkSensorsHearAsOnTheGround(GameTestHelper test) {
        BlockState sensor = Blocks.SCULK_SENSOR.defaultBlockState();
        BlockState calibrated = facing(Blocks.CALIBRATED_SCULK_SENSOR, Direction.EAST);
        BlockState comparator = facing(Blocks.COMPARATOR, Direction.WEST);
        BlockState wool = Blocks.WOOL.white().defaultBlockState();
        Map<String, Map<BlockPos, BlockState>> builds = new LinkedHashMap<>();
        builds.put("a sensor", Map.of(at(-1, 0, 0), sensor, at(0, 0, 0), comparator, at(1, 0, 0), wire(),
                at(-1, 0, 1), wire()));
        builds.put("a sensor behind wool", Map.of(at(-1, 0, 0), sensor, at(-1, 1, 0), wool, at(-1, 1, 1), wool,
                at(-1, 0, 1), wool, at(0, 0, 0), wool, at(-2, 0, 0), wool, at(-1, 0, -1), wool));
        builds.put("a sensor beside amethyst", Map.of(at(-1, 0, 0), sensor,
                at(0, 0, 0), Blocks.AMETHYST_BLOCK.defaultBlockState(), at(1, 0, 0), sensor));
        builds.put("a calibrated sensor", Map.of(at(-1, 0, 0), calibrated, at(0, 0, 0), wire()));
        builds.put("a calibrated sensor for doors", Map.of(at(-1, 0, 0), calibrated,
                at(-2, 0, 0), facing(Blocks.COMPARATOR, Direction.WEST), at(-3, 0, 0),
                Blocks.COMPOSTER.defaultBlockState().setValue(BlockStateProperties.LEVEL_COMPOSTER, 8),
                at(0, 0, 0), wire()));
        List<Pair> pairs = new ArrayList<>();
        builds.forEach((name, cells) -> pairs.add(new Pair(test, pairs.size() * 3, name, cells)));
        // A door opens five blocks away in the world, and then a block changes on the build.
        test.runAfterDelay(20, () -> pairs.forEach(pair -> pair.inWorld(new Vec3(2.5, 4.5, 2.5), (level, place) ->
                level.gameEvent(GameEvent.BLOCK_OPEN, place, GameEvent.Context.of(Blocks.OAK_DOOR.defaultBlockState())))));
        test.runAfterDelay(80, () -> pairs.forEach(pair -> pair.onBuild(at(1, 1, 1), (level, pos) ->
                level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(Blocks.STONE.defaultBlockState())))));
        test.runAfterDelay(26, () -> test.assertTrue(pairs.getFirst().onGhast(at(-1, 0, 0))
                .getValue(BlockStateProperties.SCULK_SENSOR_PHASE) == SculkSensorPhase.ACTIVE,
                "The sensor should hear the door"));
        finish(test, pairs, 115);
    }

    @GameTest(maxTicks = 60, environment = "superhappyghast-test:stepping")
    public void aSensorFeelsSteps(GameTestHelper test) {
        Pair pair = new Pair(test, 0, "a sensor", Map.of(at(-1, 0, 0), Blocks.SCULK_SENSOR.defaultBlockState()));
        Pig pig = test.spawnWithNoFreeWill(EntityTypes.PIG, at(0, 1, 0));
        Vec3 above = pair.region.toWorld(pair.region.anchor(at(-1, 1, 0)).getX() + 0.5,
                pair.region.anchor(at(-1, 1, 0)).getY(), pair.region.anchor(at(-1, 1, 0)).getZ() + 0.5);
        pig.snapTo(above.x, above.y, above.z);
        test.succeedWhen(() -> {
            test.assertTrue(pair.onGhast(at(-1, 0, 0)).getValue(BlockStateProperties.POWER) == 15,
                    "A step on the sensor should give full power at once, not " + pair.onGhast(at(-1, 0, 0)));
            pig.discard();
            pair.remove();
        });
    }

    @GameTest(environment = "superhappyghast-test:blasting")
    public void chunksKnowTheBlocks(GameTestHelper test) {
        Pair pair = new Pair(test, 8, "a barrel", Map.of(at(0, 0, 0), Blocks.BARREL.defaultBlockState()));
        BlockPos barrel = pair.region.anchor(at(0, 0, 0));
        ServerLevel level = test.getLevel();
        test.assertTrue(level.getChunkAt(barrel).getBlockState(barrel).is(Blocks.BARREL), "The chunk misses the block");
        test.assertTrue(level.getBlockEntity(barrel) != null
                && level.getChunkAt(barrel).getBlockEntity(barrel) == level.getBlockEntity(barrel),
                "The chunk should have the same block entity");
        test.assertTrue(level.getChunkAt(barrel).getBlockState(barrel.above()).isAir(), "Nothing stands above it");
        pair.remove();
        test.succeed();
    }

    // Powered TNT breaks the build around it and the ground beside the ghast, lights more TNT, and hurts the ghast.
    @GameTest(maxTicks = 160, environment = "superhappyghast-test:blasting")
    public void tntGoesOffOnAGhast(GameTestHelper test) {
        Map<BlockPos, BlockState> cells = new LinkedHashMap<>();
        for (int x = DeckGrid.MIN; x <= DeckGrid.MAX; x++) {
            for (int z = DeckGrid.MIN; z <= 0; z++) {
                cells.put(at(x, 0, z), Blocks.OAK_PLANKS.defaultBlockState());
            }
        }
        cells.put(at(-1, 1, 0), Blocks.TNT.defaultBlockState());
        cells.put(at(1, 1, 0), Blocks.TNT.defaultBlockState());
        Pair pair = new Pair(test, 0, "TNT", cells);
        pair.protect();
        ServerLevel level = test.getLevel();
        BlockPos beside = BlockPos.containing(GhastFrame.toWorld(pair.ghast, new Vec3(3.5, 4.5, 0.5)));
        test.runAfterDelay(5, () -> {
            level.setBlock(beside, Blocks.DIRT.defaultBlockState(), SILENT);
            level.setBlockAndUpdate(pair.region.anchor(at(-2, 1, 0)), Blocks.REDSTONE_BLOCK.defaultBlockState());
            test.assertTrue(pair.onGhast(at(-1, 1, 0)).isAir() && pair.primed().size() == 1,
                    "The TNT should be lit, not " + pair.primed());
            test.assertTrue(pair.primed().getFirst().position().distanceTo(
                    GhastFrame.toWorld(pair.ghast, new Vec3(-0.5, 5.0, 0.5))) < 0.5, "It should lie on the ghast");
        });
        test.runAfterDelay(88, () -> test.assertTrue(pair.onGhast(at(1, 1, 0)).isAir() && pair.primed().size() == 1,
                "The first should light the second: " + pair.primed()));
        test.runAfterDelay(150, () -> {
            // Chance spares a block now and then, as on the ground.
            test.assertTrue(DeckBlocks.of(pair.ghast).count() <= 3, "The planks should be gone, but there are "
                    + DeckBlocks.of(pair.ghast).count() + " blocks");
            test.assertTrue(level.getBlockState(beside).isAir(), "The ground beside the ghast should break too");
            pair.remove();
            test.succeed();
        });
    }

    // Hard blocks shelter others from a blast in the world, on a turned ghast too.
    @GameTest(maxTicks = 40, environment = "superhappyghast-test:blasting")
    public void blastsReachAGhastsBlocksPastNothingHard(GameTestHelper test) {
        Map<BlockPos, BlockState> cells = new LinkedHashMap<>();
        for (int y = 0; y < 3; y++) {
            for (int z = DeckGrid.MIN; z <= DeckGrid.MAX; z++) {
                cells.put(at(0, y, z), Blocks.OBSIDIAN.defaultBlockState());
            }
        }
        cells.put(at(1, 0, 0), Blocks.GLASS.defaultBlockState());
        cells.put(at(-2, 0, 0), Blocks.GLASS.defaultBlockState());
        Pair pair = new Pair(test, 4, "a wall", cells);
        pair.protect();
        pair.ghast.setYRot(30.0F);
        pair.ghast.yBodyRot = 30.0F;
        Vec3 blast = GhastFrame.toWorld(pair.ghast, new Vec3(3.0, 4.7, 0.5));
        test.getLevel().explode(null, blast.x, blast.y, blast.z, 2.0F, Level.ExplosionInteraction.TNT);
        test.assertTrue(pair.onGhast(at(1, 0, 0)).isAir(), "The glass in front should break");
        test.assertTrue(pair.onGhast(at(-2, 0, 0)).is(Blocks.GLASS), "The glass behind the wall should stand");
        test.assertTrue(pair.onGhast(at(0, 0, 0)).is(Blocks.OBSIDIAN), "The wall should stand");
        // Once the first blast no longer protects it from the next.
        test.runAfterDelay(25, () -> {
            float health = pair.ghast.getHealth();
            pair.ghast.removeEffect(MobEffects.RESISTANCE);
            test.getLevel().explode(null, blast.x, blast.y, blast.z, 4.0F, Level.ExplosionInteraction.TNT);
            test.assertTrue(pair.ghast.getHealth() < health, "A blast should hurt the ghast");
            pair.remove();
            test.succeed();
        });
    }

    private static void finish(GameTestHelper test, List<Pair> pairs, int ticks) {
        for (int tick = 1; tick < ticks; tick++) {
            int now = tick;
            test.runAfterDelay(tick, () -> pairs.forEach(pair -> pair.record(now)));
        }
        test.runAfterDelay(ticks, () -> {
            pairs.forEach(Pair::compare);
            pairs.forEach(Pair::remove);
            test.succeed();
        });
    }

    /** One build on a ghast and the same around a body of dirt in the world. */
    private static final class Pair {
        private final GameTestHelper test;
        private final ServerLevel level;
        private final String name;
        private final Map<BlockPos, BlockState> cells;
        private final HappyGhast ghast;
        private final DeckRegion region;
        private final BlockPos ground;
        private final Map<BlockPos, List<String>> ghastLog = new TreeMap<>();
        private final Map<BlockPos, List<String>> groundLog = new TreeMap<>();

        Pair(GameTestHelper test, int index, String name, Map<BlockPos, BlockState> cells) {
            this.test = test;
            this.level = test.getLevel();
            this.name = name;
            this.cells = new TreeMap<>(cells);
            BlockPos feet = new BlockPos(3, FIRST_HEIGHT + index * SPACING, 2);
            this.ghast = test.spawnWithNoFreeWill(EntityTypes.HAPPY_GHAST, feet);
            ghast.setYRot(0.0F);
            ghast.yBodyRot = 0.0F;
            ghast.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.HARNESS.white()));
            this.region = new DeckRegion(ghast);
            this.ground = test.absolutePos(feet).above(GROUND_ABOVE);
            BlockPos.betweenClosed(ground.offset(-2, -4, -2), ground.offset(1, -1, 1)).forEach(pos ->
                    level.setBlock(pos, Blocks.DIRT.defaultBlockState(), SILENT));
            this.cells.forEach((cell, state) -> {
                level.setBlock(region.anchor(cell), state, Block.UPDATE_ALL);
                level.setBlock(ground.offset(cell), state, Block.UPDATE_ALL);
            });
        }

        BlockState onGhast(BlockPos cell) {
            return level.getBlockState(region.anchor(cell));
        }

        void both(BiConsumer<Level, BlockPos> action) {
            cells.keySet().forEach(cell -> onBuild(cell, action::accept));
        }

        void onBuild(BlockPos cell, BiConsumer<ServerLevel, BlockPos> action) {
            action.accept(level, region.anchor(cell));
            action.accept(level, ground.offset(cell));
        }

        // A place in the world, seen from the middle of the build's floor.
        void inWorld(Vec3 offset, BiConsumer<ServerLevel, Vec3> action) {
            action.accept(level, GhastFrame.toWorld(ghast, offset.add(0.0, DeckGrid.TOP, 0.0)));
            action.accept(level, Vec3.atLowerCornerOf(ground).add(offset));
        }

        // Otherwise the ghast dies first and drops its blocks.
        void protect() {
            ghast.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1000, 4));
        }

        List<PrimedTnt> primed() {
            return level.getEntitiesOfClass(PrimedTnt.class, ghast.getBoundingBox().inflate(12.0));
        }

        void record(int tick) {
            for (BlockPos cell : BlockPos.betweenClosed(-4, 0, -4, 4, 3, 4)) {
                log(ghastLog, cell, onGhast(cell), tick);
                log(groundLog, cell, level.getBlockState(ground.offset(cell)), tick);
            }
        }

        private static void log(Map<BlockPos, List<String>> logs, BlockPos cell, BlockState state, int tick) {
            List<String> log = logs.get(cell);
            if (log == null) {
                if (state.isAir()) {
                    return;
                }
                log = new ArrayList<>();
                logs.put(cell.immutable(), log);
            }
            if (log.isEmpty() || !log.getLast().endsWith(" " + state)) {
                log.add("tick " + tick + ": " + state);
            }
        }

        void compare() {
            test.assertTrue(groundLog.values().stream().anyMatch(log -> log.size() > 1) || name.endsWith("wool"),
                    "Nothing happened on the ground with " + name);
            Set<BlockPos> changed = new TreeSet<>(ghastLog.keySet());
            changed.addAll(groundLog.keySet());
            for (BlockPos cell : changed) {
                test.assertTrue(Objects.equals(ghastLog.get(cell), groundLog.get(cell)), "With " + name + ", "
                        + cell.toShortString() + " on the ghast was\n" + ghastLog.get(cell) + "\nand on the ground\n"
                        + groundLog.get(cell));
            }
        }

        void remove() {
            for (Entity entity : level.getEntities(ghast, ghast.getBoundingBox().inflate(12.0))) {
                entity.discard();
            }
            ghast.discard();
            BlockPos.betweenClosed(ground.offset(-5, -5, -5), ground.offset(5, 5, 5)).forEach(pos ->
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), SILENT));
        }
    }
}
