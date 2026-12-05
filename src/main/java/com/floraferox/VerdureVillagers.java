package com.floraferox;

import com.google.common.collect.ImmutableSet;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The Weedwarden (docs/DESIGN.md, section 7): Terraria's town NPC, a villager's trade here. Any unemployed villager near a
 * Grafting Bench takes it up; her "Bounties" take the hunt's tokens for seeds, genes, guides, charms and weapons.
 * 1.21.1 has no trade set registry: the same data (data/floraferox/trade_set, villager_trade and tags/villager_trade,
 * written by tools/gen/verdure/content.py) is read from the jar into VillagerTradesEvent listings, and each level's
 * amount is applied by mixin/VillagerMixin.
 */
@EventBusSubscriber(modid = FloraFerox.MODID)
public final class VerdureVillagers {
    private VerdureVillagers() { }

    public static final DeferredRegister<PoiType> POI_TYPES = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, FloraFerox.MODID);
    public static final DeferredRegister<VillagerProfession> PROFESSIONS = DeferredRegister.create(Registries.VILLAGER_PROFESSION, FloraFerox.MODID);

    public static final DeferredHolder<PoiType, PoiType> WEEDWARDEN_POI = POI_TYPES.register("weedwarden",
            () -> new PoiType(ImmutableSet.copyOf(VerdureBlocks.GRAFTING_BENCH.get().getStateDefinition().getPossibleStates()), 1, 1));

    public static final DeferredHolder<VillagerProfession, VillagerProfession> WEEDWARDEN = PROFESSIONS.register("weedwarden",
            () -> new VillagerProfession("weedwarden", poi -> poi.is(WEEDWARDEN_POI.getKey()), poi -> poi.is(WEEDWARDEN_POI.getKey()),
                    ImmutableSet.of(), ImmutableSet.of(), SoundEvents.VILLAGER_WORK_FARMER));

    private static final String DATA = "/data/" + FloraFerox.MODID + "/";
    private static final int[] AMOUNT = new int[6];

    /** How many of a level's trades a Weedwarden offers (the trade set's amount). */
    public static int amount(int level) {
        if (level < 1 || level > 5) return 2;
        if (AMOUNT[level] == 0) AMOUNT[level] = Math.round(read("trade_set/weedwarden/level_" + level).get("amount").getAsFloat());
        return AMOUNT[level];
    }

    @SubscribeEvent
    public static void trades(VillagerTradesEvent e) {
        if (e.getType() != WEEDWARDEN.get()) return;
        for (int lvl = 1; lvl <= 5; lvl++) {
            String tag = read("trade_set/weedwarden/level_" + lvl).get("trades").getAsString();   // "#floraferox:weedwarden/level_N"
            ResourceLocation tagId = ResourceLocation.parse(tag.substring(1));
            for (JsonElement v : read("tags/villager_trade/" + tagId.getPath()).getAsJsonArray("values")) {
                ResourceLocation id = ResourceLocation.parse(v.getAsString());
                e.getTrades().get(lvl).add(listing(read("villager_trade/" + id.getPath())));
            }
        }
    }

    private static VillagerTrades.ItemListing listing(JsonObject t) {
        JsonObject wants = t.getAsJsonObject("wants"), gives = t.getAsJsonObject("gives"), extra = t.getAsJsonObject("additional_wants");
        Item want = item(wants), give = item(gives);
        int wantCount = count(wants), giveCount = count(gives);
        Item extraItem = extra == null ? null : item(extra);
        int extraCount = extra == null ? 0 : count(extra);
        int maxUses = Math.round(t.get("max_uses").getAsFloat()), xp = Math.round(t.get("xp").getAsFloat());
        float discount = t.get("reputation_discount").getAsFloat();
        return (trader, random) -> new MerchantOffer(new ItemCost(want, wantCount),
                extraItem == null ? Optional.empty() : Optional.of(new ItemCost(extraItem, extraCount)),
                new ItemStack(give, giveCount), maxUses, xp, discount);
    }

    private static Item item(JsonObject o) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(o.get("id").getAsString()));
    }

    private static int count(JsonObject o) {
        return o.has("count") ? Math.round(o.get("count").getAsFloat()) : 1;
    }

    private static JsonObject read(String path) {
        try (InputStream in = VerdureVillagers.class.getResourceAsStream(DATA + path + ".json")) {
            if (in == null) throw new IllegalStateException("missing " + DATA + path + ".json");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
