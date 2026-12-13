package com.floraferox;

import com.floraferox.VerdureRules.Ferox;
import com.floraferox.VerdureRules.Move;
import com.floraferox.VerdureRules.Wild;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The Flora Ferox mobs' entity types (docs/DESIGN.md, section 6). Sizes follow each model at its scale. */
public final class VerdureEntities {
    private VerdureEntities() { }

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, FloraFerox.MODID);

    /** 1.20.1 types carry no eye height: each type's 26.1 eye height as a share of its height, for getStandingEyeHeight. */
    private static final Map<EntityType<?>, Float> EYE = new ConcurrentHashMap<>();

    /** The eye height for these dimensions (a baby's half-size hitbox gets half the eye height, as on 26.1). */
    public static float eye(EntityType<?> type, EntityDimensions dims) {
        Float share = EYE.get(type);
        return (share == null ? 0.85F : share) * dims.height;
    }

    private static <T extends Entity> RegistryObject<EntityType<T>> register(String id, EntityType.EntityFactory<T> make, MobCategory category,
                                                                             float w, float h, float eye, UnaryOperator<EntityType.Builder<T>> more) {
        return ENTITIES.register(id, () -> {
            EntityType<T> type = more.apply(EntityType.Builder.of(make, category).sized(w, h)).build(FloraFerox.MODID + ":" + id);
            if (eye >= 0) EYE.put(type, eye / h);
            return type;
        });
    }

    public static final RegistryObject<EntityType<PulseGnat>> PULSE_GNAT = register("pulse_gnat", PulseGnat::new, MobCategory.MONSTER,
            1.3F, 1.6F, 1.0F, b -> b.clientTrackingRange(10));
    public static final RegistryObject<EntityType<MireGhast>> MIRE_GHAST = register("mire_ghast", MireGhast::new, MobCategory.MONSTER,
            0.8F, 2.0F, 1.7F, b -> b.clientTrackingRange(10));
    public static final RegistryObject<EntityType<DuskSprig>> DUSK_SPRIG = register("dusk_sprig", DuskSprig::new, MobCategory.MONSTER,
            0.8F, 1.6F, 1.3F, b -> b.clientTrackingRange(10));
    public static final RegistryObject<EntityType<MoonTick>> MOON_TICK = register("moon_tick", MoonTick::new, MobCategory.MONSTER,
            1.5F, 1.3F, 0.8F, b -> b.clientTrackingRange(10));
    /** 2.3: the cave grazers (Bloomsprout, Glowgill, Dripleaf Toad), breedable Lush Caves grazers; one hitbox for all. */
    public static final RegistryObject<EntityType<CaveGrazer>> BLOOMSPROUT = grazer("bloomsprout", CaveGrazer.Bloomsprout::new);
    public static final RegistryObject<EntityType<CaveGrazer>> GLOWGILL = grazer("glowgill", CaveGrazer.Glowgill::new);
    public static final RegistryObject<EntityType<CaveGrazer>> DRIPLEAF_TOAD = grazer("dripleaf_toad", CaveGrazer.DripleafToad::new);
    public static final RegistryObject<EntityType<CaveGrazer>> COIL_SNAIL = grazer("coil_snail", CaveGrazer.CoilSnail::new);

    // ---- 1.24: the summons (Pets) ----
    public static final RegistryObject<EntityType<Thornling>> THORNLING = register("thornling", Thornling::new, MobCategory.CREATURE,
            0.6F, 0.6F, 0.4F, b -> b.clientTrackingRange(10));
    public static final RegistryObject<EntityType<EmberGnat>> EMBER_GNAT = register("ember_gnat", EmberGnat::new, MobCategory.CREATURE,
            0.7F, 0.6F, 0.3F, b -> b.fireImmune().clientTrackingRange(10));
    public static final RegistryObject<EntityType<RimeMoth>> RIME_MOTH = register("rime_moth", RimeMoth::new, MobCategory.CREATURE,
            0.7F, 0.6F, 0.3F, b -> b.clientTrackingRange(10));

    // ---- 1.24: the mounts (FeroxMount, MountRules), one type per kind; the seat height is FeroxMount's riding offset ----
    public static final Map<FeroxMount.Kind, RegistryObject<EntityType<FeroxMount>>> MOUNTS = new EnumMap<>(FeroxMount.Kind.class);

    static {
        for (FeroxMount.Kind k : FeroxMount.Kind.values())
            MOUNTS.put(k, register(k.id, (t, l) -> new FeroxMount(t, l, k), MobCategory.CREATURE,
                    k.width, k.height, k.height * 0.85F, b -> b.clientTrackingRange(10)));
    }

    public static EntityType<FeroxMount> mount(FeroxMount.Kind k) { return MOUNTS.get(k).get(); }

    private static RegistryObject<EntityType<CaveGrazer>> grazer(String id, EntityType.EntityFactory<CaveGrazer> factory) {
        return register(id, factory, MobCategory.CREATURE, 1.05F, 1.1F, 0.8F, b -> b.clientTrackingRange(10));
    }
    // ---- 1.2's six: one class (FeroxMob, the Lantern Leech a FeroxFlier), each with its profile (VerdureRules.Ferox)
    public static final RegistryObject<EntityType<FeroxMob>> SNAP_DRAKE = ground(Ferox.SNAP_DRAKE, 1.0F, 1.4F, 1.1F);
    public static final RegistryObject<EntityType<FeroxMob>> REED_WRETCH = ground(Ferox.REED_WRETCH, 0.8F, 2.1F, 1.8F);
    public static final RegistryObject<EntityType<FeroxFlier>> LANTERN_LEECH = register("lantern_leech",
            (t, l) -> new FeroxFlier(t, l, Ferox.LANTERN_LEECH), MobCategory.MONSTER, 0.9F, 1.8F, 1.2F, b -> b.clientTrackingRange(10));
    public static final RegistryObject<EntityType<FeroxMob>> BURR_CRAWLER = ground(Ferox.BURR_CRAWLER, 1.2F, 0.9F, 0.6F);
    public static final RegistryObject<EntityType<FeroxMob>> ORCHID_MANTIS = ground(Ferox.ORCHID_MANTIS, 0.8F, 2.2F, 1.9F);
    public static final RegistryObject<EntityType<FeroxMob>> DEW_CRAB = ground(Ferox.DEW_CRAB, 1.4F, 1.1F, 0.9F);

    private static RegistryObject<EntityType<FeroxMob>> ground(Ferox f, float w, float h, float eye) {
        return register(f.id, (t, l) -> new FeroxMob(t, l, f), MobCategory.MONSTER, w, h, eye, b -> b.clientTrackingRange(10));
    }

    /** 1.2's six by profile. */
    public static EntityType<? extends FeroxMob> ferox(Ferox f) {
        return switch (f) {
            case SNAP_DRAKE -> SNAP_DRAKE.get();
            case REED_WRETCH -> REED_WRETCH.get();
            case LANTERN_LEECH -> LANTERN_LEECH.get();
            case BURR_CRAWLER -> BURR_CRAWLER.get();
            case ORCHID_MANTIS -> ORCHID_MANTIS.get();
            case DEW_CRAB -> DEW_CRAB.get();
        };
    }

    /** 1.4's wild mobs (docs/DESIGN.md, section 10): a WildMob or a WildFlier, each its own size. */
    public static final Map<Wild, RegistryObject<? extends EntityType<? extends WildMob>>> WILD = new EnumMap<>(Wild.class);

    static {
        for (Wild w : Wild.values()) {
            EntityType.EntityFactory<WildMob> make = w == Wild.CRIMSON_BEHEMOTH ? (t, l) -> new CrimsonBehemoth(t, l)
                    : w == Wild.THORN_MATRIARCH ? (t, l) -> new ThornMatriarch(t, l) : w == Wild.BRIAR_KING ? (t, l) -> new BriarKing(t, l)
                    : w == Wild.CARRION_BLOOM ? (t, l) -> new CarrionBloom(t, l)
                    : w == Wild.HOARFROST_BLOOM ? (t, l) -> new HoarfrostBloom(t, l)
                    : GrottoBeetle.is(w) ? (t, l) -> new GrottoBeetle(t, l, w)
                    : w.move == Move.FLY ? (t, l) -> new WildFlier(t, l, w) : (t, l) -> new WildMob(t, l, w);
            WILD.put(w, register(w.id, make, MobCategory.MONSTER, w.width, w.height, w.height * 0.8F, b -> {
                b.clientTrackingRange(w.is(VerdureRules.BOSS) ? 12 : 10);
                if (w.fireproof()) b.fireImmune();
                return b;
            }));
        }
    }

    @SuppressWarnings("unchecked")
    public static EntityType<? extends WildMob> wild(Wild w) { return (EntityType<? extends WildMob>) WILD.get(w).get(); }

    /** Every 1.1 weapon's shot (Seedshot). */
    public static final RegistryObject<EntityType<Seedshot>> SHOT = register("seedshot", Seedshot::new, MobCategory.MISC,
            0.35F, 0.35F, -1F, b -> b.clientTrackingRange(6).updateInterval(10));

    /** 1.20's thrown plants (VerdureThrown); the Leafrang flies as Fundamentum's own thrown_weapon. */
    public static final RegistryObject<EntityType<VerdureThrown.RunedSeed>> RUNED_SEED = register("runed_seed", VerdureThrown.RunedSeed::new, MobCategory.MISC,
            0.4F, 0.4F, -1F, b -> b.clientTrackingRange(6).updateInterval(1).noSummon());
    public static final RegistryObject<EntityType<VerdureThrown.SporeFlask>> SPORE_FLASK = register("spore_flask", VerdureThrown.SporeFlask::new, MobCategory.MISC,
            0.4F, 0.4F, -1F, b -> b.clientTrackingRange(6).updateInterval(1).noSummon());
    public static final RegistryObject<EntityType<VerdureThrown.ThornJavelin>> THORN_JAVELIN = register("thorn_javelin", VerdureThrown.ThornJavelin::new, MobCategory.MISC,
            0.4F, 0.4F, -1F, b -> b.clientTrackingRange(6).updateInterval(1).noSummon());
}
