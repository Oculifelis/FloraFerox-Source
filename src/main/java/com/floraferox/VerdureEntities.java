package com.floraferox;

import com.floraferox.VerdureRules.Ferox;
import com.floraferox.VerdureRules.Move;
import com.floraferox.VerdureRules.Wild;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Flora Ferox mobs' entity types (docs/DESIGN.md, section 6). Sizes follow each model at its scale. */
public final class VerdureEntities {
    private VerdureEntities() { }

    public static final Register ENTITIES = new Register(DeferredRegister.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, FloraFerox.MODID));

    /** 1.21.1 has no DeferredRegister.Entities; this keeps its registerEntityType shape. */
    public record Register(DeferredRegister<EntityType<?>> inner) {
        public <E extends net.minecraft.world.entity.Entity> DeferredHolder<EntityType<?>, EntityType<E>> registerEntityType(String name,
                EntityType.EntityFactory<E> factory, MobCategory category, java.util.function.UnaryOperator<EntityType.Builder<E>> props) {
            return inner.register(name, () -> props.apply(EntityType.Builder.of(factory, category)).build(FloraFerox.MODID + ":" + name));
        }

        public void register(net.neoforged.bus.api.IEventBus bus) { inner.register(bus); }
    }

    public static final DeferredHolder<EntityType<?>, EntityType<PulseGnat>> PULSE_GNAT = ENTITIES.registerEntityType("pulse_gnat", PulseGnat::new, MobCategory.MONSTER,
            b -> b.sized(1.3F, 1.6F).eyeHeight(1.0F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<MireGhast>> MIRE_GHAST = ENTITIES.registerEntityType("mire_ghast", MireGhast::new, MobCategory.MONSTER,
            b -> b.sized(0.8F, 2.0F).eyeHeight(1.7F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<DuskSprig>> DUSK_SPRIG = ENTITIES.registerEntityType("dusk_sprig", DuskSprig::new, MobCategory.MONSTER,
            b -> b.sized(0.8F, 1.6F).eyeHeight(1.3F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<MoonTick>> MOON_TICK = ENTITIES.registerEntityType("moon_tick", MoonTick::new, MobCategory.MONSTER,
            b -> b.sized(1.5F, 1.3F).eyeHeight(0.8F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<CaveGrazer>> BLOOMSPROUT = grazer("bloomsprout", CaveGrazer.Bloomsprout::new);
    public static final DeferredHolder<EntityType<?>, EntityType<CaveGrazer>> GLOWGILL = grazer("glowgill", CaveGrazer.Glowgill::new);
    public static final DeferredHolder<EntityType<?>, EntityType<CaveGrazer>> DRIPLEAF_TOAD = grazer("dripleaf_toad", CaveGrazer.DripleafToad::new);
    public static final DeferredHolder<EntityType<?>, EntityType<CaveGrazer>> COIL_SNAIL = grazer("coil_snail", CaveGrazer.CoilSnail::new);

    // ---- 1.24: the summons (Pets) ----
    public static final DeferredHolder<EntityType<?>, EntityType<Thornling>> THORNLING = ENTITIES.registerEntityType("thornling", Thornling::new, MobCategory.CREATURE,
            b -> b.sized(0.6F, 0.6F).eyeHeight(0.4F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<EmberGnat>> EMBER_GNAT = ENTITIES.registerEntityType("ember_gnat", EmberGnat::new, MobCategory.CREATURE,
            b -> b.sized(0.7F, 0.6F).eyeHeight(0.3F).fireImmune().clientTrackingRange(10));
    // 1.25: the Rime Moth, the ice boss's summon
    public static final DeferredHolder<EntityType<?>, EntityType<RimeMoth>> RIME_MOTH = ENTITIES.registerEntityType("rime_moth", RimeMoth::new, MobCategory.CREATURE,
            b -> b.sized(0.7F, 0.6F).eyeHeight(0.3F).clientTrackingRange(10));

    // ---- 1.24: the mounts (FeroxMount, MountRules), one type per kind, the seat at its saddle ----
    public static final Map<FeroxMount.Kind, DeferredHolder<EntityType<?>, EntityType<FeroxMount>>> MOUNTS = new EnumMap<>(FeroxMount.Kind.class);

    static {
        for (FeroxMount.Kind k : FeroxMount.Kind.values())
            MOUNTS.put(k, ENTITIES.registerEntityType(k.id, (t, l) -> new FeroxMount(t, l, k), MobCategory.CREATURE,
                    b -> b.sized(k.width, k.height).eyeHeight(k.height * 0.85F).passengerAttachments(k.seat).clientTrackingRange(10)));
    }

    public static EntityType<FeroxMount> mount(FeroxMount.Kind k) { return MOUNTS.get(k).get(); }

    private static DeferredHolder<EntityType<?>, EntityType<CaveGrazer>> grazer(String id, EntityType.EntityFactory<CaveGrazer> factory) {
        return ENTITIES.registerEntityType(id, factory, MobCategory.CREATURE,
                b -> b.sized(1.05F, 1.1F).eyeHeight(0.8F).clientTrackingRange(10));
    }
    // ---- 1.2's six: one class (FeroxMob, the Lantern Leech a FeroxFlier), each with its profile (VerdureRules.Ferox)
    public static final DeferredHolder<EntityType<?>, EntityType<FeroxMob>> SNAP_DRAKE = ground(Ferox.SNAP_DRAKE, 1.0F, 1.4F, 1.1F);
    public static final DeferredHolder<EntityType<?>, EntityType<FeroxMob>> REED_WRETCH = ground(Ferox.REED_WRETCH, 0.8F, 2.1F, 1.8F);
    public static final DeferredHolder<EntityType<?>, EntityType<FeroxFlier>> LANTERN_LEECH = ENTITIES.registerEntityType("lantern_leech",
            (t, l) -> new FeroxFlier(t, l, Ferox.LANTERN_LEECH), MobCategory.MONSTER, b -> b.sized(0.9F, 1.8F).eyeHeight(1.2F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<FeroxMob>> BURR_CRAWLER = ground(Ferox.BURR_CRAWLER, 1.2F, 0.9F, 0.6F);
    public static final DeferredHolder<EntityType<?>, EntityType<FeroxMob>> ORCHID_MANTIS = ground(Ferox.ORCHID_MANTIS, 0.8F, 2.2F, 1.9F);
    public static final DeferredHolder<EntityType<?>, EntityType<FeroxMob>> DEW_CRAB = ground(Ferox.DEW_CRAB, 1.4F, 1.1F, 0.9F);

    private static DeferredHolder<EntityType<?>, EntityType<FeroxMob>> ground(Ferox f, float w, float h, float eye) {
        return ENTITIES.registerEntityType(f.id, (t, l) -> new FeroxMob(t, l, f), MobCategory.MONSTER,
                b -> b.sized(w, h).eyeHeight(eye).clientTrackingRange(10));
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
    public static final Map<Wild, DeferredHolder<EntityType<?>, ? extends EntityType<? extends WildMob>>> WILD = new EnumMap<>(Wild.class);

    static {
        for (Wild w : Wild.values()) {
            EntityType.EntityFactory<WildMob> make = w == Wild.CRIMSON_BEHEMOTH ? (t, l) -> new CrimsonBehemoth(t, l)
                    : w == Wild.THORN_MATRIARCH ? (t, l) -> new ThornMatriarch(t, l) : w == Wild.BRIAR_KING ? (t, l) -> new BriarKing(t, l)
                    : w == Wild.CARRION_BLOOM ? (t, l) -> new CarrionBloom(t, l)
                    : w == Wild.HOARFROST_BLOOM ? (t, l) -> new HoarfrostBloom(t, l)
                    : GrottoBeetle.is(w) ? (t, l) -> new GrottoBeetle(t, l, w)
                    : w.move == Move.FLY ? (t, l) -> new WildFlier(t, l, w) : (t, l) -> new WildMob(t, l, w);
            WILD.put(w, ENTITIES.registerEntityType(w.id, make, MobCategory.MONSTER, b -> {
                b.sized(w.width, w.height).eyeHeight(w.height * 0.8F).clientTrackingRange(w.is(VerdureRules.BOSS) ? 12 : 10);
                if (w.fireproof()) b.fireImmune();
                return b;
            }));
        }
    }

    public static EntityType<? extends WildMob> wild(Wild w) { return WILD.get(w).get(); }

    /** Every 1.1 weapon's shot (Seedshot). */
    public static final DeferredHolder<EntityType<?>, EntityType<Seedshot>> SHOT = ENTITIES.registerEntityType("seedshot", Seedshot::new, MobCategory.MISC,
            b -> b.sized(0.35F, 0.35F).clientTrackingRange(6).updateInterval(10));

    /** 1.20's thrown plants (VerdureThrown); the Leafrang flies as Fundamentum's own thrown_weapon. */
    public static final DeferredHolder<EntityType<?>, EntityType<VerdureThrown.RunedSeed>> RUNED_SEED = ENTITIES.registerEntityType("runed_seed",
            VerdureThrown.RunedSeed::new, MobCategory.MISC, b -> b.sized(0.4F, 0.4F).clientTrackingRange(6).updateInterval(1).noSummon());
    public static final DeferredHolder<EntityType<?>, EntityType<VerdureThrown.SporeFlask>> SPORE_FLASK = ENTITIES.registerEntityType("spore_flask",
            VerdureThrown.SporeFlask::new, MobCategory.MISC, b -> b.sized(0.4F, 0.4F).clientTrackingRange(6).updateInterval(1).noSummon());
    public static final DeferredHolder<EntityType<?>, EntityType<VerdureThrown.ThornJavelin>> THORN_JAVELIN = ENTITIES.registerEntityType("thorn_javelin",
            VerdureThrown.ThornJavelin::new, MobCategory.MISC, b -> b.sized(0.4F, 0.4F).clientTrackingRange(6).updateInterval(1).noSummon());
}
