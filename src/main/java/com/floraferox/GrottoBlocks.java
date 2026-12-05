package com.floraferox;

import com.floraferox.VerdureRules.Wild;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The deep grottoes' blocks (docs/DESIGN.md section 18): the yam tuber wood set, the grotto flowers and the parts of their
 * giant flower-trees, the bog's water and poisonous plants, and the three lair mounds. Registered on the shared
 * VerdureBlocks registers; the fluids have their own.
 */
public final class GrottoBlocks {
    private GrottoBlocks() { }

    static final DeferredRegister<Block> BLOCKS = VerdureBlocks.BLOCKS;
    public static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, FloraFerox.MODID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, FloraFerox.MODID);

    /** Yam wood's own sounds and door rules (oak's sounds, its own name). The mod's wood sets have no signs. */
    public static final BlockSetType YAM_SET = BlockSetType.register(new BlockSetType(FloraFerox.id("yam").toString()));
    public static final WoodType YAM_WOOD = new WoodType(FloraFerox.id("yam").toString(), YAM_SET);

    // --- yam tuber wood ---
    public static final RegistryObject<RotatedPillarBlock> YAM_LOG = log("yam_log", MapColor.TERRACOTTA_PURPLE);
    public static final RegistryObject<RotatedPillarBlock> YAM_WOOD_BLOCK = log("yam_wood", MapColor.TERRACOTTA_PURPLE);
    public static final RegistryObject<RotatedPillarBlock> STRIPPED_YAM_LOG = log("stripped_yam_log", MapColor.TERRACOTTA_PINK);
    public static final RegistryObject<RotatedPillarBlock> STRIPPED_YAM_WOOD = log("stripped_yam_wood", MapColor.TERRACOTTA_PINK);
    public static final RegistryObject<Block> YAM_PLANKS = BLOCKS.register("yam_planks", () -> new Block(planks()));
    public static final RegistryObject<StairBlock> YAM_STAIRS = BLOCKS.register("yam_stairs", () -> new StairBlock(() -> YAM_PLANKS.get().defaultBlockState(), planks()));
    public static final RegistryObject<SlabBlock> YAM_SLAB = BLOCKS.register("yam_slab", () -> new SlabBlock(planks()));
    public static final RegistryObject<FenceBlock> YAM_FENCE = BLOCKS.register("yam_fence", () -> new FenceBlock(planks()));
    public static final RegistryObject<FenceGateBlock> YAM_FENCE_GATE = BLOCKS.register("yam_fence_gate", () -> new FenceGateBlock(planks(), YAM_WOOD));
    public static final RegistryObject<DoorBlock> YAM_DOOR = BLOCKS.register("yam_door", () -> new DoorBlock(planks().noOcclusion().pushReaction(PushReaction.DESTROY), YAM_SET));
    public static final RegistryObject<TrapDoorBlock> YAM_TRAPDOOR = BLOCKS.register("yam_trapdoor", () -> new TrapDoorBlock(planks().noOcclusion().isValidSpawn((s, l, pos, t) -> false), YAM_SET));
    public static final RegistryObject<ButtonBlock> YAM_BUTTON = BLOCKS.register("yam_button", () -> new ButtonBlock(BlockBehaviour.Properties.of().noCollission().strength(0.5F).pushReaction(PushReaction.DESTROY), YAM_SET, 30, true));
    public static final RegistryObject<PressurePlateBlock> YAM_PRESSURE_PLATE = BLOCKS.register("yam_pressure_plate", () -> new PressurePlateBlock(PressurePlateBlock.Sensitivity.EVERYTHING, planks().forceSolidOn().noCollission().strength(0.5F).pushReaction(PushReaction.DESTROY), YAM_SET));

    /** The yam tree grows from the sapling as the data feature floraferox:yam_tree (trunk, leaves and height are all data). */
    public static final AbstractTreeGrower YAM_TREE_GROWER = new AbstractTreeGrower() {
        @Override
        protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource random, boolean bees) {
            return ResourceKey.create(Registries.CONFIGURED_FEATURE, FloraFerox.id("yam_tree"));
        }
    };
    public static final RegistryObject<SaplingBlock> YAM_SAPLING = BLOCKS.register("yam_sapling", () -> new SaplingBlock(YAM_TREE_GROWER, BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().randomTicks().instabreak().sound(SoundType.GRASS)
                    .pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<LeavesBlock> YAM_LEAVES = BLOCKS.register("yam_leaves", () -> new LeavesBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.2F).randomTicks().sound(SoundType.GRASS).noOcclusion()
                    .isValidSpawn((s, l, pos, t) -> false).isSuffocating((s, l, pos) -> false).isViewBlocking((s, l, pos) -> false)
                    .ignitedByLava().pushReaction(PushReaction.DESTROY).isRedstoneConductor((s, l, pos) -> false)));

    // --- grotto flowers (bone meal grows the first three into giant flower-trees, by data) ---
    public static final RegistryObject<GrottoFlowerBlock> BLOOMSTAR = flower("bloomstar", MobEffects.NIGHT_VISION, 5, 0);
    public static final RegistryObject<GrottoFlowerBlock> LANTERNCUP = flower("lanterncup", MobEffects.GLOWING, 6, 10);
    public static final RegistryObject<GrottoFlowerBlock> GROTTO_LILY = flower("grotto_lily", MobEffects.REGENERATION, 4, 0);
    public static final RegistryObject<GrottoFlowerBlock> POLLEN_TUFT = flower("pollen_tuft", MobEffects.MOVEMENT_SLOWDOWN, 5, 0);
    public static final RegistryObject<GrottoFlowerBlock.Tall> GROTTO_FOXGLOVE = BLOCKS.register("grotto_foxglove", () -> new GrottoFlowerBlock.Tall(plant()));

    // --- giant flower-tree parts ---
    public static final RegistryObject<RotatedPillarBlock> FLOWER_STALK = log("flower_stalk", MapColor.COLOR_LIGHT_GREEN);
    public static final RegistryObject<Block> BLOOMSTAR_PETALS = petals("bloomstar_petals", MapColor.COLOR_PINK, 0);
    public static final RegistryObject<Block> LANTERNCUP_PETALS = petals("lanterncup_petals", MapColor.COLOR_ORANGE, 6);
    public static final RegistryObject<Block> FOXGLOVE_PETALS = petals("foxglove_petals", MapColor.COLOR_MAGENTA, 0);
    // petal shingles: petal blocks pressed into a solid building block, six looks picked by position (r10)
    public static final RegistryObject<Block> BLOOMSTAR_PETAL_SHINGLES = shingles("bloomstar_petal_shingles", MapColor.COLOR_PINK);
    public static final RegistryObject<Block> LANTERNCUP_PETAL_SHINGLES = shingles("lanterncup_petal_shingles", MapColor.COLOR_ORANGE);
    public static final RegistryObject<Block> FOXGLOVE_PETAL_SHINGLES = shingles("foxglove_petal_shingles", MapColor.COLOR_MAGENTA);
    public static final RegistryObject<Block> POLLEN_BLOCK = BLOCKS.register("pollen_block", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.3F).sound(SoundType.SHROOMLIGHT).lightLevel(s -> 15)));

    // --- the bog ---
    public static final RegistryObject<FluidType> BOG_WATER_TYPE = FLUID_TYPES.register("bog_water",
            () -> new FluidType(FluidType.Properties.create().descriptionId("block.floraferox.bog_water").density(1300).viscosity(1600)
                    .canDrown(true).canSwim(true).canExtinguish(true).supportsBoating(true)) {
                @Override
                public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                    consumer.accept(com.floraferox.client.GrottoClient.bogWater());
                }
            });
    public static final RegistryObject<BogWaterFluid.Source> BOG_WATER = FLUIDS.register("bog_water", () -> new BogWaterFluid.Source(bog()));
    public static final RegistryObject<BogWaterFluid.Flowing> FLOWING_BOG_WATER = FLUIDS.register("flowing_bog_water",
            () -> new BogWaterFluid.Flowing(bog()));
    public static final RegistryObject<LiquidBlock> BOG_WATER_BLOCK = BLOCKS.register("bog_water", () -> new LiquidBlock(BOG_WATER, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).replaceable().noCollission().strength(100F)
                    .pushReaction(PushReaction.DESTROY).noLootTable().liquid().sound(SoundType.EMPTY)));
    public static final RegistryObject<BogPlantBlock> BOG_SUNDEW = BLOCKS.register("bog_sundew", () -> new BogPlantBlock(plant()));
    public static final RegistryObject<BogPlantBlock> BOG_REED = BLOCKS.register("bog_reed", () -> new BogPlantBlock(plant()));
    public static final RegistryObject<BogPlantBlock> PITCHER_SPROUT = BLOCKS.register("pitcher_sprout", () -> new BogPlantBlock(plant()));

    // --- lair mounds ---
    public static final Map<Wild, RegistryObject<LairMoundBlock>> LAIRS = new EnumMap<>(Wild.class);
    static {
        for (Wild w : new Wild[]{Wild.TUBERHORN, Wild.BLOOMBACK, Wild.SNAREMAW})
            LAIRS.put(w, BLOCKS.register(w.id + "_lair", () -> new LairMoundBlock(w, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT).strength(-1F, 3600000F).noLootTable().sound(SoundType.ROOTED_DIRT))));
    }

    // --- features ---
    public static final RegistryObject<FlowerTreeFeature> FLOWER_TREE = VerdureBlocks.FEATURES.register("flower_tree", FlowerTreeFeature::new);
    public static final RegistryObject<LairMoundBlock.LairFeature> LAIR_FEATURE = VerdureBlocks.FEATURES.register("grotto_lair",
            LairMoundBlock.LairFeature::new);

    private static BlockBehaviour.Properties planks() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_PINK).instrument(NoteBlockInstrument.BASS).strength(2F, 3F)
                .sound(SoundType.WOOD).ignitedByLava();
    }

    private static BlockBehaviour.Properties plant() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.GRASS)
                .offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY);
    }

    private static RegistryObject<RotatedPillarBlock> log(String id, MapColor color) {
        return BLOCKS.register(id, () -> new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(color)
                .instrument(NoteBlockInstrument.BASS).strength(2F).sound(SoundType.WOOD).ignitedByLava()));
    }

    private static RegistryObject<Block> petals(String id, MapColor color, int light) {
        return BLOCKS.register(id, () -> new Block(BlockBehaviour.Properties.of().mapColor(color).strength(0.4F)
                .sound(SoundType.AZALEA_LEAVES).noOcclusion().lightLevel(s -> light).isViewBlocking((s, l, p) -> false)));
    }

    private static RegistryObject<Block> shingles(String id, MapColor color) {
        return BLOCKS.register(id, () -> new Block(BlockBehaviour.Properties.of().mapColor(color).strength(0.8F)
                .sound(SoundType.AZALEA_LEAVES).ignitedByLava()));
    }

    private static RegistryObject<GrottoFlowerBlock> flower(String id, MobEffect stew,
                                                           int seconds, int light) {
        return BLOCKS.register(id, () -> new GrottoFlowerBlock(stew, seconds, plant().lightLevel(s -> light)));
    }

    private static ForgeFlowingFluid.Properties bog() {
        return new ForgeFlowingFluid.Properties(BOG_WATER_TYPE, BOG_WATER, FLOWING_BOG_WATER).block(BOG_WATER_BLOCK)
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
    @Mod.EventBusSubscriber(modid = FloraFerox.MODID)
    public static final class Events {
        private Events() { }

        @SubscribeEvent
        static void strip(BlockEvent.BlockToolModificationEvent e) {
            if (e.getToolAction() != ToolActions.AXE_STRIP) return;
            BlockState s = e.getState();
            Block to = stripped(s.getBlock());
            if (to != null) e.setFinalState(to.withPropertiesOf(s));
        }

        @SubscribeEvent
        static void bogWater(LivingEvent.LivingTickEvent e) {
            BogWaterFluid.touch(e.getEntity());
        }
    }
}
