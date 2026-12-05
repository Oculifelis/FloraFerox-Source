package com.floraferox;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/**
 * The deep grottoes' tables (docs/DESIGN.md section 18), all datapack data read through Fundamentum:
 * <ul>
 * <li>{@code data/<ns>/fundamentum/flower_trees/*.json}: which small flower grows which giant flower-tree under bone
 * meal, and the chance per use;</li>
 * <li>{@code data/<ns>/fundamentum/grotto_lairs/*.json}: each boss's grotto, the offering that wakes it, and how long a
 * cleared mound takes to regrow once an offering is laid on it;</li>
 * <li>{@code data/<ns>/fundamentum/grotto_effects/*.json}: what the bog's water and poisonous plants do to whatever
 * stands in them.</li>
 * </ul>
 */
public final class GrottoData {
    private GrottoData() { }

    /** A flower that grows into a tree: the flower block, the configured feature it becomes, and the chance per bone meal. */
    public record FlowerTree(ResourceLocation flower, ResourceKey<ConfiguredFeature<?, ?>> tree, float chance) {
        static FlowerTree read(JsonObject o) {
            return new FlowerTree(ResourceLocation.parse(o.get("flower").getAsString()),
                    ResourceKey.create(Registries.CONFIGURED_FEATURE, ResourceLocation.parse(o.get("tree").getAsString())),
                    o.has("chance") ? o.get("chance").getAsFloat() : 0.45F);
        }
    }

    /**
     * A boss's lair: the boss, its grotto biome, the offering that wakes it, the regrow time, whether regrowth needs an
     * offering, and the Fundamentum boss phases in which it is enraged (with the speed and damage it gains then, as
     * fractions of its base).
     */
    public record Lair(ResourceLocation boss, ResourceKey<Biome> biome, ResourceLocation offering, int regrowTicks, boolean needsOffering,
                       List<String> enraged, float speedBonus, float damageBonus) {
        static Lair read(JsonObject o) {
            List<String> enraged = new ArrayList<>();
            if (o.has("enraged_phases")) for (JsonElement e : o.getAsJsonArray("enraged_phases")) enraged.add(e.getAsString());
            return new Lair(ResourceLocation.parse(o.get("boss").getAsString()), ResourceKey.create(Registries.BIOME, ResourceLocation.parse(o.get("biome").getAsString())),
                    ResourceLocation.parse(o.get("offering").getAsString()), o.has("regrow_ticks") ? o.get("regrow_ticks").getAsInt() : VerdureRules.HOME_REST,
                    !o.has("needs_offering") || o.get("needs_offering").getAsBoolean(), List.copyOf(enraged),
                    o.has("enraged_speed") ? o.get("enraged_speed").getAsFloat() : 0F, o.has("enraged_damage") ? o.get("enraged_damage").getAsFloat() : 0F);
        }
    }

    /** One effect a block or fluid gives: the effect, its ticks and amplifier. */
    public record Dose(ResourceLocation effect, int duration, int amplifier) { }

    /** What standing in a block (or a fluid's block) does: its effects, and how often in ticks they are given again. */
    public record Effects(ResourceLocation block, List<Dose> doses, int every) {
        static Effects read(JsonObject o) {
            List<Dose> doses = new ArrayList<>();
            JsonArray a = o.has("effects") ? o.getAsJsonArray("effects") : new JsonArray();
            for (JsonElement e : a) {
                JsonObject d = e.getAsJsonObject();
                doses.add(new Dose(ResourceLocation.parse(d.get("effect").getAsString()), d.has("duration") ? d.get("duration").getAsInt() : 100,
                        d.has("amplifier") ? d.get("amplifier").getAsInt() : 0));
            }
            return new Effects(ResourceLocation.parse(o.get("block").getAsString()), List.copyOf(doses), o.has("every") ? o.get("every").getAsInt() : 20);
        }

        /** Give each dose to e unless it already has that effect for longer than the gap between doses. */
        public void apply(LivingEntity e) {
            for (Dose d : doses) {
                var effect = BuiltInRegistries.MOB_EFFECT.getHolder(d.effect()).orElse(null);
                if (effect == null) continue;
                MobEffectInstance has = e.getEffect(effect);
                if (has != null && has.getDuration() > every) continue;
                e.addEffect(new MobEffectInstance(effect, d.duration(), d.amplifier()));
            }
        }
    }

    public static final DataTable<FlowerTree> FLOWER_TREES = DataTables.register(FloraFerox.id("flower_trees"), "fundamentum/flower_trees", FlowerTree::read)
            .keyField("flower");
    public static final DataTable<Lair> LAIRS = DataTables.register(FloraFerox.id("grotto_lairs"), "fundamentum/grotto_lairs", Lair::read).keyField("boss");
    public static final DataTable<Effects> EFFECTS = DataTables.register(FloraFerox.id("grotto_effects"), "fundamentum/grotto_effects", Effects::read)
            .keyField("block");

    /** The tree a flower block grows, or null. */
    public static FlowerTree tree(ResourceLocation flower) { return FLOWER_TREES.get(flower); }

    /** A boss's lair entry, by its entity id, or null. */
    public static Lair lair(ResourceLocation boss) { return LAIRS.get(boss); }

    /** A block's (or a fluid block's) effects, or null. */
    public static Effects effects(ResourceLocation block) { return EFFECTS.get(block); }

    /** Runs the static tables' registration (FloraFerox's constructor, before the registries are handed to the bus). */
    static void init() { }
}
