package com.floraferox;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

/** Flora Ferox's blocks: the twelve herbs' crops, the Grafting Bench with its menu, and the Thorn Hopper's den with its worldgen. */
public final class VerdureBlocks {
    private VerdureBlocks() { }

    public static final DeferredRegister<net.minecraft.world.level.block.Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, FloraFerox.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, FloraFerox.MODID);

    /** Each herb's crop, named for the herb as wheat's is (its seeds are the block's item). */
    public static final Map<Herb, RegistryObject<HerbCropBlock>> CROPS = new EnumMap<>(Herb.class);

    static {
        for (Herb h : Herb.values()) {
            CROPS.put(h, BLOCKS.register(h.id, () -> new HerbCropBlock(h, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT).noCollission().randomTicks().instabreak().sound(SoundType.CROP).pushReaction(PushReaction.DESTROY))));
        }
    }

    /** The Coil Snail's yam crop (its item, the yam, is its seed). */
    public static final RegistryObject<CoilYamBlock> COIL_YAMS = BLOCKS.register("coil_yams", () -> new CoilYamBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.PLANT).noCollission().randomTicks().instabreak().sound(SoundType.CROP).pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<GraftingBenchBlock> GRAFTING_BENCH = BLOCKS.register("grafting_bench", () -> new GraftingBenchBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD)));

    /** 1.24: turns a tamed mount into its bond (MountRules). */
    public static final RegistryObject<BondingStumpBlock> BONDING_STUMP = BLOCKS.register("bonding_stump", () -> new BondingStumpBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD).noOcclusion()));

    public static final RegistryObject<HopperDenBlock> HOPPER_DEN = BLOCKS.register("thorn_hopper_den", () -> new HopperDenBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.DIRT).strength(0.6F).randomTicks().sound(SoundType.ROOTED_DIRT)));

    /** The Dormant Behemoth's mound (docs/DESIGN.md section 14): the core, its dome, and the arena it raises. */
    public static final RegistryObject<BehemothCoreBlock> BEHEMOTH_CORE = BLOCKS.register("behemoth_core", () -> new BehemothCoreBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(-1F, 3600000F).lightLevel(s -> s.getValue(BehemothCoreBlock.SPENT) ? 0 : 12)
                    .sound(SoundType.SHROOMLIGHT).noLootTable()));
    public static final RegistryObject<net.minecraft.world.level.block.Block> BEHEMOTH_MOUND = BLOCKS.register("behemoth_mound", () -> new net.minecraft.world.level.block.Block(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(50F, 1200F).sound(SoundType.WART_BLOCK).noLootTable()));
    public static final RegistryObject<net.minecraft.world.level.block.Block> BEHEMOTH_ROOTS = BLOCKS.register("behemoth_roots", () -> new net.minecraft.world.level.block.Block(
            BlockBehaviour.Properties.of().mapColor(MapColor.CRIMSON_STEM).strength(1F).sound(SoundType.STEM).noLootTable()));
    public static final RegistryObject<net.minecraft.world.level.block.Block> BEHEMOTH_PILLAR = BLOCKS.register("behemoth_pillar", () -> new net.minecraft.world.level.block.Block(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(-1F, 3600000F).lightLevel(s -> 15).sound(SoundType.SHROOMLIGHT).noLootTable()));

    /** The three summoned bosses' homes (docs/DESIGN.md section 15): the King's throne and brambles, the Bloom's bud. */
    public static final RegistryObject<BriarThroneBlock> BRIAR_THRONE = BLOCKS.register("briar_throne", () -> new BriarThroneBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(-1F, 3600000F).sound(SoundType.WOOD).noLootTable()));
    public static final RegistryObject<BriarBrambleBlock> BRIAR_BRAMBLE = BLOCKS.register("briar_bramble", () -> new BriarBrambleBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().noOcclusion().strength(-1F, 3600000F).sound(SoundType.SWEET_BERRY_BUSH)
                    .pushReaction(PushReaction.BLOCK).noLootTable()));
    public static final RegistryObject<CarrionBudBlock> CARRION_BUD = BLOCKS.register("carrion_bud", () -> new CarrionBudBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).noCollission().noOcclusion().strength(-1F, 3600000F).sound(SoundType.SPORE_BLOSSOM)
                    .lightLevel(s -> s.getValue(CarrionBudBlock.SPENT) ? 0 : 6).noLootTable()));
    public static final RegistryObject<FrozenCocoonBlock> FROZEN_COCOON = BLOCKS.register("frozen_cocoon", () -> new FrozenCocoonBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.ICE).noOcclusion().strength(-1F, 3600000F).sound(SoundType.GLASS)
                    .lightLevel(s -> s.getValue(FrozenCocoonBlock.SPENT) ? 0 : 5).noLootTable()));

    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, FloraFerox.MODID);
    public static final RegistryObject<HopperDenBlock.DenFeature> DEN_FEATURE = FEATURES.register("thorn_hopper_den", HopperDenBlock.DenFeature::new);
    public static final RegistryObject<BehemothCoreBlock.MoundFeature> MOUND_FEATURE = FEATURES.register("behemoth_mound", BehemothCoreBlock.MoundFeature::new);
    public static final RegistryObject<BriarThroneBlock.ThroneFeature> THRONE_FEATURE = FEATURES.register("briar_throne", BriarThroneBlock.ThroneFeature::new);
    public static final RegistryObject<CarrionBudBlock.BudFeature> BUD_FEATURE = FEATURES.register("carrion_bud", CarrionBudBlock.BudFeature::new);
    public static final RegistryObject<FrozenCocoonBlock.CocoonFeature> COCOON_FEATURE = FEATURES.register("frozen_cocoon", FrozenCocoonBlock.CocoonFeature::new);

    public static final RegistryObject<MenuType<GraftingMenu>> GRAFTING_MENU = MENUS.register("grafting_bench",
            () -> new MenuType<>(GraftingMenu::new, FeatureFlags.DEFAULT_FLAGS));
}
