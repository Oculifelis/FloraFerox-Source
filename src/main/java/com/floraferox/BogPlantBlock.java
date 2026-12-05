package com.floraferox;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A poisonous bog plant (docs/DESIGN.md section 18.5): the Bog Sundew, the Bog Reed and the Pitcher Sprout. It grows on
 * mud, dirt, moss and clay; whatever walks through it takes the effects of its grotto_effects entry (by block id).
 */
public class BogPlantBlock extends VegetationBlock {
    public static final MapCodec<BogPlantBlock> CODEC = simpleCodec(BogPlantBlock::new);
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 13, 14);

    public BogPlantBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends VegetationBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(BlockTags.SUBSTRATE_OVERWORLD) || state.is(Blocks.CLAY);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean intersects) {
        if (level.isClientSide() || !(entity instanceof LivingEntity living)) return;
        GrottoData.Effects e = GrottoData.effects(BuiltInRegistries.BLOCK.getKey(this));
        if (e != null && living.tickCount % Math.max(1, e.every()) == 0) e.apply(living);
    }
}
