package com.floraferox;

import com.floraferox.VerdureRules.Ferox;
import com.floraferox.VerdureRules.Kind;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BlockItem;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

/**
 * The Flora Ferox items (docs/DESIGN.md, section 7): the mobs' spawn eggs; the herbs and their seeds; the genes and
 * the Grower's Almanacs; the tokens, charms and Seed Pellets; the weapons and the armour. Their textures, models, recipes
 * and tags come from tools/gen/verdure/content.py (the same ids).
 */
public final class VerdureItems {
    private VerdureItems() { }

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, FloraFerox.MODID);

    // 1.20.1: the 26.1 DeferredRegister.Items helpers
    static <T extends Item> RegistryObject<T> registerItem(String name, Function<Item.Properties, T> make, Supplier<Item.Properties> props) {
        return ITEMS.register(name, () -> make.apply(props.get()));
    }

    static <T extends Item> RegistryObject<T> registerItem(String name, Function<Item.Properties, T> make) {
        return registerItem(name, make, Item.Properties::new);
    }

    static RegistryObject<Item> registerSimpleItem(String name, Supplier<Item.Properties> props) {
        return registerItem(name, Item::new, props);
    }

    static RegistryObject<Item> registerSimpleItem(String name) {
        return registerSimpleItem(name, Item.Properties::new);
    }

    static RegistryObject<BlockItem> registerSimpleBlockItem(RegistryObject<? extends Block> block) {
        return ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties()));
    }

    public static final RegistryObject<SpawnEggItem> PULSE_GNAT_EGG = egg("pulse_gnat", VerdureEntities.PULSE_GNAT);
    public static final RegistryObject<SpawnEggItem> MIRE_GHAST_EGG = egg("mire_ghast", VerdureEntities.MIRE_GHAST);
    public static final RegistryObject<SpawnEggItem> DUSK_SPRIG_EGG = egg("dusk_sprig", VerdureEntities.DUSK_SPRIG);
    public static final RegistryObject<SpawnEggItem> MOON_TICK_EGG = egg("moon_tick", VerdureEntities.MOON_TICK);
    public static final RegistryObject<SpawnEggItem> BLOOMSPROUT_EGG = egg("bloomsprout", VerdureEntities.BLOOMSPROUT);
    public static final RegistryObject<SpawnEggItem> GLOWGILL_EGG = egg("glowgill", VerdureEntities.GLOWGILL);
    public static final RegistryObject<SpawnEggItem> DRIPLEAF_TOAD_EGG = egg("dripleaf_toad", VerdureEntities.DRIPLEAF_TOAD);
    public static final RegistryObject<SpawnEggItem> COIL_SNAIL_EGG = egg("coil_snail", VerdureEntities.COIL_SNAIL);
    public static final RegistryObject<SpawnEggItem> THORNLING_EGG = egg("thornling", VerdureEntities.THORNLING);
    // 1.24: the Thornling's rods, worn in Fundamentum's summon slot; one per look
    public static final RegistryObject<Item> THORNLING_ROD = rod("thornling_rod");
    public static final RegistryObject<Item> BURR_THORNLING_ROD = rod("burr_thornling_rod");
    public static final RegistryObject<Item> MOONTHORN_THORNLING_ROD = rod("moonthorn_thornling_rod");
    // 1.24: the Ember Gnats' hives (the Crimson Behemoth drops the first), worn in the summon slot; one per look
    public static final RegistryObject<SpawnEggItem> EMBER_GNAT_EGG = egg("ember_gnat", VerdureEntities.EMBER_GNAT);
    public static final RegistryObject<SpawnEggItem> RIME_MOTH_EGG = egg("rime_moth", VerdureEntities.RIME_MOTH);
    public static final RegistryObject<Item> EMBER_HIVE = rod("ember_hive");
    public static final RegistryObject<Item> RIME_COCOON = rod("rime_cocoon");
    public static final RegistryObject<Item> CRYSTAL_RIME_COCOON = rod("crystal_rime_cocoon");
    public static final RegistryObject<Item> LONG_TAIL_RIME_COCOON = rod("long_tail_rime_cocoon");
    public static final RegistryObject<Item> CINDER_SEED_HIVE = rod("cinder_seed_hive");
    public static final RegistryObject<Item> FLAME_TAIL_HIVE = rod("flame_tail_hive");

    // 1.24: the mounts' saddles, bardings, bonds (worn in Fundamentum's mount slot) and the two Weedwarden reagents
    public static final RegistryObject<Item> LEAFGUARD_SADDLE = rod("leafguard_saddle");
    public static final RegistryObject<Item> EMBERBARK_SADDLE = rod("emberbark_saddle");
    public static final RegistryObject<Item> RIMEBARK_SADDLE = rod("rimebark_saddle");
    public static final RegistryObject<MountGear.BardingItem> LEAFGUARD_BARDING = registerItem("leafguard_barding", MountGear.BardingItem::new,
            () -> new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final RegistryObject<MountGear.BardingItem> EMBERBARK_BARDING = registerItem("emberbark_barding", MountGear.BardingItem::new,
            () -> new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final RegistryObject<MountGear.BardingItem> RIMEBARK_BARDING = registerItem("rimebark_barding", MountGear.BardingItem::new,
            () -> new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final RegistryObject<Item> BONDING_TWINE = registerSimpleItem("bonding_twine");
    public static final RegistryObject<Item> CROWNSEED = registerSimpleItem("crownseed", () -> new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final java.util.Map<FeroxMount.Kind, RegistryObject<MountGear.BondItem>> BONDS = new java.util.EnumMap<>(FeroxMount.Kind.class);
    public static final java.util.Map<FeroxMount.Kind, RegistryObject<SpawnEggItem>> MOUNT_EGGS = new java.util.EnumMap<>(FeroxMount.Kind.class);

    static {
        for (FeroxMount.Kind k : FeroxMount.Kind.values()) {
            BONDS.put(k, registerItem(k.id + "_bond", MountGear.BondItem::new,
                    () -> new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
            MOUNT_EGGS.put(k, egg(k.id, () -> VerdureEntities.mount(k)));
        }
    }

    private static RegistryObject<Item> rod(String name) {
        return registerSimpleItem(name, () -> new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    }
    /** 1.2's six's eggs. */
    public static final java.util.Map<VerdureRules.Ferox, RegistryObject<SpawnEggItem>> FEROX_EGGS = new java.util.EnumMap<>(VerdureRules.Ferox.class);

    static {
        for (VerdureRules.Ferox f : VerdureRules.Ferox.values()) FEROX_EGGS.put(f, egg(f.id, () -> VerdureEntities.ferox(f)));
    }

    /** 1.4's wild mobs' eggs. */
    public static final java.util.Map<VerdureRules.Wild, RegistryObject<SpawnEggItem>> WILD_EGGS = new java.util.EnumMap<>(VerdureRules.Wild.class);

    static {
        for (VerdureRules.Wild w : VerdureRules.Wild.values()) WILD_EGGS.put(w, egg(w.id, () -> VerdureEntities.wild(w)));
    }

    private static RegistryObject<SpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type) {
        // 1.20.1: a Forge egg with no tint (each egg has its own texture, as on 26.1)
        return ITEMS.register(name + "_spawn_egg", () -> new ForgeSpawnEggItem(type, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    }

    // ---- the herbs ----------------------------------------------------------------------------------------------
    public static final Map<Herb, RegistryObject<Item>> HERBS = new EnumMap<>(Herb.class);
    public static final Map<Herb, RegistryObject<ItemNameBlockItem>> SEEDS = new EnumMap<>(Herb.class);

    static {
        for (Herb h : Herb.values()) {
            HERBS.put(h, registerSimpleItem(h.id));
            SEEDS.put(h, registerItem(h.id + "_seeds", p -> new ItemNameBlockItem(VerdureBlocks.CROPS.get(h).get(), p)));
        }
    }

    /** The Coil Yam: food like a carrot, and its own seed. */
    public static final RegistryObject<BlockItem> COIL_YAM = registerItem("coil_yam",
            p -> new ItemNameBlockItem(VerdureBlocks.COIL_YAMS.get(), p.food(net.minecraft.world.food.Foods.CARROT)));
    public static final RegistryObject<BlockItem> GRAFTING_BENCH = registerSimpleBlockItem(VerdureBlocks.GRAFTING_BENCH);
    public static final RegistryObject<BlockItem> BONDING_STUMP = registerSimpleBlockItem(VerdureBlocks.BONDING_STUMP);
    public static final RegistryObject<BlockItem> HOPPER_DEN = registerSimpleBlockItem(VerdureBlocks.HOPPER_DEN);
    public static final RegistryObject<Item> EMBER_GRAFT = registerSimpleItem("ember_graft", () -> new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final RegistryObject<Item> RIME_GRAFT = registerSimpleItem("rime_graft", () -> new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final RegistryObject<Item> GUIDE_1 = registerSimpleItem("growers_almanac_1", () -> new Item.Properties().stacksTo(1));
    public static final RegistryObject<Item> GUIDE_2 = registerSimpleItem("growers_almanac_2", () -> new Item.Properties().stacksTo(1));
    public static final RegistryObject<Item> GUIDE_3 = registerSimpleItem("growers_almanac_3", () -> new Item.Properties().stacksTo(1));
    public static final RegistryObject<Item> SEED_PELLET = registerSimpleItem("seed_pellet");

    // ---- the Crimson Behemoth's fight (docs/DESIGN.md section 14) -------------------------------------------------------
    public static final RegistryObject<BlockItem> BEHEMOTH_CORE = registerSimpleBlockItem(VerdureBlocks.BEHEMOTH_CORE);
    public static final RegistryObject<BlockItem> BEHEMOTH_MOUND = registerSimpleBlockItem(VerdureBlocks.BEHEMOTH_MOUND);
    public static final RegistryObject<RottingOfferingItem> ROTTING_OFFERING = registerItem("rotting_offering", RottingOfferingItem::new,
            () -> new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final RegistryObject<ThawingOfferingItem> THAWING_OFFERING = registerItem("thawing_offering", ThawingOfferingItem::new,
            () -> new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final RegistryObject<Item> BEHEMOTH_HIDE = registerSimpleItem("behemoth_hide", () -> new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final RegistryObject<Item> BEHEMOTH_HEART = registerSimpleItem("behemoth_heart", () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));

    // ---- the three summoned bosses (docs/DESIGN.md section 15) ---------------------------------------------------------
    public static final RegistryObject<BlockItem> BRIAR_THRONE = registerSimpleBlockItem(VerdureBlocks.BRIAR_THRONE);
    public static final RegistryObject<BlockItem> CARRION_BUD = registerSimpleBlockItem(VerdureBlocks.CARRION_BUD);
    public static final RegistryObject<BlockItem> FROZEN_COCOON = registerSimpleBlockItem(VerdureBlocks.FROZEN_COCOON);
    public static final RegistryObject<SummonItem> ROYAL_NECTAR = registerItem("royal_nectar", p -> new SummonItem(p,
            SummonItem.on((l, at) -> l.getBlockState(at).getBlock() instanceof HopperDenBlock), HopperDenBlock::wake), () -> new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final RegistryObject<SummonItem> THORNED_ROSE = registerItem("thorned_rose", p -> new SummonItem(p,
            SummonItem.on((l, at) -> l.getBlockState(at).getBlock() instanceof BriarThroneBlock), BriarThroneBlock::wake), () -> new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final RegistryObject<SummonItem> CARRION_BAIT = registerItem("carrion_bait", p -> new SummonItem(p, CarrionBudBlock::near, CarrionBudBlock::wake),
            () -> new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final RegistryObject<Item> ROYAL_THORNS = registerSimpleItem("royal_thorns", () -> new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final RegistryObject<Item> BRIAR_HEARTWOOD = registerSimpleItem("briar_heartwood", () -> new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final RegistryObject<Item> CARRION_PETAL = registerSimpleItem("carrion_petal", () -> new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final RegistryObject<Item> MATRIARCH_CREST = registerSimpleItem("matriarch_crest", () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final RegistryObject<Item> KINGS_ROSEHIP = registerSimpleItem("kings_rosehip", () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final RegistryObject<Item> CARRION_HEART = registerSimpleItem("carrion_heart", () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));

    // ---- the hunt's trophies and the charms the Weedwarden trades for them ---------------------------------------------
    public static final Map<Kind, RegistryObject<Item>> TOKENS = new EnumMap<>(Kind.class);
    public static final Map<Kind, RegistryObject<Item>> CHARMS = new EnumMap<>(Kind.class);

    static {
        for (Kind k : Kind.values()) {
            TOKENS.put(k, registerSimpleItem(Herb.of(k, 1).id + "_token"));
            CHARMS.put(k, registerSimpleItem(family(k) + "_charm", () -> new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
        }
    }

    // ---- 1.3: the six's own drops, the charms made of them, and the Burr Pellet (tools/gen/verdure/content.py TROPHIES) ----
    public static final Map<Ferox, RegistryObject<Item>> TROPHIES = new EnumMap<>(Ferox.class);
    public static final Map<Ferox, RegistryObject<Item>> FEROX_CHARMS = new EnumMap<>(Ferox.class);
    public static final RegistryObject<Item> BURR_PELLET = registerSimpleItem("burr_pellet");
    /** 1.5: the Peace Lily Charm (Truce): worn as a Curios charm, the creatures leave you be till you strike them. */
    public static final RegistryObject<Item> PEACE_LILY_CHARM = registerSimpleItem("peace_lily_charm",
            () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));

    static {
        for (Ferox f : Ferox.values()) {
            TROPHIES.put(f, registerSimpleItem(trophy(f)));
            FEROX_CHARMS.put(f, registerSimpleItem(charm(f), () -> new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
        }
    }

    public static String trophy(Ferox f) {
        return switch (f) {
            case SNAP_DRAKE -> "snapjaw_petal";
            case BURR_CRAWLER -> "hookburr";
            case LANTERN_LEECH -> "lantern_husk";
            case ORCHID_MANTIS -> "orchid_blade";
            case REED_WRETCH -> "cattail_fluff";
            case DEW_CRAB -> "sundew_glue";
        };
    }

    public static String charm(Ferox f) {
        return switch (f) {
            case SNAP_DRAKE -> "snapjaw_charm";
            case BURR_CRAWLER -> "hookburr_charm";
            case LANTERN_LEECH -> "lantern_charm";
            case ORCHID_MANTIS -> "orchid_charm";
            case REED_WRETCH -> "cattail_charm";
            case DEW_CRAB -> "sundew_charm";
        };
    }

    /** The family's short name ("dusk", "pulse", "moon", "mire"), as the charms' ids use it. */
    public static String family(Kind k) {
        return switch (k) {
            case DUSK_SPRIG -> "dusk";
            case PULSE_GNAT -> "pulse";
            case MOON_TICK -> "moon";
            case MIRE_GHAST -> "mire";
        };
    }

    // ---- the weapons: Cleavers (melee), Sceptres (magic), the guns (ranged), Whips (summon) ---------------------------
    private static TagKey<Item> herbTag(int tier) {
        return ItemTags.create(FloraFerox.id("herbs/tier" + tier));
    }

    /** 1.20.1: tiers (26.1 tool materials); the iron-like first strain is level 2, the others diamond's 3. */
    private static final Tier[] BLADE_MATERIAL = {null,
            new ForgeTier(2, 300, 6F, 2.0F, 14, BlockTags.NEEDS_IRON_TOOL, () -> Ingredient.of(herbTag(1))),
            new ForgeTier(3, 800, 7F, 3.0F, 12, BlockTags.NEEDS_DIAMOND_TOOL, () -> Ingredient.of(herbTag(2))),
            new ForgeTier(3, 1500, 8F, 3.5F, 12, BlockTags.NEEDS_DIAMOND_TOOL, () -> Ingredient.of(herbTag(3)))};
    private static final int[] STAFF_DURABILITY = {0, 250, 500, 900};
    private static final int[] GUN_DURABILITY = {0, 400, 800, 1500};
    private static final int[] LASH_DURABILITY = {0, 300, 600, 1200};
    private static final Rarity[] RARITY = {Rarity.COMMON, Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE};

    public static final Map<Herb, RegistryObject<Item>> WEAPONS = new EnumMap<>(Herb.class);

    private static final String[][] WEAPON_IDS = {
            {"mirecap_cleaver", "flare_cleaver", "rime_cleaver"},
            {"dusk_sceptre", "ember_sceptre", "rime_sceptre"},
            {"pulse_pistol", "scorch_spitter", "rime_repeater"},
            {"moonwisp_whip", "moonflare_whip", "moonrime_whip"}};

    static {
        for (int t = 1; t <= 3; t++) {
            final int tier = t;
            Tier mat = BLADE_MATERIAL[t];
            WEAPONS.put(Herb.of(Kind.MIRE_GHAST, t), registerItem(WEAPON_IDS[0][t - 1], p -> new VerdureWeapons.BudBlade(tier, mat, p),
                    () -> new Item.Properties().rarity(RARITY[tier])));
            WEAPONS.put(Herb.of(Kind.DUSK_SPRIG, t), registerItem(WEAPON_IDS[1][t - 1], p -> new VerdureWeapons.PetalStaff(tier, p),
                    () -> new Item.Properties().durability(STAFF_DURABILITY[tier]).rarity(RARITY[tier])));
            WEAPONS.put(Herb.of(Kind.PULSE_GNAT, t), registerItem(WEAPON_IDS[2][t - 1], p -> new VerdureWeapons.BloomGun(tier, p),
                    () -> new Item.Properties().durability(GUN_DURABILITY[tier]).rarity(RARITY[tier])));
            WEAPONS.put(Herb.of(Kind.MOON_TICK, t), registerItem(WEAPON_IDS[3][t - 1], VerdureWeapons.Whip::new,
                    () -> new Item.Properties().durability(LASH_DURABILITY[tier]).rarity(RARITY[tier])));
        }
    }

    /** 1.16, the Pulse family's real ranged weapons: a bow and a crossbow per strain (VerdureBows). */
    public static final Map<Herb, RegistryObject<Item>> BOWS = new EnumMap<>(Herb.class), CROSSBOWS = new EnumMap<>(Herb.class);

    public static final String[] BOW_IDS = {"heartstring_bow", "scorchstring_bow", "rimestring_bow"},
            CROSSBOW_IDS = {"pulse_arbalest", "scorch_arbalest", "rime_arbalest"};
    private static final int[] BOW_DURABILITY = {0, 450, 800, 1400};

    static {
        for (int t = 1; t <= 3; t++) {
            final int tier = t;
            BOWS.put(Herb.of(Kind.PULSE_GNAT, t), registerItem(BOW_IDS[t - 1], p -> new VerdureBows.HeartBow(tier, p),
                    () -> new Item.Properties().durability(BOW_DURABILITY[tier]).rarity(RARITY[tier])));
            CROSSBOWS.put(Herb.of(Kind.PULSE_GNAT, t), registerItem(CROSSBOW_IDS[t - 1], p -> new VerdureBows.Arbalest(tier, p),
                    () -> new Item.Properties().durability(BOW_DURABILITY[tier]).rarity(RARITY[tier])));
        }
    }

    /**
     * 1.13, a grappling hook for each weapon: plain items that Fundamentum fires from its hook slot (key H), each one's
     * reach, speed and count in data/floraferox/fundamentum/hooks/ (tools/gen, content.HOOKS).
     */
    public static final Map<Herb, RegistryObject<Item>> HOOKS = new EnumMap<>(Herb.class);

    private static final String[][] HOOK_IDS = {
            {"mirecap_grapple", "flare_grapple", "rime_grapple"},
            {"dusk_tendril", "ember_tendril", "rime_tendril"},
            {"pulse_hook", "scorch_hook", "rime_hook"},
            {"moonwisp_grapnel", "moonflare_grapnel", "moonrime_grapnel"}};

    static {
        Kind[] line = {Kind.MIRE_GHAST, Kind.DUSK_SPRIG, Kind.PULSE_GNAT, Kind.MOON_TICK};
        for (int k = 0; k < 4; k++) {
            for (int t = 1; t <= 3; t++) {
                final int tier = t;
                HOOKS.put(Herb.of(line[k], t), registerSimpleItem(HOOK_IDS[k][t - 1], () -> new Item.Properties().stacksTo(1).rarity(RARITY[tier])));
            }
        }
    }

    /**
     * 1.14, wings for each armour tier: Fundamentum flies them from its wings slot (stats in data/floraferox/fundamentum/
     * wings/). 1.20.1: plain items (26.1 also drew them on the elytra model from an equipment asset).
     */
    public static final RegistryObject<Item>[] WINGS = wings();

    /** 1.20, the plant throwables (VerdureThrown; stats in data/floraferox/fundamentum/thrown/). The grenade and flask
     *  are used up; the leafrang comes back and the javelin is picked up again, so those two wear. */
    public static final RegistryObject<VerdureThrown.ThrowItem> RUNED_SEED = registerItem("runed_seed",
            p -> new VerdureThrown.ThrowItem(p, (l, s) -> new VerdureThrown.RunedSeed(VerdureEntities.RUNED_SEED.get(), l), VerdureThrown.THROW_COOLDOWN),
            () -> new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final RegistryObject<VerdureThrown.ThrowItem> SPORE_FLASK = registerItem("spore_flask",
            p -> new VerdureThrown.ThrowItem(p, (l, s) -> new VerdureThrown.SporeFlask(VerdureEntities.SPORE_FLASK.get(), l), VerdureThrown.THROW_COOLDOWN),
            () -> new Item.Properties().stacksTo(16));
    public static final RegistryObject<com.fundamentum.thrown.ThrownWeaponItem> LEAFRANG = registerItem("leafrang",
            com.fundamentum.thrown.ThrownWeaponItem::new, () -> new Item.Properties().durability(250));
    public static final RegistryObject<VerdureThrown.ThrowItem> THORN_JAVELIN = registerItem("thorn_javelin",
            p -> new VerdureThrown.ThrowItem(p, (l, s) -> new VerdureThrown.ThornJavelin(VerdureEntities.THORN_JAVELIN.get(), l), 0),
            () -> new Item.Properties().durability(200).rarity(Rarity.UNCOMMON));

    @SuppressWarnings("unchecked")
    private static RegistryObject<Item>[] wings() {
        String[] ids = {null, "leafwing", "emberwing", "rimewing"};
        RegistryObject<Item>[] out = new RegistryObject[4];
        for (int t = 1; t <= 3; t++) {
            final int tier = t;
            out[t] = registerSimpleItem(ids[t], () -> new Item.Properties().stacksTo(1).rarity(RARITY[tier]));
        }
        return out;
    }

    /** The texture path (in floraferox's namespace) worn wings are drawn with on the player, or null for anything else. */
    public static String wingTexture(net.minecraft.world.item.ItemStack stack) {
        for (int t = 1; t <= 3; t++) {
            if (!stack.isEmpty() && stack.is(WINGS[t].get())) return "textures/entity/equipment/wings/" + WINGS[t].getId().getPath() + ".png";
        }
        return null;
    }

    /** The sprites the shots are drawn with (Seedshot); not in the creative tab. */
    public static final Map<String, RegistryObject<Item>> SHOTS = new LinkedHashMap<>();

    static {
        for (String s : new String[] {"mire_arc", "flare_arc", "rime_arc", "dusk_mote", "ember_mote", "rime_mote",
                "pulse_dart", "flare_dart", "rime_dart"}) {
            SHOTS.put(s, registerSimpleItem(s));
        }
    }

    // ---- the armour: three platings with their boots, and twelve class helmets that complete a tier's set ----------
    private static final int[] ARMOR_DURABILITY = {0, 15, 25, 33};
    /** Helmet, plating, leggings (1.9), boots. */
    private static final int[][] ARMOR_DEFENSE = {null, {2, 6, 3, 2}, {3, 7, 5, 3}, {3, 8, 6, 4}};
    private static final float[] ARMOR_TOUGHNESS = {0F, 0F, 1F, 2.5F};
    private static final SoundEvent[] EQUIP = {null, SoundEvents.ARMOR_EQUIP_LEATHER, SoundEvents.ARMOR_EQUIP_CHAIN, SoundEvents.ARMOR_EQUIP_DIAMOND};

    /** 1.20.1: an armour material; its textures are textures/models/armor/<asset>_layer_1 and _layer_2. */
    static ArmorMaterial material(int tier, String asset) {
        int[] d = ARMOR_DEFENSE[tier];
        return new ArmorMaterial() {
            @Override
            public int getDurabilityForType(ArmorItem.Type type) {
                return ARMOR_DURABILITY[tier] * switch (type) { case HELMET -> 11; case CHESTPLATE -> 16; case LEGGINGS -> 15; case BOOTS -> 13; };
            }

            @Override
            public int getDefenseForType(ArmorItem.Type type) {
                return switch (type) {
                    case HELMET -> d[0];
                    case CHESTPLATE -> d[1];
                    case LEGGINGS -> d[2];
                    case BOOTS -> d[3];
                };
            }

            @Override public int getEnchantmentValue() { return 12; }
            @Override public SoundEvent getEquipSound() { return EQUIP[tier]; }
            @Override public Ingredient getRepairIngredient() { return Ingredient.of(herbTag(tier)); }
            @Override public String getName() { return FloraFerox.MODID + ":" + asset; }
            @Override public float getToughness() { return ARMOR_TOUGHNESS[tier]; }
            @Override public float getKnockbackResistance() { return 0F; }
        };
    }

    /** The boots, with their speed on top of the armour (26.1: extra attribute modifiers on the item). */
    public static class SpeedBoots extends ArmorItem {
        private static final UUID MOVE = UUID.nameUUIDFromBytes("floraferox:boots_speed".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        private static final UUID ATTACK = UUID.nameUUIDFromBytes("floraferox:boots_attack_speed".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        private final Multimap<Attribute, AttributeModifier> mods;

        public SpeedBoots(ArmorMaterial material, int tier, Properties p) {
            super(material, Type.BOOTS, p);
            ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
            b.putAll(super.getDefaultAttributeModifiers(EquipmentSlot.FEET));
            b.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(MOVE, "floraferox:boots_speed", BOOTS_MOVE[tier], AttributeModifier.Operation.MULTIPLY_BASE));
            if (BOOTS_ATTACK[tier] > 0) b.put(Attributes.ATTACK_SPEED,
                    new AttributeModifier(ATTACK, "floraferox:boots_attack_speed", BOOTS_ATTACK[tier], AttributeModifier.Operation.MULTIPLY_BASE));
            mods = b.build();
        }

        @Override
        public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
            return slot == EquipmentSlot.FEET ? mods : super.getDefaultAttributeModifiers(slot);
        }
    }

    private static final String[] PLATING_IDS = {null, "leafguard_plate", "emberbark_plate", "rimebark_plate"};
    private static final String[] LEGGINGS_IDS = {null, "leafguard_leggings", "emberbark_leggings", "rimebark_leggings"};
    private static final String[] BOOTS_IDS = {null, "leafguard_boots", "emberbark_boots", "rimebark_boots"};
    /** The boots' speed: movement, and from the second tier attack speed (Terraria's boots' bonuses). */
    private static final double[] BOOTS_MOVE = {0, 0.05, 0.10, 0.20};
    private static final double[] BOOTS_ATTACK = {0, 0, 0.10, 0.20};
    private static final String[][] HELMET_IDS = {null,
            {"leafguard_sallet", "leafguard_armet", "leafguard_cowl", "leafguard_visor"},
            {"emberbark_sallet", "emberbark_armet", "emberbark_cowl", "emberbark_visor"},
            {"rimebark_sallet", "rimebark_armet", "rimebark_cowl", "rimebark_visor"}};
    private static final Kind[] HELMET_KINDS = {Kind.DUSK_SPRIG, Kind.PULSE_GNAT, Kind.MOON_TICK, Kind.MIRE_GHAST};

    public static final RegistryObject<?>[] PLATINGS = new RegistryObject<?>[4];
    /** 1.9 (Oculifelis: "this mod needs leggings too"): worn with the plating, from the same armour material. */
    public static final RegistryObject<?>[] LEGGINGS = new RegistryObject<?>[4];
    public static final RegistryObject<?>[] BOOTS = new RegistryObject<?>[4];
    public static final Map<Herb, RegistryObject<Item>> HELMETS = new EnumMap<>(Herb.class);

    static {
        for (int t = 1; t <= 3; t++) {
            final int tier = t;
            ArmorMaterial set = material(t, PLATING_IDS[t]);
            PLATINGS[t] = registerItem(PLATING_IDS[t], p -> new ArmorItem(set, ArmorItem.Type.CHESTPLATE, p), () -> new Item.Properties().rarity(RARITY[tier]));
            LEGGINGS[t] = registerItem(LEGGINGS_IDS[t], p -> new ArmorItem(set, ArmorItem.Type.LEGGINGS, p), () -> new Item.Properties().rarity(RARITY[tier]));
            BOOTS[t] = registerItem(BOOTS_IDS[t], p -> new SpeedBoots(set, tier, p), () -> new Item.Properties().rarity(RARITY[tier]));
            for (int i = 0; i < 4; i++) {
                String hid = HELMET_IDS[t][i];
                ArmorMaterial own = material(t, hid);
                HELMETS.put(Herb.of(HELMET_KINDS[i], t), registerItem(hid, p -> new ArmorItem(own, ArmorItem.Type.HELMET, p), () -> new Item.Properties().rarity(RARITY[tier])));
            }
        }
    }
}
