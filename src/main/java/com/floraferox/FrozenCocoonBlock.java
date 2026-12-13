package com.floraferox;

import com.floraferox.VerdureRules.Wild;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Frozen Cocoon: the Hoarfrost Bloom sleeps in it at the heart of an underground ice grotto. A Thawing Offering used on it
 * wakes the Bloom. Spent, it freezes over again HOME_REST later, once no Bloom is left near it.
 */
public class FrozenCocoonBlock extends Block {
    public static final MapCodec<FrozenCocoonBlock> CODEC = simpleCodec(FrozenCocoonBlock::new);
    public static final BooleanProperty SPENT = BooleanProperty.create("spent");

    private static final VoxelShape BASE = Block.box(3, 0, 3, 13, 5, 13);
    private static final VoxelShape CLOSED = Shapes.or(BASE, Block.box(3, 5, 3, 13, 12, 13), Block.box(6, 12, 6, 10, 15, 10));
    private static final VoxelShape OPEN = Shapes.or(BASE,
            Block.box(2, 4, 4, 5, 12, 12), Block.box(11, 4, 4, 14, 12, 12),
            Block.box(4, 4, 2, 12, 12, 5), Block.box(4, 4, 11, 12, 12, 14));

    public FrozenCocoonBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SPENT, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(SPENT);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(SPENT) ? OPEN : CLOSED;
    }

    /** The cocoon cracks and the Bloom wakes above it (null if it is not a ready cocoon, the world is Peaceful, or nothing spawned). */
    public static HoarfrostBloom wake(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof FrozenCocoonBlock) || s.getValue(SPENT) || level.getDifficulty() == Difficulty.PEACEFUL
                || !VerdureConfig.boss(Wild.HOARFROST_BLOOM)) return null;
        if (!fitsBloom(level, pos)) return null;
        var b = VerdureEntities.wild(Wild.HOARFROST_BLOOM).spawn(level, pos.above(), EntitySpawnReason.TRIGGERED);
        if (!(b instanceof HoarfrostBloom bloom)) return null;
        bloom.setCocoon(pos);
        level.setBlock(pos, s.setValue(SPENT, true), Block.UPDATE_ALL);
        level.scheduleTick(pos, s.getBlock(), VerdureRules.HOME_REST);
        level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 3F, 0.5F);
        level.sendParticles(ParticleTypes.SNOWFLAKE, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 80, 1.0, 0.8, 1.0, 0.05);
        return bloom;
    }

    private static boolean fitsBloom(net.minecraft.world.level.CollisionGetter level, BlockPos cocoon) {
        return LairMoundBlock.fits(level, cocoon, Wild.HOARFROST_BLOOM);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(SPENT)) return;
        boolean alive = !level.getEntitiesOfClass(HoarfrostBloom.class, new AABB(pos).inflate(VerdureRules.BLOOM_LEASH), b -> b.isAlive() && b.belongsTo(pos)).isEmpty();
        if (alive) level.scheduleTick(pos, this, VerdureRules.HOME_REST);
        else level.setBlock(pos, state.setValue(SPENT, false), Block.UPDATE_ALL);
    }

    /** Worldgen: a cocoon on the floor of a cave, ringed with ice. */
    public static final class CocoonFeature extends Feature<NoneFeatureConfiguration> {
        public CocoonFeature() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
            if (!VerdureConfig.boss(Wild.HOARFROST_BLOOM)) return false;
            var level = ctx.level();
            BlockPos at = ctx.origin();
            if (!level.getBlockState(at).isAir() || level.canSeeSky(at)) return false;
            BlockPos floor = null;
            for (int dy = 0; dy <= 12 && floor == null; dy++) if (!level.getBlockState(at.below(dy + 1)).isAir()) floor = at.below(dy);
            if (floor == null || !level.getBlockState(floor.below()).isFaceSturdy(level, floor.below(), Direction.UP)) return false;
            for (int dy = 0; dy < 5; dy++) {
                for (BlockPos p : BlockPos.betweenClosed(floor.offset(-1, dy, -1), floor.offset(1, dy, 1))) if (!level.getBlockState(p).isAir()) return false;
            }
            if (!fitsBloom(level, floor)) return false;
            level.setBlock(floor, VerdureBlocks.FROZEN_COCOON.get().defaultBlockState(), 2);
            RandomSource r = ctx.random();
            for (BlockPos p : BlockPos.betweenClosed(floor.offset(-3, -1, -3), floor.offset(3, -1, 3))) {
                BlockState below = level.getBlockState(p);
                if (!below.isAir() && below.isFaceSturdy(level, p, Direction.UP) && r.nextInt(3) > 0 && !p.equals(floor.below()))
                {
                    level.setBlock(p, (r.nextBoolean() ? Blocks.PACKED_ICE : Blocks.BLUE_ICE).defaultBlockState(), 2);
                    BlockPos branch = p.above();
                    if ((Math.abs(p.getX() - floor.getX()) == 3 || Math.abs(p.getZ() - floor.getZ()) == 3)
                            && level.isEmptyBlock(branch) && level.isEmptyBlock(branch.above()) && r.nextInt(4) == 0) {
                        level.setBlock(branch, Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), 2);
                        level.setBlock(branch.above(), Blocks.SNOW.defaultBlockState(), 2);
                    }
                }
            }
            level.setBlock(floor.below(), Blocks.BLUE_ICE.defaultBlockState(), 2);
            return true;
        }
    }
}
