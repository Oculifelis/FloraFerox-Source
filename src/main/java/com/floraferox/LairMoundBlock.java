package com.floraferox;

import com.floraferox.VerdureRules.Wild;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;
import net.minecraft.world.phys.AABB;

/**
 * A grotto boss's lair mound (docs/DESIGN.md section 18.4). Its offering (data/floraferox/fundamentum/grotto_lairs) laid
 * on a ready mound wakes the boss on top and leaves the mound spent. A cleared mound stays spent until an offering is laid
 * on it; then it regrows over the lair's regrow_ticks (72000 by default) and the next offering wakes the boss again. A lair
 * whose entry sets needs_offering false regrows by itself once its boss dies.
 */
public class LairMoundBlock extends Block {
    public static final MapCodec<LairMoundBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("boss").forGetter(b -> b.boss.name()), propertiesCodec())
            .apply(i, (boss, p) -> new LairMoundBlock(Wild.valueOf(boss), p)));
    public static final BooleanProperty SPENT = BooleanProperty.create("spent");
    public static final BooleanProperty REGROWING = BooleanProperty.create("regrowing");
    /** How far round the mound its living boss still counts as its own. */
    public static final int LEASH = 48;

    /** What an offering did. */
    public enum Outcome { WOKE, REGROWING, NONE }

    public final Wild boss;

    public LairMoundBlock(Wild boss, Properties properties) {
        super(properties);
        this.boss = boss;
        registerDefaultState(stateDefinition.any().setValue(SPENT, false).setValue(REGROWING, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(SPENT, REGROWING);
    }

    /** This mound's lair entry, or null when no pack defines one. */
    public GrottoData.Lair lair() {
        return GrottoData.lair(FloraFerox.id(boss.id));
    }

    /** An offering (by item id) laid on the mound at pos. */
    public static Outcome offer(ServerLevel level, BlockPos pos, ResourceLocation offering) {
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof LairMoundBlock mound)) return Outcome.NONE;
        GrottoData.Lair lair = mound.lair();
        if (lair == null || !lair.offering().equals(offering)) return Outcome.NONE;
        if (!s.getValue(SPENT)) return wake(level, pos, mound) ? Outcome.WOKE : Outcome.NONE;
        if (s.getValue(REGROWING) || bossAlive(level, pos, mound)) return Outcome.NONE;
        regrow(level, pos, lair);
        return Outcome.REGROWING;
    }

    /** The boss rises from the mound; the mound is spent. */
    private static boolean wake(ServerLevel level, BlockPos pos, LairMoundBlock mound) {
        BlockPos top = pos.above();
        if (level.getDifficulty() == Difficulty.PEACEFUL || !VerdureConfig.boss(mound.boss) || !fits(level, pos, mound.boss)) return false;
        var e = VerdureEntities.wild(mound.boss).spawn(level, top, MobSpawnType.TRIGGERED);
        if (!(e instanceof GrottoBeetle b)) return false;
        b.setMound(pos);
        level.setBlock(pos, level.getBlockState(pos).setValue(SPENT, true).setValue(REGROWING, false), Block.UPDATE_ALL);
        level.playSound(null, top, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 3F, 0.5F);
        level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, top.getX() + 0.5, top.getY() + 0.5, top.getZ() + 0.5, 60, 1.2, 0.6, 1.2, 0);
        return true;
    }

    static boolean fits(net.minecraft.world.level.CollisionGetter level, BlockPos home, Wild boss) {
        AABB box = VerdureEntities.wild(boss).getDimensions()
                .makeBoundingBox(net.minecraft.world.phys.Vec3.atBottomCenterOf(home.above()));
        return !level.getBlockCollisions(null, box).iterator().hasNext();
    }

    /** The mound starts to regrow; it is ready again after the lair's regrow time. */
    private static void regrow(ServerLevel level, BlockPos pos, GrottoData.Lair lair) {
        BlockState s = level.getBlockState(pos);
        level.setBlock(pos, s.setValue(REGROWING, true), Block.UPDATE_ALL);
        level.scheduleTick(pos, s.getBlock(), Math.max(1, lair.regrowTicks()));
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 12, 0.4, 0.2, 0.4, 0);
    }

    /** Its boss died: the mound stays spent, or regrows by itself when the lair needs no offering. */
    public static void cleared(ServerLevel level, BlockPos pos, GrottoBeetle dead) {
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof LairMoundBlock mound) || !s.getValue(SPENT) || s.getValue(REGROWING)) return;
        GrottoData.Lair lair = mound.lair();
        if (lair != null && !lair.needsOffering()) regrow(level, pos, lair);
    }

    /** Its boss was taken away without dying: the mound is ready to wake again. */
    public static void released(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof LairMoundBlock) || !s.getValue(SPENT) || s.getValue(REGROWING)) return;
        level.setBlock(pos, s.setValue(SPENT, false), Block.UPDATE_ALL);
    }

    private static boolean bossAlive(ServerLevel level, BlockPos pos, LairMoundBlock mound) {
        return !level.getEntitiesOfClass(GrottoBeetle.class, new AABB(pos).inflate(LEASH),
                b -> b.isAlive() && b.profile == mound.boss && pos.equals(b.mound())).isEmpty();
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(SPENT) || !state.getValue(REGROWING)) return;
        level.setBlock(pos, state.setValue(SPENT, false).setValue(REGROWING, false), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.ROOTED_DIRT_PLACE, SoundSource.BLOCKS, 1F, 0.7F);
    }

    /** The item id of a mound's offering, for tooltips and tests (null when no pack defines the lair). */
    public static ResourceLocation offeringOf(Block block) {
        return block instanceof LairMoundBlock m && m.lair() != null ? m.lair().offering() : null;
    }

    /** The block id of a mound, for data lookups. */
    public ResourceLocation id() {
        return BuiltInRegistries.BLOCK.getKey(this);
    }

    /**
     * Worldgen: the lair mound (its block from the config) on a cave floor with headroom for the boss. The grotto biomes'
     * placed features (data/floraferox/worldgen/placed_feature/*_lair.json) set how rare it is.
     */
    public static final class LairFeature extends Feature<BlockStateConfiguration> {
        public LairFeature() {
            super(BlockStateConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<BlockStateConfiguration> ctx) {
            var level = ctx.level();
            BlockPos at = ctx.origin();
            for (int dy = 0; dy < 12 && !level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP); dy++) at = at.below();
            if (!level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)) return false;
            for (int dy = 0; dy <= 4; dy++) if (!level.getBlockState(at.above(dy)).isAir()) return false;
            if (!(ctx.config().state.getBlock() instanceof LairMoundBlock mound) || !VerdureConfig.boss(mound.boss) || !fits(level, at, mound.boss)) return false;
            level.setBlock(at, ctx.config().state, 2);
            return true;
        }
    }
}
