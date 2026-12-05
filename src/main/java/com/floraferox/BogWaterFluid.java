package com.floraferox;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

/**
 * Bog water (docs/DESIGN.md section 18.5): the carnivorous bog's poisonous water. Whatever stands or swims in it takes the
 * effects of its grotto_effects entry ({@code floraferox:bog_water} in data/floraferox/fundamentum/grotto_effects).
 */
public abstract class BogWaterFluid extends BaseFlowingFluid {
    protected BogWaterFluid(Properties properties) {
        super(properties);
    }

    @Override
    protected void entityInside(Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects) {
        if (level.isClientSide() || !(entity instanceof LivingEntity living)) return;
        GrottoData.Effects e = GrottoData.effects(FloraFerox.id("bog_water"));
        if (e != null && living.tickCount % Math.max(1, e.every()) == 0) e.apply(living);
    }

    public static class Source extends BogWaterFluid {
        public Source(Properties properties) {
            super(properties);
        }

        @Override
        public int getAmount(FluidState state) {
            return 8;
        }

        @Override
        public boolean isSource(FluidState state) {
            return true;
        }
    }

    public static class Flowing extends BogWaterFluid {
        public Flowing(Properties properties) {
            super(properties);
            registerDefaultState(getStateDefinition().any().setValue(LEVEL, 7));
        }

        @Override
        protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
            super.createFluidStateDefinition(builder);
            builder.add(LEVEL);
        }

        @Override
        public int getAmount(FluidState state) {
            return state.getValue(LEVEL);
        }

        @Override
        public boolean isSource(FluidState state) {
            return false;
        }
    }
}
