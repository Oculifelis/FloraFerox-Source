package com.floraferox;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;

/** The optional Boss Checklist data (tools/compat/boss_checklist.py): it parses, and every id in it is ours and real. */
final class CompatTests {
    private CompatTests() { }

    private static JsonElement json(GameTestHelper h, String path) {
        InputStream in = CompatTests.class.getResourceAsStream(path);
        h.assertTrue(in != null, path + " is in the jar");
        try (InputStreamReader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(r);
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    static void bossChecklistEntriesResolve(GameTestHelper h) {
        JsonObject lang = json(h, "/assets/floraferox/lang/en_us.json").getAsJsonObject();
        h.assertTrue(lang.has("boss_checklist.mod.floraferox"), "the checklist names the mod");
        var expected = new java.util.HashSet<String>();
        for (VerdureRules.Wild boss : VerdureRules.Wild.values())
            if (boss.is(VerdureRules.BOSS)) expected.add("floraferox:" + boss.id);
        var clientIds = new java.util.HashSet<String>();
        for (JsonElement e : json(h, "/assets/boss_checklist/bosses.json").getAsJsonArray()) {
            JsonObject b = e.getAsJsonObject();
            Identifier id = Identifier.parse(b.get("id").getAsString());
            h.assertTrue(BuiltInRegistries.ENTITY_TYPE.containsKey(id), id + " is a registered mob");
            String key = id.getNamespace() + "_" + id.getPath();
            for (String part : new String[] { "boss", "summon", "info" })
                h.assertTrue(lang.has("boss_checklist." + part + "." + key), id + " has its " + part + " text");
            for (JsonElement d : b.getAsJsonArray("drops")) {
                String item = d.getAsString().split("#")[0];
                h.assertTrue(BuiltInRegistries.ITEM.containsKey(Identifier.parse(item)), id + " drop " + item + " is a real item");
            }
            h.assertTrue(clientIds.add(id.toString()), "duplicate checklist boss " + id);
        }
        h.assertTrue(clientIds.equals(expected), "the checklist lists every Flora Ferox boss: " + clientIds);
        var serverIds = new java.util.HashSet<String>();
        for (JsonElement e : json(h, "/data/boss_checklist/server_bosses_ids.json").getAsJsonArray()) {
            String id = e.getAsJsonObject().get("id").getAsString();
            h.assertTrue(serverIds.add(id), "duplicate defeat tracking id " + id);
        }
        h.assertTrue(serverIds.equals(expected), "defeat tracking covers every Flora Ferox boss: " + serverIds);
        if (net.neoforged.fml.ModList.get().isLoaded("boss_checklist")) {
            try {
                java.lang.reflect.Method isBoss = Class.forName("com.yori3o.boss_checklist.common.server.data.ServerBossIdsLoader")
                        .getMethod("isBoss", String.class);
                for (String id : expected)
                    h.assertTrue((Boolean) isBoss.invoke(null, id), "Boss Checklist counts " + id + " as a boss");
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Boss Checklist's id loader changed shape", e);
            }
        }
        h.succeed();
    }

    /**
     * With -PwithKubeJS the GameTest server loads src/gametest/kubejs: a script adds a recipe that makes our item, removes one
     * of our recipes by id and adds to one of our item tags. Without KubeJS this passes at once.
     */
    static void kubejsTweaksApply(GameTestHelper h) {
        if (!net.neoforged.fml.ModList.get().isLoaded("kubejs")) {
            h.succeed();
            return;
        }
        var level = h.getLevel();
        var recipes = level.getServer().getRecipeManager();
        var key = (java.util.function.Function<Identifier, net.minecraft.resources.ResourceKey<net.minecraft.world.item.crafting.Recipe<?>>>)
                id -> net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, id);
        h.assertTrue(recipes.byKey(key.apply(Identifier.parse("kubejs:floraferox_snow_cocoon"))).isPresent(), "the script's recipe loaded");
        var input = net.minecraft.world.item.crafting.CraftingInput.of(2, 1, java.util.List.of(
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SNOWBALL),
                new net.minecraft.world.item.ItemStack(BuiltInRegistries.ITEM.getValue(FloraFerox.id("moonrime")))));
        var out = recipes.getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level)
                .map(r -> r.value().assemble(input)).orElse(net.minecraft.world.item.ItemStack.EMPTY);
        h.assertTrue(out.is(VerdureItems.RIME_COCOON.get()), "a snowball and moonrime craft a Rime Cocoon, not " + out);
        h.assertTrue(recipes.byKey(key.apply(FloraFerox.id("carrion_bait"))).isEmpty(), "the script removed the Carrion Bait recipe");
        h.assertTrue(recipes.byKey(key.apply(FloraFerox.id("rime_arbalest"))).isPresent(), "other Flora Ferox recipes stay");
        var herbs = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, FloraFerox.id("herbs"));
        h.assertTrue(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SNOWBALL).is(herbs), "the script tagged a snowball as a herb");
        h.succeed();
    }
}
