package com.floraferox;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * A grotto flower (docs/DESIGN.md section 18.3). It never grows by itself. Bone meal on a flower that has a flower_trees
 * entry (data/floraferox/fundamentum/flower_trees) rolls that entry's chance; on a success the flower is replaced by the
 * giant flower-tree feature the entry names. A flower with no entry takes no bone meal.
 */
public class GrottoFlowerBlock extends FlowerBlock implements BonemealableBlock {
    public static final MapCodec<GrottoFlowerBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(EFFECTS_FIELD.forGetter(GrottoFlowerBlock::getSuspiciousEffects),
            propertiesCodec()).apply(i, GrottoFlowerBlock::new));

    public GrottoFlowerBlock(SuspiciousStewEffects effects, Properties properties) {
        super(effects, properties);
    }

    /** A suspicious stew effect list for a flower: one effect for the given seconds. */
    public static SuspiciousStewEffects stew(net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, float seconds) {
        return makeEffectList(effect, seconds);
    }

    @Override
    public MapCodec<? extends FlowerBlock> codec() {
        return CODEC;
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return entry(state) != null;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        GrottoData.FlowerTree t = entry(state);
        return t != null && random.nextFloat() < t.chance();
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        grow(level, random, pos, state, null);
    }

    /** The flower_trees entry for a flower's block, or null. */
    static GrottoData.FlowerTree entry(BlockState state) {
        return GrottoData.tree(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
    }

    /**
     * The flower at pos (with its top half at upper, for a tall one) gives way to its tree. If the tree cannot be placed
     * the flower is put back. Returns whether the tree grew.
     */
    static boolean grow(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BlockPos upper) {
        GrottoData.FlowerTree t = entry(state);
        if (t == null) return false;
        var tree = level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE).get(t.tree()).orElse(null);
        if (tree == null) return false;
        BlockState top = upper == null ? null : level.getBlockState(upper);
        level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (upper != null) level.setBlock(upper, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (tree.value().place(level, level.getChunkSource().getGenerator(), random, pos)) return true;
        level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (upper != null) level.setBlock(upper, top, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        return false;
    }

    /** The tall grotto flower (the grotto foxglove): two blocks high, otherwise the same rules. */
    public static class Tall extends DoublePlantBlock implements BonemealableBlock {
        public static final MapCodec<Tall> CODEC = simpleCodec(Tall::new);

        public Tall(Properties properties) {
            super(properties);
        }

        @Override
        public MapCodec<? extends DoublePlantBlock> codec() {
            return CODEC;
        }

        @Override
        public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
            return entry(state) != null;
        }

        @Override
        public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
            GrottoData.FlowerTree t = entry(state);
            return t != null && random.nextFloat() < t.chance();
        }

        @Override
        public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            BlockPos lower = state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
            BlockState low = level.getBlockState(lower);
            if (!low.is(this)) return;
            grow(level, random, lower, low, lower.above());
        }
    }
}
