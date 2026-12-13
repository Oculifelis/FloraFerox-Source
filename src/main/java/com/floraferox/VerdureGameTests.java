package com.floraferox;

import com.floraferox.VerdureRules.DamageClass;
import com.floraferox.VerdureRules.Kind;
import com.floraferox.VerdureRules.Wild;
import java.util.UUID;
import java.util.function.IntUnaryOperator;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;

/**
 * Flora Ferox's mobs (docs/DESIGN.md, section 6): each brain's cadence, the class weakness, each mob's attack
 * landing on real prey, the Dusk Sprig rooting by day, the harvest waking its family, and each mob's drops (a little
 * of its plant). The prey is a still pig, so no test needs a player in the world. Each test is its own batch; every
 * step is scheduled up front (no delays fanned out from callbacks).
 */
@net.minecraftforge.gametest.GameTestHolder(FloraFerox.MODID)
public final class VerdureGameTests {
    private VerdureGameTests() { }

    private static final String ARENA = FloraFerox.MODID + ":gametest/arena";
    private static final BlockPos MIDDLE = Port120.arena(16, 1, 16);

    record Test(String name, Consumer<GameTestHelper> body, int maxTicks) {}

    private static final List<Test> BASE = List.of(
        new Test("brains_run_their_cadences", VerdureGameTests::verdureBrainsRunTheirCadences, 20),
        new Test("each_takes_full_damage_only_from_its_familys_class", VerdureGameTests::eachTakesFullDamageOnlyFromItsFamilysClass, 20),
        new Test("pulse_gnat_darts_through_its_prey", VerdureGameTests::pulseGnatDartsThroughItsPrey, 200),
        new Test("mire_ghast_raises_its_arms_then_slams", VerdureGameTests::mireGhastRaisesItsArmsThenSlams, 200),
        new Test("dusk_sprig_lunges_and_bites", VerdureGameTests::duskSprigLungesAndBites, 240),
        new Test("dusk_sprig_roots_by_day", VerdureGameTests::duskSprigRootsByDay, 40),
        new Test("moon_tick_hops_onto_its_prey", VerdureGameTests::moonTickHopsOntoItsPrey, 240),
        new Test("harvest_wakes_the_family", VerdureGameTests::harvestWakesTheFamily, 20),
        new Test("each_drops_a_little_of_its_plant", VerdureGameTests::eachDropsALittleOfItsPlant, 20),
        // 1.1 (VerdureGearTests)
        new Test("splicing_breeds_the_strains", VerdureGearTests::splicingBreedsTheStrains, 20),
        new Test("grown_herb_wakes_its_monster_and_drops_itself", VerdureGearTests::grownHerbWakesItsMonsterAndDropsItself, 20),
        new Test("herbs_brew_their_familys_drink", VerdureGearTests::herbsBrewTheirFamilysDrink, 20),
        new Test("class_bonuses_and_moons_spite", VerdureGearTests::classBonusesAndLunarScorn, 20),
        new Test("sets_and_fireproofing", VerdureGearTests::setsAndFireproofing, 20),
        new Test("weapons_fire", VerdureGearTests::weaponsFire, 20),
        new Test("sceptre_supports", VerdureGearTests::sceptreSupports, 20),
        new Test("helmet_set_effects", VerdureGearTests::helmetSetEffects, 20),
        new Test("hooks_upgrade_as_the_weapons_do", VerdureGearTests::hooksUpgradeAsTheWeaponsDo, 20),
        new Test("wings_fly_further_each_tier", VerdureGearTests::wingsFlyFurtherEachTier, 20),
        new Test("whips_crack", VerdureGearTests::whipsCrack, 160),
        new Test("the_weedwarden_keeps_the_grafting_bench", VerdureGearTests::theWeedwardenKeepsTheGraftingBench, 20),
        // the looks (LookTests, DESIGN.md section 12)
        new Test("every_look_is_there", LookTests::everyLookIsThere, 20),
        new Test("natural_rolls_are_weighted", LookTests::naturalRollsAreWeighted, 20),
        new Test("herb_strains_set_the_look", LookTests::herbStrainsSetTheLook, 20),
        new Test("items_give_their_look", LookTests::itemsGiveTheirLook, 20),
        new Test("the_look_is_saved", LookTests::theLookIsSaved, 20),
        new Test("the_new_species", LookTests::theNewSpecies, 20),
        new Test("boss_looks_come_by_biome", LookTests::bossLooksComeByBiome, 20),
        new Test("behemoth_grows_by_phase", LookTests::behemothGrowsByPhase, 20),
        new Test("matriarch_opens_by_phase", LookTests::matriarchOpensByPhase, 40),
        // the elements (ElementTests, DESIGN.md section 13)
        new Test("every_mob_hits_with_its_element", ElementTests::everyMobHitsWithItsElement, 20),
        new Test("looks_change_the_element", ElementTests::looksChangeTheElement, 20),
        new Test("strong_and_weak", ElementTests::strongAndWeak, 20),
        new Test("spore_flash", ElementTests::sporeFlash, 40),
        // 1.2's six (FeroxTests)
        new Test("ferox_brains_tell_then_strike", FeroxTests::brainsTellThenStrike, 20),
        new Test("ferox_take_full_damage_only_from_their_familys_class", FeroxTests::eachTakesFullDamageOnlyFromItsFamilysClass, 20),
        new Test("snap_drake_strikes_its_prey", h -> FeroxTests.strikesItsPrey(h, VerdureRules.Ferox.SNAP_DRAKE), 240),
        new Test("reed_wretch_strikes_its_prey", h -> FeroxTests.strikesItsPrey(h, VerdureRules.Ferox.REED_WRETCH), 240),
        new Test("lantern_leech_strikes_its_prey", h -> FeroxTests.strikesItsPrey(h, VerdureRules.Ferox.LANTERN_LEECH), 400), // slow to close in on a busy server
        new Test("burr_crawler_strikes_its_prey", h -> FeroxTests.strikesItsPrey(h, VerdureRules.Ferox.BURR_CRAWLER), 240),
        new Test("orchid_mantis_strikes_its_prey", h -> FeroxTests.strikesItsPrey(h, VerdureRules.Ferox.ORCHID_MANTIS), 240),
        new Test("dew_crab_strikes_its_prey", h -> FeroxTests.strikesItsPrey(h, VerdureRules.Ferox.DEW_CRAB), 240),
        new Test("ferox_drop_a_little_of_their_plant", FeroxTests::eachDropsALittleOfItsPlant, 20),
        // 1.3
        new Test("trophies_gate_the_strains", FeroxTests::trophiesGateTheStrains, 20),
        new Test("ferox_charms_work", FeroxTests::feroxCharmsWork, 20),
        new Test("charms_worn_in_curios", FeroxTests::charmsWornInCurios, 20),
        new Test("later_strains_wake_the_new_hunters", FeroxTests::laterStrainsWakeTheNewHunters, 20),
        new Test("burr_pellets_load_the_guns", FeroxTests::burrPelletsLoadTheGuns, 20)
    );
    /** 1.4's wild mobs (WildTests): one strike test each, then the rest. */
    private static final List<Test> TESTS = java.util.stream.Stream.of(BASE.stream(),
            java.util.Arrays.stream(VerdureRules.Wild.values()).map(w -> new Test(w.id + "_strikes_its_prey", h -> WildTests.strikesItsPrey(h, w), 300)),
            java.util.stream.Stream.of(
                    new Test("wild_brains_tell_then_strike", WildTests::brainsTellThenStrike, 20),
                    new Test("wild_take_full_damage_only_from_their_familys_class", WildTests::eachTakesFullDamageOnlyFromItsFamilysClass, 20),
                    new Test("wild_drop_their_own", WildTests::eachDropsItsOwn, 20),
                    new Test("wild_neutral_ones_wait_to_be_hurt", WildTests::neutralOnesWaitToBeHurt, 100),
                    new Test("end_fliers_cross_air", WildTests::endFliersCrossAir, 160),
                    // 1.5: their own ways and the Peace Lily Charm (AiTests)
                    new Test("truce_spares_the_wearer_till_struck", AiTests::truceSparesTheWearerTillStruck, 20),
                    new Test("root_grub_burrows_and_erupts", AiTests::rootGrubBurrowsAndErupts, 300),
                    new Test("wild_mob_act_saves_and_loads", AiTests::wildMobActSavesAndLoads, 20),
                    new Test("briar_king_charges", AiTests::briarKingCharges, 300),
                    new Test("behemoth_roars_into_its_phases", WildTests::behemothRoarsIntoItsPhases, 60),
                    new Test("behemoth_flare_takes_more", WildTests::behemothFlareTakesMore, 120),
                    new Test("hoarfrost_bloom_throws_and_breathes", WildTests::hoarfrostBloomThrowsAndBreathes, 300),
                    new Test("hoarfrost_cloud_slows_and_freezes", WildTests::hoarfrostCloudSlowsAndFreezes, 30),
                    new Test("neutral_ones_call_their_kind", AiTests::neutralOnesCallTheirKind, 20),
                    new Test("bell_stalker_knows_when_watched", AiTests::bellStalkerKnowsWhenWatched, 20),
                    // 1.5.3: the Thorn Hopper's den
                    new Test("hopper_den_keeps_its_brood", WildTests::hopperDenKeepsItsBrood, 20),
                    // 2.2: the summoned three (DESIGN.md section 15)
                    new Test("thorn_matriarch_calls_at_her_thresholds", WildTests::matriarchThresholds, 240),
                    new Test("briar_king_roars_at_his_thresholds", WildTests::kingThresholds, 240),
                    new Test("carrion_bloom_wilts_at_its_thresholds", WildTests::bloomThresholds, 240),
                    new Test("thorn_matriarch_ring_rises_and_falls", WildTests::matriarchRing, 20),
                    new Test("briar_king_wall_rises_and_falls", WildTests::kingRing, 20),
                    new Test("carrion_bloom_vines_rise_and_fall", WildTests::bloomVines, 20),
                    new Test("carrion_bloom_stays_rooted", WildTests::bloomStaysRooted, 300),
                    // the Lush Caves grazers (DESIGN.md section 16)
                    new Test("cave_grazer_spawns_and_keeps_to_itself", CaveGrazerTests::spawns, 80),
                    new Test("cave_grazer_answers_then_calms", CaveGrazerTests::answersThenCalms, 300),
                    new Test("cave_grazer_breeds", CaveGrazerTests::breeds, 300),
                    new Test("cave_grazer_pollinates", CaveGrazerTests::pollinates, 400),
                    new Test("coil_snail_hides_then_rams", CaveGrazerTests::snailHides, 300),
                    new Test("summoned_bosses_drop_their_spoils", WildTests::bossesDropTheirSpoils, 20),
                    new Test("boss_checklist_entries_resolve", CompatTests::bossChecklistEntriesResolve, 20),
                    // 1.8: the seed guns' enchantments (GunEnchantTests)
                    new Test("gun_enchantments_are_data", GunEnchantTests::gunEnchantmentsAreData, 20),
                    new Test("gun_enchantments_change_the_shot", GunEnchantTests::gunEnchantmentsChangeTheShot, 20),
                    new Test("seed_guns_fire_on_the_trigger", GunEnchantTests::seedGunsFireOnTheTrigger, 20),
                    // 1.16: the bows and crossbows (BowTests)
                    new Test("bow_seed_bursts", BowTests::bowSeedBursts, 60),
                    new Test("arbalest_roots_the_first", BowTests::arbalestRootsTheFirst, 20),
                    new Test("ranged_set_winds_faster", BowTests::rangedSetWindsFaster, 20),
                    // 1.21: the deep grottoes (GrottoTests, DESIGN.md section 18)
                    new Test("grotto_bosses_spawn", GrottoTests::bossesSpawn, 20),
                    new Test("grotto_offering_wakes_the_boss", GrottoTests::offeringWakesTheBoss, 20),
                    new Test("grotto_bags_hold_their_spoils", GrottoTests::bagsHoldTheirSpoils, 20),
                    new Test("grotto_bone_meal_grows_the_tree", GrottoTests::boneMealGrowsTheTree, 20),
                    // odd cases (EdgeTests)
                    new Test("peaceful_sends_monsters_away", EdgeTests::peacefulSendsMonstersAway, 20),
                    new Test("summons_refuse_on_peaceful", EdgeTests::summonsRefuseOnPeaceful, 20),
                    new Test("discarded_bosses_free_their_homes", EdgeTests::discardedBossesFreeTheirHomes, 20),
                    new Test("every_block_handled_every_way", EdgeTests::everyBlockHandledEveryWay, 20),
                    new Test("every_item_used_every_way", EdgeTests::everyItemUsedEveryWay, 20),
                    // 1.24: the summons (PetTests)
                    new Test("thornling_leaps_and_bites", PetTests::thornlingLeapsAndBites, 200),
                    new Test("thornling_takes_no_fall_damage", PetTests::thornlingTakesNoFallDamage, 100),
                    new Test("rods_call_thornlings", PetTests::rodsCallThornlings, 20),
                    new Test("ember_hives_drop_and_craft", PetTests::emberHivesDropAndCraft, 20),
                    new Test("ember_gnat_stings_and_ignites", PetTests::emberGnatStingsAndIgnites, 200),
                    // 1.25: the Frozen Cocoon (EdgeTests)
                    new Test("frozen_cocoon_wakes_and_rests", EdgeTests::frozenCocoonWakesAndRests, 20),
                    // 1.25: the Rime Moth (PetTests)
                    new Test("rime_cocoons_craft_and_call", PetTests::rimeCocoonsCraftAndCall, 20),
                    new Test("rime_moth_stings_and_slows", PetTests::rimeMothStingsAndSlows, 200),
                    new Test("rime_moth_freezes_the_marked", PetTests::rimeMothFreezesTheMarked, 320),
                    // 1.26: every boss keeps its own bar look, name tags too
                    new Test("boss_bars_keep_their_look", VerdureGameTests::bossBarsKeepTheirLook, 20),
                    new Test("dead_bosses_stay_dead", VerdureGameTests::deadBossesStayDead, 20),
                    // 1.24: the mounts (MountTests)
                    new Test("offering_then_riding_tames", MountTests::offeringThenRidingTames, 400),
                    new Test("stump_makes_the_bond", MountTests::stumpMakesTheBond, 20),
                    new Test("wounded_mount_reloads", MountTests::woundedMountReloads, 20),
                    new Test("bond_keeps_health", MountTests::bondKeepsHealth, 20),
                    new Test("gore_types_follow_the_look", MountTests::goreTypesFollowTheLook, 20),
                    new Test("boar_charge_gores", MountTests::boarChargeGores, 100),
                    new Test("vinewyrm_bursts_in_water", MountTests::vinewyrmBurstsInWater, 40),
                    new Test("leshy_stomp_slows",MountTests::leshyStompSlows, 100),
                    new Test("beetle_shell_blocks", MountTests::beetleShellBlocks, 20),
                    new Test("tier_stats_spread", MountTests::tierStatsSpread, 20),
                    new Test("barding_adds_armor", MountTests::bardingAddsArmor, 20),
                    new Test("bond_keeps_barding", MountTests::bondKeepsBarding, 20),
                    new Test("stump_and_barding_recipes", MountTests::stumpAndBardingRecipes, 20)),
            java.util.Arrays.stream(EdgeTests.Ground.values()).map(g -> new Test("every_mob_on_" + g.name().toLowerCase(java.util.Locale.ROOT),
                    h -> EdgeTests.everyMobOnOddGround(h, g), 200)))
            .flatMap(x -> x).toList();

    /** 1.20.1: a short pause after the arena is placed; {@link #settle} then makes sure the arena is really ready. */
    private static final long SETUP_TICKS = 5L;
    /** Blocks around the 33-block arena that must be loaded and clear: covers the widest lookup a test makes. */
    private static final int ARENA_MARGIN = 8, ARENA_SIZE = 33;
    private static final long SETTLE_LIMIT_NANOS = 30_000_000_000L;
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();

    /**
     * 1.20.1: runs before every test body. A freshly placed arena is force-loaded, but its chunks become entity-ticking
     * only once the chunk system catches up, and a fixed number of setup ticks is not always enough. Until then any
     * entity added there sits in a hidden section that getEntities never finds. So the pending chunk work is done here,
     * on the server thread, until every chunk under the arena (and its margin) is entity-ticking. Then entities left
     * in that area by earlier tests (strays, or mobs still in their death animation) are removed, so each test counts
     * only what it made.
     */
    static void settle(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos a = h.absolutePos(new BlockPos(-ARENA_MARGIN, 0, -ARENA_MARGIN));
        BlockPos b = h.absolutePos(new BlockPos(ARENA_SIZE + ARENA_MARGIN, 0, ARENA_SIZE + ARENA_MARGIN));
        int x0 = Math.min(a.getX(), b.getX()), x1 = Math.max(a.getX(), b.getX());
        int z0 = Math.min(a.getZ(), b.getZ()), z1 = Math.max(a.getZ(), b.getZ());
        long start = System.nanoTime();
        int waits = 0;
        while (!entityTicking(level, x0, z0, x1, z1)) {
            if (System.nanoTime() - start > SETTLE_LIMIT_NANOS) {
                throw new net.minecraft.gametest.framework.GameTestAssertException("the arena never became entity-ticking");
            }
            if (!level.getChunkSource().pollTask()) java.util.concurrent.locks.LockSupport.parkNanos(1_000_000L);
            waits++;
        }
        if (waits > 0) LOG.info("Test arena at {} became entity-ticking after {} ms of chunk work", h.absolutePos(BlockPos.ZERO),
                (System.nanoTime() - start) / 1_000_000L);
        net.minecraft.world.phys.AABB area = new net.minecraft.world.phys.AABB(x0, level.getMinBuildHeight(), z0,
                x1 + 1, level.getMaxBuildHeight(), z1 + 1);
        for (net.minecraft.world.entity.Entity e : level.getEntities((net.minecraft.world.entity.Entity) null, area,
                e -> !(e instanceof net.minecraft.world.entity.player.Player))) {
            e.discard();
        }
    }

    private static boolean entityTicking(ServerLevel level, int x0, int z0, int x1, int z1) {
        for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) {
            for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
                if (!level.isPositionEntityTicking(new BlockPos(cx << 4, 0, cz << 4))) return false;
            }
        }
        return true;
    }

    /** 1.20.1: every test is made here, each its own batch (26.1 registers test instances by event). */
    @net.minecraft.gametest.framework.GameTestGenerator
    public static java.util.Collection<net.minecraft.gametest.framework.TestFunction> tests() {
        List<net.minecraft.gametest.framework.TestFunction> out = new java.util.ArrayList<>();
        for (Test t : TESTS) out.add(new net.minecraft.gametest.framework.TestFunction(FloraFerox.MODID + "." + t.name(),
                FloraFerox.MODID + "." + t.name(), ARENA, net.minecraft.world.level.block.Rotation.NONE, t.maxTicks(), SETUP_TICKS, true, h -> {
                    settle(h);
                    t.body().accept(h);
                }));
        return out;
    }

    private static final IntUnaryOperator NO_RANDOM = bound -> 0;

    static <T extends Mob> T spawn(GameTestHelper h, EntityType<T> type, Vec3 rel) {
        h.getLevel().getServer().setDifficulty(Difficulty.NORMAL, true);
        T mob = type.create(h.getLevel());
        Vec3 at = h.absoluteVec(Vec3.atBottomCenterOf(MIDDLE).add(rel));
        mob.moveTo(at.x, at.y, at.z, 0F, 0F);
        mob.setPersistenceRequired();
        h.getLevel().addFreshEntity(mob);
        return mob;
    }

    static Pig prey(GameTestHelper h, Vec3 rel) {
        Pig pig = spawn(h, EntityType.PIG, rel);
        pig.setNoAi(true);
        return pig;
    }

    // ---- the brains --------------------------------------------------------------------------------------------
    private static void verdureBrainsRunTheirCadences(GameTestHelper h) {
        PulseGnatBrain fly = new PulseGnatBrain();
        fly.tick(true, 4, true, NO_RANDOM);
        h.assertTrue(fly.state() == PulseGnatBrain.State.ORBIT, "the fly orbits its prey");
        fly.forceCooldown(0);
        h.assertTrue(fly.tick(true, 4, true, NO_RANDOM) == PulseGnatBrain.Event.TELL, "then folds its wings (the tell)");
        PulseGnatBrain.Event e = PulseGnatBrain.Event.NONE;
        for (int i = 0; i < VerdureRules.FLY_TELL_TICKS && e == PulseGnatBrain.Event.NONE; i++) e = fly.tick(true, 4, true, NO_RANDOM);
        h.assertTrue(e == PulseGnatBrain.Event.DART && fly.fold() == 1F, "and darts after the tell, wings shut");
        fly.struck();
        h.assertTrue(fly.state() == PulseGnatBrain.State.RECOVER, "a strike ends the dart");

        MireGhastBrain ghoul = new MireGhastBrain();
        h.assertTrue(ghoul.tick(true, 5.0) == MireGhastBrain.Event.NONE, "the ghoul walks while its prey is out of reach");
        h.assertTrue(ghoul.tick(true, 1.0) == MireGhastBrain.Event.TELL && ghoul.rooted(), "in reach it stops and raises its arms");
        int slamAt = -1;
        for (int i = 1; i <= VerdureRules.GHOUL_TELL_TICKS && slamAt < 0; i++) if (ghoul.tick(true, 1.0) == MireGhastBrain.Event.SLAM) slamAt = i;
        h.assertTrue(slamAt == VerdureRules.GHOUL_TELL_TICKS, "the slam comes when the tell ends, at " + slamAt);

        DuskSprigBrain sprout = new DuskSprigBrain();
        h.assertTrue(sprout.tick(false, 99, false, true, true, NO_RANDOM) == DuskSprigBrain.Event.ROOT, "by day with no prey it roots");
        h.assertTrue(sprout.tick(true, 4, true, true, true, NO_RANDOM) == DuskSprigBrain.Event.UPROOT, "prey uproots it");
        sprout.forceCooldown(0);
        h.assertTrue(sprout.tick(true, 4, true, true, false, NO_RANDOM) == DuskSprigBrain.Event.REAR, "at lunge range it rears back (the tell)");
        DuskSprigBrain.Event s = DuskSprigBrain.Event.NONE;
        for (int i = 0; i < VerdureRules.SPROUT_REAR_TICKS && s == DuskSprigBrain.Event.NONE; i++) s = sprout.tick(true, 4, true, true, false, NO_RANDOM);
        h.assertTrue(s == DuskSprigBrain.Event.LEAP && sprout.gape() == 1F, "then lunges, jaws wide");

        MoonTickBrain louse = new MoonTickBrain();
        MoonTickBrain.Event l = MoonTickBrain.Event.NONE;
        for (int i = 0; i < VerdureRules.LOUSE_WAIT_MIN + VerdureRules.LOUSE_CROUCH_TICKS + 1 && l != MoonTickBrain.Event.JUMP; i++) l = louse.tick(true, true, NO_RANDOM);
        h.assertTrue(l == MoonTickBrain.Event.JUMP, "the louse crouches, then hops");
        for (int i = 0; i < 6; i++) louse.tick(true, false, NO_RANDOM);
        h.assertTrue(louse.open() > 0F, "its cases open in the air");
        h.assertTrue(louse.tick(true, true, NO_RANDOM) == MoonTickBrain.Event.LANDED, "and it lands");
        h.succeed();
    }

    // ---- the class weakness ------------------------------------------------------------------------------------------
    private static void eachTakesFullDamageOnlyFromItsFamilysClass(GameTestHelper h) {
        for (Kind k : Kind.values()) {
            for (DamageClass c : DamageClass.values()) {
                float want = c == k.weakness || c == DamageClass.OTHER ? 1F : VerdureRules.RESISTED;
                h.assertTrue(VerdureRules.damageScale(k, c) == want, k + " takes " + want + " from " + c);
            }
        }
        ServerLevel level = h.getLevel();
        Zombie zombie = spawn(h, EntityType.ZOMBIE, new Vec3(-6, 0, -6));
        zombie.setNoAi(true);
        Wolf wolf = spawn(h, EntityType.WOLF, new Vec3(-6, 0, 6));
        wolf.setTame(true);
        wolf.setOwnerUUID(FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "verdure-owner")).getUUID());
        Arrow arrow = new Arrow(EntityType.ARROW, level);
        h.assertTrue(VerdureDamage.classify(level.damageSources().mobAttack(zombie)) == DamageClass.MELEE, "a blow is melee");
        h.assertTrue(VerdureDamage.classify(level.damageSources().arrow(arrow, zombie)) == DamageClass.RANGED, "an arrow is ranged");
        h.assertTrue(VerdureDamage.classify(level.damageSources().magic()) == DamageClass.MAGIC, "magic is magic");
        h.assertTrue(VerdureDamage.classify(level.damageSources().mobAttack(wolf)) == DamageClass.SUMMON, "a tamed wolf's bite is a summon's");
        h.assertTrue(VerdureDamage.classify(level.damageSources().fall()) == DamageClass.OTHER, "a fall is untyped");
        // 1.20: a gun's bolt is ranged again; a whip's lash is summon and melee, full on both families but never more than full
        DamageSource bolt = VerdureDamage.source(level, VerdureDamage.SEED_BOLT, zombie, zombie);
        DamageSource lash = VerdureDamage.source(level, DamageClass.SUMMON, zombie, zombie);
        h.assertTrue(VerdureDamage.classes(bolt).equals(java.util.EnumSet.of(DamageClass.RANGED)), "a gun's bolt is ranged only");
        h.assertTrue(VerdureDamage.classes(lash).equals(java.util.EnumSet.of(DamageClass.SUMMON, DamageClass.MELEE)), "a lash is summon and melee");
        h.assertTrue(VerdureDamage.scale(Kind.PULSE_GNAT, bolt, 4F) == 4F && VerdureDamage.scale(Kind.DUSK_SPRIG, bolt, 4F) == 2F, "a bolt is full on the gnat, half on the sprig");
        for (Kind k : new Kind[] { Kind.MIRE_GHAST, Kind.MOON_TICK }) h.assertTrue(VerdureDamage.scale(k, lash, 4F) == 4F, "a lash is full on " + k);
        for (Kind k : new Kind[] { Kind.PULSE_GNAT, Kind.DUSK_SPRIG }) h.assertTrue(VerdureDamage.scale(k, lash, 4F) == 2F, "and half on " + k);
        // on the mobs themselves: magic (which armour doesn't stop) halves on the fly, not on the sprout
        PulseGnat fly = spawn(h, VerdureEntities.PULSE_GNAT.get(), new Vec3(3, 0, 0));
        DuskSprig sprout = spawn(h, VerdureEntities.DUSK_SPRIG.get(), new Vec3(-3, 0, 0));
        DamageSource magic = level.damageSources().magic();
        fly.hurt(magic, 4F);
        sprout.hurt(magic, 4F);
        h.assertTrue(Math.abs(fly.getMaxHealth() - fly.getHealth() - 2F) < 0.01F, "the Pulse Gnat took half of 4 magic, took " + (fly.getMaxHealth() - fly.getHealth()));
        h.assertTrue(Math.abs(sprout.getMaxHealth() - sprout.getHealth() - 4F) < 0.01F, "the Dusk Sprig took all 4 magic, took " + (sprout.getMaxHealth() - sprout.getHealth()));
        for (Mob m : new Mob[] { zombie, wolf, fly, sprout }) m.discard();
        h.succeed();
    }

    // ---- the attacks, on real prey ---------------------------------------------------------------------------------
    private static void pulseGnatDartsThroughItsPrey(GameTestHelper h) {
        Pig pig = prey(h, Vec3.ZERO);
        PulseGnat fly = spawn(h, VerdureEntities.PULSE_GNAT.get(), new Vec3(4, 2, 0));
        fly.setTarget(pig);
        fly.brain.forceCooldown(0);
        h.succeedWhen(() -> {
            h.assertTrue(fly.hits > 0, "a heart shot struck");
            h.assertTrue(pig.getHealth() < pig.getMaxHealth(), "the pig is hurt");
            fly.discard();
            pig.discard();
        });
    }

    private static void mireGhastRaisesItsArmsThenSlams(GameTestHelper h) {
        Pig pig = prey(h, Vec3.ZERO);
        MireGhast ghoul = spawn(h, VerdureEntities.MIRE_GHAST.get(), new Vec3(3, 0, 0));
        ghoul.setTarget(pig);
        h.succeedWhen(() -> {
            h.assertTrue(ghoul.slams > 0, "a slam landed");
            h.assertTrue(pig.getHealth() < pig.getMaxHealth(), "the pig is hurt");
            ghoul.discard();
            pig.discard();
        });
    }

    private static void duskSprigLungesAndBites(GameTestHelper h) {
        Pig pig = prey(h, Vec3.ZERO);
        DuskSprig sprout = spawn(h, VerdureEntities.DUSK_SPRIG.get(), new Vec3(4, 0, 0));
        sprout.debugDaylight = false;
        sprout.setTarget(pig);
        sprout.brain.forceCooldown(0);
        h.succeedWhen(() -> {
            h.assertTrue(sprout.bites > 0, "a bite landed");
            h.assertTrue(pig.getHealth() < pig.getMaxHealth(), "the pig is hurt");
            sprout.discard();
            pig.discard();
        });
    }

    private static void duskSprigRootsByDay(GameTestHelper h) {
        DuskSprig sprout = spawn(h, VerdureEntities.DUSK_SPRIG.get(), Vec3.ZERO);
        sprout.debugDaylight = true;
        h.succeedWhen(() -> {
            h.assertTrue(sprout.brain.state() == DuskSprigBrain.State.ROOTED, "by day it roots, mouth shut");
            h.assertTrue(sprout.brain.gape() == 0F, "its jaws are shut");
            sprout.discard();
        });
    }

    private static void moonTickHopsOntoItsPrey(GameTestHelper h) {
        Pig pig = prey(h, Vec3.ZERO);
        MoonTick louse = spawn(h, VerdureEntities.MOON_TICK.get(), new Vec3(4, 0, 0));
        louse.setTarget(pig);
        h.succeedWhen(() -> {
            h.assertTrue(louse.hops > 0, "it hopped");
            h.assertTrue(louse.touches > 0, "and its touch hurt");
            h.assertTrue(pig.getHealth() < pig.getMaxHealth(), "the pig is hurt");
            louse.discard();
            pig.discard();
        });
    }

    // ---- the harvest, the drops ---------------------------------------------------------------------------------------
    private static void harvestWakesTheFamily(GameTestHelper h) {
        h.assertTrue(VerdureEvents.family(Blocks.SUNFLOWER.defaultBlockState()) == Kind.DUSK_SPRIG, "a sunflower is a Duskpetal");
        h.assertTrue(VerdureEvents.family(Blocks.ROSE_BUSH.defaultBlockState()) == Kind.PULSE_GNAT, "a rose is a Pulseroot");
        h.assertTrue(VerdureEvents.family(Blocks.BLUE_ORCHID.defaultBlockState()) == Kind.MOON_TICK, "a blue orchid is a Moonwisp");
        h.assertTrue(VerdureEvents.family(Blocks.LILY_PAD.defaultBlockState()) == Kind.MIRE_GHAST, "a lily pad is a Mirecap");
        h.assertTrue(VerdureEvents.family(Blocks.DANDELION.defaultBlockState()) == null, "a dandelion is only a dandelion");
        h.getLevel().getServer().setDifficulty(Difficulty.NORMAL, true);
        BlockPos at = h.absolutePos(MIDDLE);
        for (Kind k : Kind.values()) {
            Mob m = VerdureEvents.wake(h.getLevel(), at, k);
            h.assertTrue(m != null && m.isAlive() && m.getType() == VerdureEvents.type(k), k + " wakes");
            m.discard();
        }
        h.succeed();
    }

    /** Each mob's plant, as tools/gen/verdure/data.py DROPS writes its loot table: and (1.1) its token and its herb's seeds. */
    private static java.util.Set<net.minecraft.world.item.Item> plant(Kind k) {
        java.util.Set<net.minecraft.world.item.Item> s = new java.util.HashSet<>(switch (k) {
            case PULSE_GNAT -> java.util.Set.of(net.minecraft.world.item.Items.PINK_DYE);
            case MIRE_GHAST -> java.util.Set.of(net.minecraft.world.item.Items.MUD, net.minecraft.world.item.Items.STICK);
            case DUSK_SPRIG -> java.util.Set.of(net.minecraft.world.item.Items.YELLOW_DYE);
            case MOON_TICK -> java.util.Set.of(net.minecraft.world.item.Items.LIGHT_BLUE_DYE, net.minecraft.world.item.Items.AMETHYST_SHARD);
        });
        s.add(VerdureItems.TOKENS.get(k).get());
        s.add(VerdureItems.SEEDS.get(Herb.of(k, 1)).get());
        return s;
    }

    private static void eachDropsALittleOfItsPlant(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        for (Kind k : Kind.values()) {
            ResourceLocation key = (FloraFerox.id("entities/" + k.id));
            LootTable table = level.getServer().getLootData().getLootTable(key);
            h.assertTrue(table != LootTable.EMPTY, k + " has a loot table");
            Mob m = spawn(h, VerdureEvents.type(k), new Vec3(0, 0, 0));
            h.assertTrue(m.getLootTable().equals(key), k + " uses it");
            int drops = 0;
            for (int i = 0; i < 400; i++) {
                LootParams p = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, m).withParameter(LootContextParams.ORIGIN, m.position())
                        .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic()).create(LootContextParamSets.ENTITY);
                for (ItemStack s : table.getRandomItems(p)) {
                    h.assertTrue(plant(k).contains(s.getItem()), k + " drops only its plant, not " + s);
                    drops += s.getCount();
                }
            }
            h.assertTrue(drops > 60, k + " drops a little of its plant: " + drops + " in 400");
            m.discard();
        }
        h.succeed();
    }

    private static void bossBarsKeepTheirLook(GameTestHelper h) {
        for (String id : BossBarNames.BOSSES) {
            h.assertTrue(id.equals(BossBarNames.keyFor(net.minecraft.network.chat.Component.translatable("entity.floraferox." + id))), id + " is found by its type key");
            java.util.List<String> parts = new java.util.ArrayList<>(List.of("frame", "background", "progress"));
            if (BossBarNames.ENRAGED.contains(id)) {
                h.assertTrue((id + "_enraged").equals(BossBarNames.keyFor(net.minecraft.network.chat.Component.translatable("boss.floraferox." + id + ".enraged"))), id + " enraged is found");
                parts.addAll(List.of("enraged_background", "enraged_progress"));
            }
            for (String part : parts) {
                String path = "/assets/floraferox/textures/gui/sprites/boss_bar/" + id + "_" + part + ".png";
                h.assertTrue(FloraFerox.class.getResource(path) != null, path + " ships");
            }
        }
        h.assertTrue(BossBarNames.keyFor(net.minecraft.network.chat.Component.translatable("entity.minecraft.wither")) == null, "other bosses keep vanilla bars");
        h.assertTrue(BossBarNames.keyFor(net.minecraft.network.chat.Component.literal("Briar King")) == null, "a plain name is not a key");
        WildBoss king = (WildBoss) spawn(h, VerdureEntities.wild(Wild.BRIAR_KING), new Vec3(0, 0, 0));
        h.assertTrue("briar_king".equals(BossBarNames.keyFor(king.bar.getName())), "the Briar King's bar carries its key");
        king.setCustomName(net.minecraft.network.chat.Component.literal("Thornrex"));
        h.assertTrue("briar_king".equals(BossBarNames.keyFor(king.bar.getName())), "a name tag keeps the look");
        h.assertTrue(king.bar.getName().getString().contains("Thornrex") || king.bar.getName().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                && t.getArgs()[0] instanceof net.minecraft.network.chat.Component c && c.getString().equals("Thornrex"), "the bar shows the name tag");
        king.discard();

        WildMob tuberhorn = spawn(h, VerdureEntities.wild(Wild.TUBERHORN), Vec3.ZERO);
        var dataBoss = com.fundamentum.boss.Bosses.get(tuberhorn);
        h.assertTrue(dataBoss != null, "the spawned Tuberhorn has a data boss bar");
        var tag = net.minecraft.network.chat.Component.literal("Rootrex");
        var baseName = dataBoss.bar().getName();
        tuberhorn.setCustomName(tag);
        BossBarNames.refreshDataName(tuberhorn);
        h.assertTrue(dataBoss.bar().getName().equals(net.minecraft.network.chat.Component.translatable(BossBarNames.NAMED, tag, baseName)),
                "Tuberhorn shows the name tag and keeps its base look");
        tuberhorn.setHealth(tuberhorn.getMaxHealth() / 4);
        dataBoss.tick(List.of());
        var phaseName = dataBoss.bar().getName();
        BossBarNames.refreshDataName(tuberhorn);
        h.assertTrue("tuberhorn_enraged".equals(BossBarNames.keyFor(dataBoss.bar().getName()))
                && dataBoss.bar().getName().equals(net.minecraft.network.chat.Component.translatable(BossBarNames.NAMED,
                        net.minecraft.network.chat.Component.translatable("boss_bar.floraferox.named_enraged", tag), phaseName)),
                "a named Tuberhorn keeps its enraged title and look");
        tuberhorn.setCustomName(null);
        BossBarNames.refreshDataName(tuberhorn);
        h.assertTrue(dataBoss.bar().getName().equals(phaseName), "clearing the name tag restores the phase name");
        tuberhorn.discard();
        h.succeed();
    }

    /** Every boss killed (even before its wake ends) stays dead: not alive, not selectable, and a second kill is harmless. */
    private static void deadBossesStayDead(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        for (Wild w : Wild.values()) {
            if (!w.is(VerdureRules.BOSS)) continue;
            WildMob m = spawn(h, VerdureEntities.wild(w), new Vec3(0, 0, 0));
            m.kill();
            h.assertTrue(m.isDeadOrDying() && !m.isAlive(), w + " is dead after a kill, health " + m.getHealth());
            try {
                m.kill();
                m.hurt(level.damageSources().genericKill(), Float.MAX_VALUE);
                m.hurt(level.damageSources().generic(), 10F);
            } catch (RuntimeException e) {
                throw new IllegalStateException(w + " threw when hit again after death: " + e, e);
            }
            h.assertTrue(m.isDeadOrDying() && !m.isAlive(), w + " stays dead after a second kill");
            m.discard();
        }
        h.succeed();
    }
}
