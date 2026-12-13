package com.floraferox;

import com.floraferox.VerdureRules.Ferox;
import com.floraferox.VerdureRules.Kind;
import java.util.EnumMap;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.SimpleTier;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The Flora Ferox items (docs/DESIGN.md, section 7): the mobs' spawn eggs; the herbs and their seeds; the genes and
 * the Grower's Almanacs; the tokens, charms and Seed Pellets; the weapons and the armour. Their textures, models, recipes
 * and tags come from tools/gen/verdure/content.py (the same ids).
 */
public final class VerdureItems {
    private VerdureItems() { }

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FloraFerox.MODID);
    /** 1.21.1 keeps armour materials in a registry (26.1: plain values on the item). */
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, FloraFerox.MODID);

    public static final DeferredItem<DeferredSpawnEggItem> PULSE_GNAT_EGG = egg("pulse_gnat", VerdureEntities.PULSE_GNAT);
    public static final DeferredItem<DeferredSpawnEggItem> MIRE_GHAST_EGG = egg("mire_ghast", VerdureEntities.MIRE_GHAST);
    public static final DeferredItem<DeferredSpawnEggItem> DUSK_SPRIG_EGG = egg("dusk_sprig", VerdureEntities.DUSK_SPRIG);
    public static final DeferredItem<DeferredSpawnEggItem> MOON_TICK_EGG = egg("moon_tick", VerdureEntities.MOON_TICK);
    public static final DeferredItem<DeferredSpawnEggItem> BLOOMSPROUT_EGG = egg("bloomsprout", VerdureEntities.BLOOMSPROUT);
    public static final DeferredItem<DeferredSpawnEggItem> GLOWGILL_EGG = egg("glowgill", VerdureEntities.GLOWGILL);
    public static final DeferredItem<DeferredSpawnEggItem> DRIPLEAF_TOAD_EGG = egg("dripleaf_toad", VerdureEntities.DRIPLEAF_TOAD);
    public static final DeferredItem<DeferredSpawnEggItem> COIL_SNAIL_EGG = egg("coil_snail", VerdureEntities.COIL_SNAIL);
    public static final DeferredItem<DeferredSpawnEggItem> THORNLING_EGG = egg("thornling", VerdureEntities.THORNLING);
    // 1.24: the Thornling's rods, worn in Fundamentum's summon slot; one per look
    public static final DeferredItem<Item> THORNLING_ROD = rod("thornling_rod");
    public static final DeferredItem<Item> BURR_THORNLING_ROD = rod("burr_thornling_rod");
    public static final DeferredItem<Item> MOONTHORN_THORNLING_ROD = rod("moonthorn_thornling_rod");
    // 1.24: the Ember Gnats' hives (the Crimson Behemoth drops the first), worn in the summon slot; one per look
    public static final DeferredItem<DeferredSpawnEggItem> EMBER_GNAT_EGG = egg("ember_gnat", VerdureEntities.EMBER_GNAT);
    public static final DeferredItem<Item> EMBER_HIVE = rod("ember_hive");
    public static final DeferredItem<Item> CINDER_SEED_HIVE = rod("cinder_seed_hive");
    public static final DeferredItem<Item> FLAME_TAIL_HIVE = rod("flame_tail_hive");
    // 1.25: the Rime Moth's cocoons, worn in the summon slot; one per look
    public static final DeferredItem<DeferredSpawnEggItem> RIME_MOTH_EGG = egg("rime_moth", VerdureEntities.RIME_MOTH);
    public static final DeferredItem<Item> RIME_COCOON = rod("rime_cocoon");
    public static final DeferredItem<Item> CRYSTAL_RIME_COCOON = rod("crystal_rime_cocoon");
    public static final DeferredItem<Item> LONG_TAIL_RIME_COCOON = rod("long_tail_rime_cocoon");

    // 1.24: the mounts' saddles, bardings, bonds (worn in Fundamentum's mount slot) and the two Weedwarden reagents
    public static final DeferredItem<Item> LEAFGUARD_SADDLE = rod("leafguard_saddle");
    public static final DeferredItem<Item> EMBERBARK_SADDLE = rod("emberbark_saddle");
    public static final DeferredItem<Item> RIMEBARK_SADDLE = rod("rimebark_saddle");
    public static final DeferredItem<MountGear.BardingItem> LEAFGUARD_BARDING = ITEMS.registerItem("leafguard_barding", MountGear.BardingItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<MountGear.BardingItem> EMBERBARK_BARDING = ITEMS.registerItem("emberbark_barding", MountGear.BardingItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<MountGear.BardingItem> RIMEBARK_BARDING = ITEMS.registerItem("rimebark_barding", MountGear.BardingItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> BONDING_TWINE = ITEMS.registerSimpleItem("bonding_twine");
    public static final DeferredItem<Item> CROWNSEED = ITEMS.registerSimpleItem("crownseed", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final java.util.Map<FeroxMount.Kind, DeferredItem<MountGear.BondItem>> BONDS = new java.util.EnumMap<>(FeroxMount.Kind.class);
    public static final java.util.Map<FeroxMount.Kind, DeferredItem<DeferredSpawnEggItem>> MOUNT_EGGS = new java.util.EnumMap<>(FeroxMount.Kind.class);

    static {
        for (FeroxMount.Kind k : FeroxMount.Kind.values()) {
            BONDS.put(k, ITEMS.registerItem(k.id + "_bond", MountGear.BondItem::new,
                    new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
            MOUNT_EGGS.put(k, egg(k.id, () -> VerdureEntities.mount(k)));
        }
    }

    private static DeferredItem<Item> rod(String name) {
        return ITEMS.registerSimpleItem(name, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    }
    /** 1.2's six's eggs. */
    public static final java.util.Map<VerdureRules.Ferox, DeferredItem<DeferredSpawnEggItem>> FEROX_EGGS = new java.util.EnumMap<>(VerdureRules.Ferox.class);

    static {
        for (VerdureRules.Ferox f : VerdureRules.Ferox.values()) FEROX_EGGS.put(f, egg(f.id, () -> VerdureEntities.ferox(f)));
    }

    /** 1.4's wild mobs' eggs. */
    public static final java.util.Map<VerdureRules.Wild, DeferredItem<DeferredSpawnEggItem>> WILD_EGGS = new java.util.EnumMap<>(VerdureRules.Wild.class);

    static {
        for (VerdureRules.Wild w : VerdureRules.Wild.values()) WILD_EGGS.put(w, egg(w.id, () -> VerdureEntities.wild(w)));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type) {
        return ITEMS.registerItem(name + "_spawn_egg", p -> new DeferredSpawnEggItem(type, 0xFFFFFF, 0xFFFFFF, p), new Item.Properties());
    }

    // ---- the herbs ----------------------------------------------------------------------------------------------
    public static final Map<Herb, DeferredItem<Item>> HERBS = new EnumMap<>(Herb.class);
    public static final Map<Herb, DeferredItem<ItemNameBlockItem>> SEEDS = new EnumMap<>(Herb.class);

    static {
        for (Herb h : Herb.values()) {
            HERBS.put(h, ITEMS.registerSimpleItem(h.id));
            SEEDS.put(h, ITEMS.registerItem(h.id + "_seeds", p -> new ItemNameBlockItem(VerdureBlocks.CROPS.get(h).get(), p)));
        }
    }

    /** The Coil Yam: food like a carrot, and its own seed. */
    public static final DeferredItem<BlockItem> COIL_YAM = ITEMS.registerItem("coil_yam",
            p -> new ItemNameBlockItem(VerdureBlocks.COIL_YAMS.get(), p.food(net.minecraft.world.food.Foods.CARROT)));
    public static final DeferredItem<BlockItem> GRAFTING_BENCH = ITEMS.registerSimpleBlockItem(VerdureBlocks.GRAFTING_BENCH);
    public static final DeferredItem<BlockItem> BONDING_STUMP = ITEMS.registerSimpleBlockItem(VerdureBlocks.BONDING_STUMP);
    public static final DeferredItem<BlockItem> HOPPER_DEN = ITEMS.registerSimpleBlockItem(VerdureBlocks.HOPPER_DEN);
    public static final DeferredItem<Item> EMBER_GRAFT = ITEMS.registerSimpleItem("ember_graft", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> RIME_GRAFT = ITEMS.registerSimpleItem("rime_graft", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> GUIDE_1 = ITEMS.registerSimpleItem("growers_almanac_1", new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> GUIDE_2 = ITEMS.registerSimpleItem("growers_almanac_2", new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> GUIDE_3 = ITEMS.registerSimpleItem("growers_almanac_3", new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> SEED_PELLET = ITEMS.registerSimpleItem("seed_pellet");

    // ---- the Crimson Behemoth's fight (docs/DESIGN.md section 14) -------------------------------------------------------
    public static final DeferredItem<BlockItem> BEHEMOTH_CORE = ITEMS.registerSimpleBlockItem(VerdureBlocks.BEHEMOTH_CORE);
    public static final DeferredItem<BlockItem> BEHEMOTH_MOUND = ITEMS.registerSimpleBlockItem(VerdureBlocks.BEHEMOTH_MOUND);
    public static final DeferredItem<RottingOfferingItem> ROTTING_OFFERING = ITEMS.registerItem("rotting_offering", RottingOfferingItem::new,
            new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<ThawingOfferingItem> THAWING_OFFERING = ITEMS.registerItem("thawing_offering", ThawingOfferingItem::new,
            new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> BEHEMOTH_HIDE = ITEMS.registerSimpleItem("behemoth_hide", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> BEHEMOTH_HEART = ITEMS.registerSimpleItem("behemoth_heart", new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));

    // ---- the three summoned bosses (docs/DESIGN.md section 15) ---------------------------------------------------------
    public static final DeferredItem<BlockItem> BRIAR_THRONE = ITEMS.registerSimpleBlockItem(VerdureBlocks.BRIAR_THRONE);
    public static final DeferredItem<BlockItem> CARRION_BUD = ITEMS.registerSimpleBlockItem(VerdureBlocks.CARRION_BUD);
    public static final DeferredItem<BlockItem> FROZEN_COCOON = ITEMS.registerSimpleBlockItem(VerdureBlocks.FROZEN_COCOON);
    public static final DeferredItem<SummonItem> ROYAL_NECTAR = ITEMS.registerItem("royal_nectar", p -> new SummonItem(p,
            SummonItem.on((l, at) -> l.getBlockState(at).getBlock() instanceof HopperDenBlock), HopperDenBlock::wake), new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<SummonItem> THORNED_ROSE = ITEMS.registerItem("thorned_rose", p -> new SummonItem(p,
            SummonItem.on((l, at) -> l.getBlockState(at).getBlock() instanceof BriarThroneBlock), BriarThroneBlock::wake), new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<SummonItem> CARRION_BAIT = ITEMS.registerItem("carrion_bait", p -> new SummonItem(p, CarrionBudBlock::near, CarrionBudBlock::wake),
            new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> ROYAL_THORNS = ITEMS.registerSimpleItem("royal_thorns", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> BRIAR_HEARTWOOD = ITEMS.registerSimpleItem("briar_heartwood", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> CARRION_PETAL = ITEMS.registerSimpleItem("carrion_petal", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> MATRIARCH_CREST = ITEMS.registerSimpleItem("matriarch_crest", new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<Item> KINGS_ROSEHIP = ITEMS.registerSimpleItem("kings_rosehip", new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<Item> CARRION_HEART = ITEMS.registerSimpleItem("carrion_heart", new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));

    // ---- the hunt's trophies and the charms the Weedwarden trades for them ---------------------------------------------
    public static final Map<Kind, DeferredItem<Item>> TOKENS = new EnumMap<>(Kind.class);
    public static final Map<Kind, DeferredItem<Item>> CHARMS = new EnumMap<>(Kind.class);

    static {
        for (Kind k : Kind.values()) {
            TOKENS.put(k, ITEMS.registerSimpleItem(Herb.of(k, 1).id + "_token"));
            CHARMS.put(k, ITEMS.registerSimpleItem(family(k) + "_charm", new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
        }
    }

    // ---- 1.3: the six's own drops, the charms made of them, and the Burr Pellet (tools/gen/verdure/content.py TROPHIES) ----
    public static final Map<Ferox, DeferredItem<Item>> TROPHIES = new EnumMap<>(Ferox.class);
    public static final Map<Ferox, DeferredItem<Item>> FEROX_CHARMS = new EnumMap<>(Ferox.class);
    public static final DeferredItem<Item> BURR_PELLET = ITEMS.registerSimpleItem("burr_pellet");
    /** 1.5: the Peace Lily Charm (Truce): worn as a Curios charm, the creatures leave you be till you strike them. */
    public static final DeferredItem<Item> PEACE_LILY_CHARM = ITEMS.registerSimpleItem("peace_lily_charm",
            new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));

    static {
        for (Ferox f : Ferox.values()) {
            TROPHIES.put(f, ITEMS.registerSimpleItem(trophy(f)));
            FEROX_CHARMS.put(f, ITEMS.registerSimpleItem(charm(f), new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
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

    private static final Tier[] BLADE_MATERIAL = {null,
            new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, 300, 6F, 2.0F, 14, () -> Ingredient.of(herbTag(1))),
            new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 800, 7F, 3.0F, 12, () -> Ingredient.of(herbTag(2))),
            new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1500, 8F, 3.5F, 12, () -> Ingredient.of(herbTag(3)))};
    private static final int[] STAFF_DURABILITY = {0, 250, 500, 900};
    private static final int[] GUN_DURABILITY = {0, 400, 800, 1500};
    private static final int[] LASH_DURABILITY = {0, 300, 600, 1200};
    private static final Rarity[] RARITY = {Rarity.COMMON, Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE};

    public static final Map<Herb, DeferredItem<Item>> WEAPONS = new EnumMap<>(Herb.class);

    private static final String[][] WEAPON_IDS = {
            {"mirecap_cleaver", "flare_cleaver", "rime_cleaver"},
            {"dusk_sceptre", "ember_sceptre", "rime_sceptre"},
            {"pulse_pistol", "scorch_spitter", "rime_repeater"},
            {"moonwisp_whip", "moonflare_whip", "moonrime_whip"}};

    static {
        for (int t = 1; t <= 3; t++) {
            final int tier = t;
            Tier mat = BLADE_MATERIAL[t];
            WEAPONS.put(Herb.of(Kind.MIRE_GHAST, t), ITEMS.registerItem(WEAPON_IDS[0][t - 1], p -> new VerdureWeapons.BudBlade(tier, mat, p),
                    new Item.Properties().attributes(SwordItem.createAttributes(mat, 3, -2.4F)).rarity(RARITY[tier])));
            WEAPONS.put(Herb.of(Kind.DUSK_SPRIG, t), ITEMS.registerItem(WEAPON_IDS[1][t - 1], p -> new VerdureWeapons.PetalStaff(tier, p),
                    new Item.Properties().durability(STAFF_DURABILITY[tier]).rarity(RARITY[tier])));
            WEAPONS.put(Herb.of(Kind.PULSE_GNAT, t), ITEMS.registerItem(WEAPON_IDS[2][t - 1], p -> new VerdureWeapons.BloomGun(tier, p),
                    new Item.Properties().durability(GUN_DURABILITY[tier]).rarity(RARITY[tier])
                            .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false)));   // 1.8: only the inner heart shimmers
            WEAPONS.put(Herb.of(Kind.MOON_TICK, t), ITEMS.registerItem(WEAPON_IDS[3][t - 1], VerdureWeapons.Whip::new,
                    new Item.Properties().durability(LASH_DURABILITY[tier]).rarity(RARITY[tier])));
        }
    }

    /** 1.16, the Pulse family's real ranged weapons: a bow and a crossbow per strain (VerdureBows). */
    public static final Map<Herb, DeferredItem<Item>> BOWS = new EnumMap<>(Herb.class), CROSSBOWS = new EnumMap<>(Herb.class);

    public static final String[] BOW_IDS = {"heartstring_bow", "scorchstring_bow", "rimestring_bow"},
            CROSSBOW_IDS = {"pulse_arbalest", "scorch_arbalest", "rime_arbalest"};
    private static final int[] BOW_DURABILITY = {0, 450, 800, 1400};

    static {
        for (int t = 1; t <= 3; t++) {
            final int tier = t;
            BOWS.put(Herb.of(Kind.PULSE_GNAT, t), ITEMS.registerItem(BOW_IDS[t - 1], p -> new VerdureBows.HeartBow(tier, p),
                    new Item.Properties().durability(BOW_DURABILITY[tier]).rarity(RARITY[tier])));
            CROSSBOWS.put(Herb.of(Kind.PULSE_GNAT, t), ITEMS.registerItem(CROSSBOW_IDS[t - 1], p -> new VerdureBows.Arbalest(tier, p),
                    new Item.Properties().durability(BOW_DURABILITY[tier]).rarity(RARITY[tier])));
        }
    }

    /**
     * 1.13, a grappling hook for each weapon: plain items that Fundamentum fires from its hook slot (key H), each one's
     * reach, speed and count in data/floraferox/fundamentum/hooks/ (tools/gen, content.HOOKS).
     */
    public static final Map<Herb, DeferredItem<Item>> HOOKS = new EnumMap<>(Herb.class);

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
                HOOKS.put(Herb.of(line[k], t), ITEMS.registerSimpleItem(HOOK_IDS[k][t - 1], new Item.Properties().stacksTo(1).rarity(RARITY[tier])));
            }
        }
    }

    /**
     * 1.14, wings for each armour tier: Fundamentum flies them from its wings slot (stats in data/floraferox/fundamentum/
     * wings/). On 1.21.1 they are not drawn on the player (no equipment assets there).
     */
    public static final DeferredItem<Item>[] WINGS = wings();

    /** 1.20, the plant throwables (VerdureThrown; stats in data/floraferox/fundamentum/thrown/). The grenade and flask
     *  are used up; the leafrang comes back and the javelin is picked up again, so those two wear. */
    public static final DeferredItem<VerdureThrown.ThrowItem> RUNED_SEED = ITEMS.registerItem("runed_seed",
            p -> new VerdureThrown.ThrowItem(p, (l, s) -> new VerdureThrown.RunedSeed(VerdureEntities.RUNED_SEED.get(), l), VerdureThrown.THROW_COOLDOWN),
            new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<VerdureThrown.ThrowItem> SPORE_FLASK = ITEMS.registerItem("spore_flask",
            p -> new VerdureThrown.ThrowItem(p, (l, s) -> new VerdureThrown.SporeFlask(VerdureEntities.SPORE_FLASK.get(), l), VerdureThrown.THROW_COOLDOWN),
            new Item.Properties().stacksTo(16));
    public static final DeferredItem<com.fundamentum.thrown.ThrownWeaponItem> LEAFRANG = ITEMS.registerItem("leafrang",
            com.fundamentum.thrown.ThrownWeaponItem::new, new Item.Properties().durability(250));
    public static final DeferredItem<VerdureThrown.ThrowItem> THORN_JAVELIN = ITEMS.registerItem("thorn_javelin",
            p -> new VerdureThrown.ThrowItem(p, (l, s) -> new VerdureThrown.ThornJavelin(VerdureEntities.THORN_JAVELIN.get(), l), 0),
            new Item.Properties().durability(200).rarity(Rarity.UNCOMMON));

    @SuppressWarnings("unchecked")
    private static DeferredItem<Item>[] wings() {
        String[] ids = {null, "leafwing", "emberwing", "rimewing"};
        DeferredItem<Item>[] out = new DeferredItem[4];
        for (int t = 1; t <= 3; t++) {
            final int tier = t;
            // 1.21.1 has no equipment assets or equippable component: a plain item for Fundamentum's wings slot (not drawn)
            out[t] = ITEMS.registerSimpleItem(ids[t], new Item.Properties().stacksTo(1).rarity(RARITY[tier]));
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
    public static final Map<String, DeferredItem<Item>> SHOTS = new LinkedHashMap<>();

    static {
        for (String s : new String[] {"mire_arc", "flare_arc", "rime_arc", "dusk_mote", "ember_mote", "rime_mote",
                "pulse_dart", "flare_dart", "rime_dart"}) {
            SHOTS.put(s, ITEMS.registerSimpleItem(s));
        }
    }

    // ---- the armour: three platings with their boots, and twelve class helmets that complete a tier's set ----------
    private static final int[] ARMOR_DURABILITY = {0, 15, 25, 33};
    /** Helmet, plating, leggings (1.9), boots. */
    private static final int[][] ARMOR_DEFENSE = {null, {2, 6, 3, 2}, {3, 7, 5, 3}, {3, 8, 6, 4}};
    private static final float[] ARMOR_TOUGHNESS = {0F, 0F, 1F, 2.5F};
    private static final Holder<SoundEvent>[] EQUIP = equipSounds();

    @SuppressWarnings("unchecked")
    private static Holder<SoundEvent>[] equipSounds() {
        return new Holder[] {null, SoundEvents.ARMOR_EQUIP_LEATHER, SoundEvents.ARMOR_EQUIP_CHAIN, SoundEvents.ARMOR_EQUIP_DIAMOND};
    }

    static Holder<ArmorMaterial> material(int tier, String asset) {
        return ARMOR_MATERIALS.register(asset, () -> {
            Map<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
            int[] d = ARMOR_DEFENSE[tier];
            defense.put(ArmorItem.Type.HELMET, d[0]);
            defense.put(ArmorItem.Type.CHESTPLATE, d[1]);
            defense.put(ArmorItem.Type.LEGGINGS, d[2]);
            defense.put(ArmorItem.Type.BOOTS, d[3]);
            defense.put(ArmorItem.Type.BODY, 0);
            // worn texture: textures/models/armor/<asset>_layer_1/_layer_2.png (copied by tools/port/1.21.1/resources.py)
            return new ArmorMaterial(defense, 12, EQUIP[tier], () -> Ingredient.of(herbTag(tier)),
                    List.of(new ArmorMaterial.Layer(FloraFerox.id(asset))), ARMOR_TOUGHNESS[tier], 0F);
        });
    }

    private static Item.Properties armour(int tier, ArmorItem.Type type) {
        return new Item.Properties().durability(type.getDurability(ARMOR_DURABILITY[tier])).rarity(RARITY[tier]);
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

    public static final DeferredItem<?>[] PLATINGS = new DeferredItem<?>[4];
    /** 1.9 (Oculifelis: "this mod needs leggings too"): worn with the plating, from the same armour material. */
    public static final DeferredItem<?>[] LEGGINGS = new DeferredItem<?>[4];
    public static final DeferredItem<?>[] BOOTS = new DeferredItem<?>[4];
    public static final Map<Herb, DeferredItem<Item>> HELMETS = new EnumMap<>(Herb.class);

    static {
        for (int t = 1; t <= 3; t++) {
            final int tier = t;
            Holder<ArmorMaterial> set = material(t, PLATING_IDS[t]);
            PLATINGS[t] = ITEMS.registerItem(PLATING_IDS[t], p -> new ArmorItem(set, ArmorItem.Type.CHESTPLATE, p), armour(tier, ArmorItem.Type.CHESTPLATE));
            LEGGINGS[t] = ITEMS.registerItem(LEGGINGS_IDS[t], p -> new ArmorItem(set, ArmorItem.Type.LEGGINGS, p), armour(tier, ArmorItem.Type.LEGGINGS));
            BOOTS[t] = ITEMS.registerItem(BOOTS_IDS[t], p -> new ArmorItem(set, ArmorItem.Type.BOOTS, p) {
                @Override
                public ItemAttributeModifiers getDefaultAttributeModifiers() {
                    ItemAttributeModifiers mods = super.getDefaultAttributeModifiers().withModifierAdded(Attributes.MOVEMENT_SPEED,
                            new AttributeModifier(FloraFerox.id("boots_speed"), BOOTS_MOVE[tier], AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.FEET);
                    if (BOOTS_ATTACK[tier] > 0) mods = mods.withModifierAdded(Attributes.ATTACK_SPEED,
                            new AttributeModifier(FloraFerox.id("boots_attack_speed"), BOOTS_ATTACK[tier], AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.FEET);
                    return mods;
                }
            }, armour(tier, ArmorItem.Type.BOOTS));
            for (int i = 0; i < 4; i++) {
                String hid = HELMET_IDS[t][i];
                Holder<ArmorMaterial> own = material(t, hid);
                HELMETS.put(Herb.of(HELMET_KINDS[i], t), ITEMS.<Item>registerItem(hid, p -> new ArmorItem(own, ArmorItem.Type.HELMET, p), armour(tier, ArmorItem.Type.HELMET)));
            }
        }
    }
}
