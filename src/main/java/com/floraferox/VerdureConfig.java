package com.floraferox;

import com.floraferox.VerdureRules.Ferox;
import com.floraferox.VerdureRules.Kind;
import com.floraferox.VerdureRules.Wild;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * The common config, {@code floraferox-common.toml}: on/off switches by group, all on by default.
 *
 * <p>Forge loads COMMON configs after the registry events, so every block, item and entity type stays registered
 * either way. Saved worlds, spawners, loot tables, tags and network sync that name them keep working. A switched-off group
 * is shut off where it enters play instead: its creatures get no new spawns (natural, chunk generation, spawners, eggs,
 * herbs, summons), its bosses cannot be woken, and its sites stop generating in new chunks. Creatures already saved in a
 * world stay as they are.</p>
 *
 * <p>What is data (biome modifiers, the grotto biomes, recipes, loot tables, tags, Thaumaturge aspects, Boss Checklist
 * entries) stays the datapack's control.</p>
 */
public final class VerdureConfig {
    public static final ForgeConfigSpec SPEC;
    /** Every switch by its key, e.g. {@code mobs.mounts}. */
    private static final Map<String, ForgeConfigSpec.BooleanValue> SWITCHES = new LinkedHashMap<>();
    /** Entity id path to the switch that covers it. Entities not listed (shots, summoned helpers) are always on. */
    private static final Map<String, String> ENTITY_SWITCH = new LinkedHashMap<>();

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment("Creature families. A family that is off gets no new spawns of any kind (natural, spawners, eggs, herbs).",
                "Creatures of that family already saved in a world stay as they are.").push("mobs");
        for (Kind k : Kind.values()) family(b, k);
        group(b, "mobs", "cave_grazers", "Bloomsprout, Glowgill, Dripleaf Toad and Coil Snail",
                "bloomsprout", "glowgill", "dripleaf_toad", "coil_snail");
        String[] mounts = new String[FeroxMount.Kind.values().length];
        for (int i = 0; i < mounts.length; i++) mounts[i] = FeroxMount.Kind.values()[i].id;
        group(b, "mobs", "mounts", "The rideable mounts, and bonding one at a Bonding Stump", mounts);
        b.pop();

        b.comment("Bosses. A boss that is off cannot be woken (its summon item is not used up) and its site stops generating in new chunks.")
                .push("bosses");
        for (Wild w : Wild.values()) {
            if (w.is(VerdureRules.BOSS)) group(b, "bosses", w.id, title(w.id), w.id);
        }
        b.pop();

        b.comment("World features that run in code.").push("worldgen");
        group(b, "worldgen", "giant_flower_trees", "Giant Bloomstar, Foxglove and Lanterncup trees in the Flower Grotto");
        group(b, "worldgen", "thorn_hopper_dens", "Thorn Hopper Dens on grassland (the Thorn Matriarch's home)");
        b.pop();

        b.comment("Other features.").push("features");
        group(b, "features", "flower_ambush", "Picking a grown herb, or now and then a wild flower, wakes a creature of its family");
        group(b, "features", "grafting_bench", "The Grafting Bench's menu (herb splicing)");
        b.pop();

        b.comment("Optional support for other mods. Each module only runs when that mod is installed.").push("compat");
        group(b, "compat", "jei", "Just Enough Items pages for the Grafting Bench, the den and the herbs");
        group(b, "compat", "biomesoplenty", "Natural spawns in Biomes O' Plenty biomes");
        group(b, "compat", "regions_unexplored", "Natural spawns in Regions Unexplored biomes");
        b.pop();

        SPEC = b.build();
    }

    private static void family(ForgeConfigSpec.Builder b, Kind k) {
        java.util.List<String> ids = new java.util.ArrayList<>();
        ids.add(k.id);
        for (Ferox f : Ferox.values()) if (f.kind == k) ids.add(f.id);
        for (Wild w : Wild.values()) if (w.kind == k && !w.is(VerdureRules.BOSS)) ids.add(w.id);
        StringBuilder names = new StringBuilder();
        for (String id : ids) names.append(names.isEmpty() ? "" : ", ").append(title(id));
        group(b, "mobs", k.id + "_family", "The " + title(k.id) + " family: " + names, ids.toArray(String[]::new));
    }

    private static String title(String id) {
        StringBuilder s = new StringBuilder();
        for (String part : id.split("_")) s.append(s.isEmpty() ? "" : " ").append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        return s.toString();
    }

    private static void group(ForgeConfigSpec.Builder b, String section, String name, String comment, String... entities) {
        String key = section + "." + name;
        SWITCHES.put(key, b.comment(comment).define(name, true));
        for (String e : entities) ENTITY_SWITCH.put(e, key);
    }

    /** Whether the switch with this key is on. Unknown keys, and any call before the config file has loaded, read as on. */
    public static boolean on(String key) {
        ForgeConfigSpec.BooleanValue value = SWITCHES.get(key);
        return value == null || !SPEC.isLoaded() || value.get();
    }

    /** Whether this boss may be woken and its site placed in the world. */
    public static boolean boss(Wild w) {
        return on("bosses." + w.id);
    }

    /** Whether a Flora Ferox entity, by id path, may enter play. */
    public static boolean entityOn(String path) {
        String key = ENTITY_SWITCH.get(path);
        return key == null || on(key);
    }

    /** Whether this entity type may enter play. Other mods' entities are always allowed. */
    public static boolean entityOn(EntityType<?> type) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        return !FloraFerox.MODID.equals(id.getNamespace()) || entityOn(id.getPath());
    }

    /** Whether natural spawns may use a biome from this namespace (the optional biome mods). */
    public static boolean biomeOn(String namespace) {
        return switch (namespace) {
            case "biomesoplenty" -> on("compat.biomesoplenty");
            case "regions_unexplored" -> on("compat.regions_unexplored");
            default -> true;
        };
    }

    private VerdureConfig() { }
}
