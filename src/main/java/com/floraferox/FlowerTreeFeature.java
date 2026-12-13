package com.floraferox;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * A giant flower-tree (docs/DESIGN.md section 18.3): a stalk of its height with a crown in one of three shapes. "star" is
 * the Bloomstar's flat five-pointed head, "cup" the Lanterncup's open bowl with its glowing heart, "spire" the Foxglove's
 * tall stem hung with bells. The blocks, the shape and the height range are the configured feature's data
 * (data/floraferox/worldgen/configured_feature/giant_*.json), so a pack can change or add trees.
 */
public class FlowerTreeFeature extends Feature<FlowerTreeFeature.Config> {
    public record Config(String shape, BlockStateProvider stalk, BlockStateProvider petals, BlockStateProvider glow, IntProvider height)
            implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("shape").forGetter(Config::shape),
                BlockStateProvider.CODEC.fieldOf("stalk").forGetter(Config::stalk),
                BlockStateProvider.CODEC.fieldOf("petals").forGetter(Config::petals),
                BlockStateProvider.CODEC.fieldOf("glow").forGetter(Config::glow),
                net.minecraft.util.valueproviders.IntProviders.codec(3, 24).fieldOf("height").forGetter(Config::height)).apply(i, Config::new));
    }

    public FlowerTreeFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        if (!VerdureConfig.on("worldgen.giant_flower_trees")) return false;
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        BlockPos base = ctx.origin();
        Config c = ctx.config();
        if (!level.getBlockState(base.below()).isFaceSturdy(level, base.below(), Direction.UP)) return false;
        int h = c.height().sample(random);
        int crown = "spire".equals(c.shape()) ? 1 : 3;
        for (int dy = 0; dy <= h + 2; dy++)
            for (int dx = -crown; dx <= crown; dx++)
                for (int dz = -crown; dz <= crown; dz++)
                    if ((dy < h - 1 ? dx == 0 && dz == 0 : true) && !free(level, base.offset(dx, dy, dz))) return false;
        for (int dy = 0; dy < h; dy++) set(level, base.above(dy), c.stalk().getState(level, random, base.above(dy)));
        BlockPos top = base.above(h);
        switch (c.shape()) {
            case "cup" -> cup(level, random, top, c);
            case "spire" -> spire(level, random, base, h, c);
            default -> star(level, random, top, c);
        }
        return true;
    }

    /** A flat head: a disc of radius 2 with five arms out to 3, the glow on top in the middle. */
    private static void star(WorldGenLevel level, RandomSource random, BlockPos top, Config c) {
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++)
                if (dx * dx + dz * dz <= 5) put(level, top.offset(dx, 0, dz), c.petals(), random);
        int[][] arms = {{0, -3}, {3, -1}, {2, 3}, {-2, 3}, {-3, -1}};
        for (int[] a : arms) put(level, top.offset(a[0], 0, a[1]), c.petals(), random);
        put(level, top.above(), c.glow(), random);
    }

    /** An open bowl: a ring at radius 2, a wider lip at radius 3 one block up, the glow sitting in the bottom. */
    private static void cup(WorldGenLevel level, RandomSource random, BlockPos top, Config c) {
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 3; dz++) {
                int d = dx * dx + dz * dz;
                if (d <= 2) put(level, top.offset(dx, 0, dz), c.petals(), random);
                else if (d <= 5) put(level, top.offset(dx, 1, dz), c.petals(), random);
                else if (d <= 10) put(level, top.offset(dx, 2, dz), c.petals(), random);
            }
        put(level, top.above(), c.glow(), random);
    }

    /** A tall stem hung with bells on alternating sides down its upper half, a glow inside each bell. */
    private static void spire(WorldGenLevel level, RandomSource random, BlockPos base, int h, Config c) {
        Direction[] sides = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        int n = 0;
        for (int dy = h - 1; dy >= h / 2; dy -= 2, n++) {
            BlockPos bell = base.above(dy).relative(sides[n % 4]);
            put(level, bell, c.petals(), random);
            put(level, bell.below(), c.glow(), random);
        }
        put(level, base.above(h), c.petals(), random);
    }

    private static boolean free(WorldGenLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.isAir() || s.canBeReplaced();
    }

    private static void put(WorldGenLevel level, BlockPos p, BlockStateProvider provider, RandomSource random) {
        if (free(level, p)) set(level, p, provider.getState(level, random, p));
    }

    private static void set(WorldGenLevel level, BlockPos p, BlockState s) {
        level.setBlock(p, s, 3);
    }
}
