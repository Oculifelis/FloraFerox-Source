package com.floraferox;

import com.floraferox.VerdureRules.Wild;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * The deep grottoes' blocks (docs/DESIGN.md section 18): the yam tuber wood set, the grotto flowers and the parts of their
 * giant flower-trees, the bog's water and poisonous plants, and the three lair mounds. Registered on the shared
 * VerdureBlocks registers; the fluids have their own.
 */
public final class GrottoBlocks {
    private GrottoBlocks() { }

    static final DeferredRegister.Blocks BLOCKS = VerdureBlocks.BLOCKS;
    public static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, FloraFerox.MODID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, FloraFerox.MODID);

    /** Yam wood's own sounds and door rules (oak's sounds, its own name). The mod's wood sets have no signs. */
    public static final BlockSetType YAM_SET = BlockSetType.register(new BlockSetType(FloraFerox.id("yam").toString()));
    public static final WoodType YAM_WOOD = new WoodType(FloraFerox.id("yam").toString(), YAM_SET);

    // --- yam tuber wood ---
    public static final DeferredBlock<RotatedPillarBlock> YAM_LOG = log("yam_log", MapColor.TERRACOTTA_PURPLE);
    public static final DeferredBlock<RotatedPillarBlock> YAM_WOOD_BLOCK = log("yam_wood", MapColor.TERRACOTTA_PURPLE);
    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_YAM_LOG = log("stripped_yam_log", MapColor.TERRACOTTA_PINK);
    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_YAM_WOOD = log("stripped_yam_wood", MapColor.TERRACOTTA_PINK);
    public static final DeferredBlock<Block> YAM_PLANKS = BLOCKS.registerBlock("yam_planks", Block::new, GrottoBlocks::planks);
    public static final DeferredBlock<StairBlock> YAM_STAIRS = BLOCKS.registerBlock("yam_stairs",
            p -> new StairBlock(YAM_PLANKS.get().defaultBlockState(), p), GrottoBlocks::planks);
    public static final DeferredBlock<SlabBlock> YAM_SLAB = BLOCKS.registerBlock("yam_slab", SlabBlock::new, GrottoBlocks::planks);
    public static final DeferredBlock<FenceBlock> YAM_FENCE = BLOCKS.registerBlock("yam_fence", FenceBlock::new, GrottoBlocks::planks);
    public static final DeferredBlock<FenceGateBlock> YAM_FENCE_GATE = BLOCKS.registerBlock("yam_fence_gate",
            p -> new FenceGateBlock(YAM_WOOD, p), GrottoBlocks::planks);
    public static final DeferredBlock<DoorBlock> YAM_DOOR = BLOCKS.registerBlock("yam_door", p -> new DoorBlock(YAM_SET, p),
            () -> planks().noOcclusion().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<TrapDoorBlock> YAM_TRAPDOOR = BLOCKS.registerBlock("yam_trapdoor", p -> new TrapDoorBlock(YAM_SET, p),
            () -> planks().noOcclusion().isValidSpawn((s, l, pos, t) -> false));
    public static final DeferredBlock<ButtonBlock> YAM_BUTTON = BLOCKS.registerBlock("yam_button", p -> new ButtonBlock(YAM_SET, 30, p),
            () -> BlockBehaviour.Properties.of().noCollision().strength(0.5F).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<PressurePlateBlock> YAM_PRESSURE_PLATE = BLOCKS.registerBlock("yam_pressure_plate",
            p -> new PressurePlateBlock(YAM_SET, p), () -> planks().forceSolidOn().noCollision().strength(0.5F).pushReaction(PushReaction.DESTROY));

    /** The yam tree grows from the sapling as the data feature floraferox:yam_tree (trunk, leaves and height are all data). */
    public static final TreeGrower YAM_TREE_GROWER = new TreeGrower(FloraFerox.id("yam").toString(), Optional.empty(),
            Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, FloraFerox.id("yam_tree"))), Optional.empty());
    public static final DeferredBlock<SaplingBlock> YAM_SAPLING = BLOCKS.registerBlock("yam_sapling", p -> new SaplingBlock(YAM_TREE_GROWER, p),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollision().randomTicks().instabreak().sound(SoundType.GRASS)
                    .pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<UntintedParticleLeavesBlock> YAM_LEAVES = BLOCKS.registerBlock("yam_leaves",
            p -> new UntintedParticleLeavesBlock(0.01F, ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, 0xFF3A5E33), p),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.2F).randomTicks().sound(SoundType.GRASS).noOcclusion()
                    .isValidSpawn((s, l, pos, t) -> false).isSuffocating((s, l, pos) -> false).isViewBlocking((s, l, pos) -> false)
                    .ignitedByLava().pushReaction(PushReaction.DESTROY).isRedstoneConductor((s, l, pos) -> false));

    // --- grotto flowers (bone meal grows the first three into giant flower-trees, by data) ---
    public static final DeferredBlock<GrottoFlowerBlock> BLOOMSTAR = flower("bloomstar", MobEffects.NIGHT_VISION, 5F, 0);
    public static final DeferredBlock<GrottoFlowerBlock> LANTERNCUP = flower("lanterncup", MobEffects.GLOWING, 6F, 10);
    public static final DeferredBlock<GrottoFlowerBlock> GROTTO_LILY = flower("grotto_lily", MobEffects.REGENERATION, 4F, 0);
    public static final DeferredBlock<GrottoFlowerBlock> POLLEN_TUFT = flower("pollen_tuft", MobEffects.SLOWNESS, 5F, 0);
    public static final DeferredBlock<GrottoFlowerBlock.Tall> GROTTO_FOXGLOVE = BLOCKS.registerBlock("grotto_foxglove", GrottoFlowerBlock.Tall::new,
            GrottoBlocks::plant);

    // --- giant flower-tree parts ---
    public static final DeferredBlock<RotatedPillarBlock> FLOWER_STALK = log("flower_stalk", MapColor.COLOR_LIGHT_GREEN);
    public static final DeferredBlock<Block> BLOOMSTAR_PETALS = petals("bloomstar_petals", MapColor.COLOR_PINK, 0);
    public static final DeferredBlock<Block> LANTERNCUP_PETALS = petals("lanterncup_petals", MapColor.COLOR_ORANGE, 6);
    public static final DeferredBlock<Block> FOXGLOVE_PETALS = petals("foxglove_petals", MapColor.COLOR_MAGENTA, 0);
    // petal shingles: petal blocks pressed into a solid building block, six looks picked by position (r10)
    public static final DeferredBlock<Block> BLOOMSTAR_PETAL_SHINGLES = shingles("bloomstar_petal_shingles", MapColor.COLOR_PINK);
    public static final DeferredBlock<Block> LANTERNCUP_PETAL_SHINGLES = shingles("lanterncup_petal_shingles", MapColor.COLOR_ORANGE);
    public static final DeferredBlock<Block> FOXGLOVE_PETAL_SHINGLES = shingles("foxglove_petal_shingles", MapColor.COLOR_MAGENTA);
    public static final DeferredBlock<Block> POLLEN_BLOCK = BLOCKS.registerBlock("pollen_block", Block::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.3F).sound(SoundType.SHROOMLIGHT).lightLevel(s -> 15));

    // --- the bog ---
    public static final DeferredHolder<FluidType, FluidType> BOG_WATER_TYPE = FLUID_TYPES.register("bog_water",
            () -> new FluidType(FluidType.Properties.create().descriptionId("block.floraferox.bog_water").density(1300).viscosity(1600)
                    .canDrown(true).canSwim(true).canExtinguish(true).supportsBoating(true)));
    public static final DeferredHolder<Fluid, BogWaterFluid.Source> BOG_WATER = FLUIDS.register("bog_water", () -> new BogWaterFluid.Source(bog()));
    public static final DeferredHolder<Fluid, BogWaterFluid.Flowing> FLOWING_BOG_WATER = FLUIDS.register("flowing_bog_water",
            () -> new BogWaterFluid.Flowing(bog()));
    public static final DeferredBlock<LiquidBlock> BOG_WATER_BLOCK = BLOCKS.registerBlock("bog_water", p -> new LiquidBlock(BOG_WATER.get(), p),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).replaceable().noCollision().strength(100F)
                    .pushReaction(PushReaction.DESTROY).noLootTable().liquid().sound(SoundType.EMPTY));
    public static final DeferredBlock<BogPlantBlock> BOG_SUNDEW = BLOCKS.registerBlock("bog_sundew", BogPlantBlock::new, GrottoBlocks::plant);
    public static final DeferredBlock<BogPlantBlock> BOG_REED = BLOCKS.registerBlock("bog_reed", BogPlantBlock::new, GrottoBlocks::plant);
    public static final DeferredBlock<BogPlantBlock> PITCHER_SPROUT = BLOCKS.registerBlock("pitcher_sprout", BogPlantBlock::new, GrottoBlocks::plant);

    // --- lair mounds ---
    public static final Map<Wild, DeferredBlock<LairMoundBlock>> LAIRS = new EnumMap<>(Wild.class);
    static {
        for (Wild w : new Wild[]{Wild.TUBERHORN, Wild.BLOOMBACK, Wild.SNAREMAW})
            LAIRS.put(w, BLOCKS.registerBlock(w.id + "_lair", p -> new LairMoundBlock(w, p), () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT).strength(-1F, 3600000F).noLootTable().sound(SoundType.ROOTED_DIRT)));
    }

    // --- features ---
    public static final DeferredHolder<Feature<?>, FlowerTreeFeature> FLOWER_TREE = VerdureBlocks.FEATURES.register("flower_tree", FlowerTreeFeature::new);
    public static final DeferredHolder<Feature<?>, LairMoundBlock.LairFeature> LAIR_FEATURE = VerdureBlocks.FEATURES.register("grotto_lair",
            LairMoundBlock.LairFeature::new);

    private static BlockBehaviour.Properties planks() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_PINK).instrument(NoteBlockInstrument.BASS).strength(2F, 3F)
                .sound(SoundType.WOOD).ignitedByLava();
    }

    private static BlockBehaviour.Properties plant() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollision().instabreak().sound(SoundType.GRASS)
                .offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY);
    }

    private static DeferredBlock<RotatedPillarBlock> log(String id, MapColor color) {
        return BLOCKS.registerBlock(id, RotatedPillarBlock::new, () -> BlockBehaviour.Properties.of().mapColor(color)
                .instrument(NoteBlockInstrument.BASS).strength(2F).sound(SoundType.WOOD).ignitedByLava());
    }

    private static DeferredBlock<Block> petals(String id, MapColor color, int light) {
        return BLOCKS.registerBlock(id, Block::new, () -> BlockBehaviour.Properties.of().mapColor(color).strength(0.4F)
                .sound(SoundType.AZALEA_LEAVES).noOcclusion().lightLevel(s -> light).isViewBlocking((s, l, p) -> false));
    }

    private static DeferredBlock<Block> shingles(String id, MapColor color) {
        return BLOCKS.registerBlock(id, Block::new, () -> BlockBehaviour.Properties.of().mapColor(color).strength(0.8F)
                .sound(SoundType.AZALEA_LEAVES).ignitedByLava());
    }

    private static DeferredBlock<GrottoFlowerBlock> flower(String id, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> stew,
                                                           float seconds, int light) {
        return BLOCKS.registerBlock(id, p -> new GrottoFlowerBlock(GrottoFlowerBlock.stew(stew, seconds), p), () -> plant().lightLevel(s -> light));
    }

    private static BaseFlowingFluid.Properties bog() {
        return new BaseFlowingFluid.Properties(BOG_WATER_TYPE, BOG_WATER, FLOWING_BOG_WATER).block(BOG_WATER_BLOCK)
                .bucket(GrottoItems.BOG_WATER_BUCKET).slopeFindDistance(3).levelDecreasePerBlock(1).tickRate(10);
    }

    /** The stripped version of a yam log or wood, or null. */
    static Block stripped(Block b) {
        if (b == YAM_LOG.get()) return STRIPPED_YAM_LOG.get();
        if (b == YAM_WOOD_BLOCK.get()) return STRIPPED_YAM_WOOD.get();
        return null;
    }

    /** Runs the static registration (FloraFerox's constructor, before the registers are handed to the bus). */
    static void init() { }

    /** An axe strips yam logs and wood. */
    @EventBusSubscriber(modid = FloraFerox.MODID)
    public static final class Events {
        private Events() { }

        @SubscribeEvent
        static void strip(BlockEvent.BlockToolModificationEvent e) {
            if (e.getItemAbility() != ItemAbilities.AXE_STRIP) return;
            BlockState s = e.getState();
            Block to = stripped(s.getBlock());
            if (to != null) e.setFinalState(to.withPropertiesOf(s));
        }
    }
}
