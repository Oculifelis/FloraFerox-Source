package com.floraferox;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * 1.20.1: the Weedwarden's Bounties as a table (26.1 keeps them as trade sets in data/floraferox/trade_set/weedwarden).
 * Written by tools/port/1.20.1/trades.py from that data; rerun it rather than editing this file.
 *
 * <p>A 1.20.1 villager learns two listings per level; each level here is one listing that draws the level's own count
 * (three, two at the last) at random from its pool, so she learns as many offers as on 26.1.
 */
@EventBusSubscriber(modid = FloraFerox.MODID)
public final class VerdureTrades {
    private VerdureTrades() { }

    public record Trade(String wants, int wantsCount, String extra, int extraCount, String gives, int givesCount, int maxUses, int xp, float discount) {
        MerchantOffer offer() {
            ItemStack b = extra == null ? ItemStack.EMPTY : stack(extra, extraCount);
            return new MerchantOffer(stack(wants, wantsCount), b, stack(gives, givesCount), maxUses, xp, discount);
        }

        private static ItemStack stack(String id, int count) {
            return new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation(id)), count);
        }
    }

    public record Level(int amount, List<Trade> trades) { }

    public static final List<Level> LEVELS = List.of(
        // level 1: 3 of these
        new Level(3, List.of(
            new Trade("minecraft:emerald", 1, null, 0, "floraferox:growers_almanac_1", 1, 4, 2, 0.05F),
            new Trade("minecraft:wheat_seeds", 20, null, 0, "minecraft:emerald", 1, 16, 2, 0.05F),
            new Trade("floraferox:duskpetal_token", 1, null, 0, "floraferox:duskpetal_seeds", 3, 12, 2, 0.05F),
            new Trade("floraferox:pulseroot_token", 1, null, 0, "floraferox:pulseroot_seeds", 3, 12, 2, 0.05F),
            new Trade("floraferox:moonwisp_token", 1, null, 0, "floraferox:moonwisp_seeds", 3, 12, 2, 0.05F),
            new Trade("floraferox:mirecap_token", 1, null, 0, "floraferox:mirecap_seeds", 3, 12, 2, 0.05F))),
        // level 2: 3 of these
        new Level(3, List.of(
            new Trade("minecraft:emerald", 3, null, 0, "floraferox:growers_almanac_2", 1, 4, 5, 0.05F),
            new Trade("minecraft:emerald", 2, null, 0, "floraferox:seed_pellet", 24, 12, 5, 0.05F),
            new Trade("floraferox:duskpetal_token", 2, null, 0, "floraferox:pulseroot_token", 1, 12, 5, 0.05F),
            new Trade("floraferox:duskpetal_token", 5, "minecraft:emerald", 3, "floraferox:dusk_sceptre", 1, 3, 5, 0.05F),
            new Trade("floraferox:pulseroot_token", 2, null, 0, "floraferox:moonwisp_token", 1, 12, 5, 0.05F),
            new Trade("floraferox:pulseroot_token", 5, "minecraft:emerald", 3, "floraferox:pulse_pistol", 1, 3, 5, 0.05F),
            new Trade("floraferox:moonwisp_token", 2, null, 0, "floraferox:mirecap_token", 1, 12, 5, 0.05F),
            new Trade("floraferox:moonwisp_token", 5, "minecraft:emerald", 3, "floraferox:moonwisp_whip", 1, 3, 5, 0.05F),
            new Trade("floraferox:mirecap_token", 2, null, 0, "floraferox:duskpetal_token", 1, 12, 5, 0.05F),
            new Trade("floraferox:mirecap_token", 5, "minecraft:emerald", 3, "floraferox:mirecap_cleaver", 1, 3, 5, 0.05F),
            new Trade("floraferox:snapjaw_petal", 3, null, 0, "minecraft:emerald", 1, 16, 5, 0.05F),
            new Trade("floraferox:hookburr", 3, null, 0, "minecraft:emerald", 1, 16, 5, 0.05F),
            new Trade("floraferox:lantern_husk", 3, null, 0, "minecraft:emerald", 1, 16, 5, 0.05F),
            new Trade("floraferox:orchid_blade", 3, null, 0, "minecraft:emerald", 1, 16, 5, 0.05F),
            new Trade("floraferox:cattail_fluff", 3, null, 0, "minecraft:emerald", 1, 16, 5, 0.05F),
            new Trade("floraferox:sundew_glue", 3, null, 0, "minecraft:emerald", 1, 16, 5, 0.05F),
            new Trade("minecraft:emerald", 3, null, 0, "floraferox:burr_pellet", 16, 12, 5, 0.05F),
            new Trade("minecraft:emerald", 4, "minecraft:string", 4, "floraferox:bonding_twine", 1, 8, 5, 0.05F))),
        // level 3: 3 of these
        new Level(3, List.of(
            new Trade("minecraft:emerald", 5, null, 0, "floraferox:growers_almanac_3", 1, 4, 10, 0.05F),
            new Trade("floraferox:duskpetal_token", 3, null, 0, "floraferox:ember_graft", 1, 8, 10, 0.05F),
            new Trade("floraferox:duskpetal_token", 8, "minecraft:emerald", 6, "floraferox:dusk_charm", 1, 2, 10, 0.05F),
            new Trade("floraferox:pulseroot_token", 3, null, 0, "floraferox:ember_graft", 1, 8, 10, 0.05F),
            new Trade("floraferox:pulseroot_token", 8, "minecraft:emerald", 6, "floraferox:pulse_charm", 1, 2, 10, 0.05F),
            new Trade("floraferox:moonwisp_token", 3, null, 0, "floraferox:ember_graft", 1, 8, 10, 0.05F),
            new Trade("floraferox:moonwisp_token", 8, "minecraft:emerald", 6, "floraferox:moon_charm", 1, 2, 10, 0.05F),
            new Trade("floraferox:mirecap_token", 3, null, 0, "floraferox:ember_graft", 1, 8, 10, 0.05F),
            new Trade("floraferox:mirecap_token", 8, "minecraft:emerald", 6, "floraferox:mire_charm", 1, 2, 10, 0.05F))),
        // level 4: 3 of these
        new Level(3, List.of(
            new Trade("floraferox:duskpetal_token", 4, null, 0, "floraferox:rime_graft", 1, 8, 15, 0.05F),
            new Trade("floraferox:duskpetal_token", 2, null, 0, "floraferox:duskflare_seeds", 2, 12, 15, 0.05F),
            new Trade("floraferox:pulseroot_token", 4, null, 0, "floraferox:rime_graft", 1, 8, 15, 0.05F),
            new Trade("floraferox:pulseroot_token", 2, null, 0, "floraferox:pulseflare_seeds", 2, 12, 15, 0.05F),
            new Trade("floraferox:moonwisp_token", 4, null, 0, "floraferox:rime_graft", 1, 8, 15, 0.05F),
            new Trade("floraferox:moonwisp_token", 2, null, 0, "floraferox:moonflare_seeds", 2, 12, 15, 0.05F),
            new Trade("floraferox:mirecap_token", 4, null, 0, "floraferox:rime_graft", 1, 8, 15, 0.05F),
            new Trade("floraferox:mirecap_token", 2, null, 0, "floraferox:mireflare_seeds", 2, 12, 15, 0.05F),
            new Trade("minecraft:emerald", 12, "floraferox:snapjaw_petal", 3, "floraferox:snapjaw_charm", 1, 2, 15, 0.05F),
            new Trade("minecraft:emerald", 12, "floraferox:hookburr", 3, "floraferox:hookburr_charm", 1, 2, 15, 0.05F),
            new Trade("minecraft:emerald", 12, "floraferox:lantern_husk", 3, "floraferox:lantern_charm", 1, 2, 15, 0.05F),
            new Trade("minecraft:emerald", 12, "floraferox:orchid_blade", 3, "floraferox:orchid_charm", 1, 2, 15, 0.05F),
            new Trade("minecraft:emerald", 12, "floraferox:cattail_fluff", 3, "floraferox:cattail_charm", 1, 2, 15, 0.05F),
            new Trade("minecraft:emerald", 12, "floraferox:sundew_glue", 3, "floraferox:sundew_charm", 1, 2, 15, 0.05F))),
        // level 5: 2 of these
        new Level(2, List.of(
            new Trade("floraferox:duskpetal_token", 3, null, 0, "floraferox:duskrime_seeds", 2, 12, 30, 0.05F),
            new Trade("floraferox:duskpetal_token", 10, "minecraft:emerald", 8, "floraferox:ember_sceptre", 1, 2, 30, 0.05F),
            new Trade("floraferox:duskpetal_token", 16, "minecraft:emerald", 16, "floraferox:rime_sceptre", 1, 1, 30, 0.05F),
            new Trade("floraferox:pulseroot_token", 3, null, 0, "floraferox:pulserime_seeds", 2, 12, 30, 0.05F),
            new Trade("floraferox:pulseroot_token", 10, "minecraft:emerald", 8, "floraferox:scorch_spitter", 1, 2, 30, 0.05F),
            new Trade("floraferox:pulseroot_token", 16, "minecraft:emerald", 16, "floraferox:rime_repeater", 1, 1, 30, 0.05F),
            new Trade("floraferox:moonwisp_token", 3, null, 0, "floraferox:moonrime_seeds", 2, 12, 30, 0.05F),
            new Trade("floraferox:moonwisp_token", 10, "minecraft:emerald", 8, "floraferox:moonflare_whip", 1, 2, 30, 0.05F),
            new Trade("floraferox:moonwisp_token", 16, "minecraft:emerald", 16, "floraferox:moonrime_whip", 1, 1, 30, 0.05F),
            new Trade("floraferox:mirecap_token", 3, null, 0, "floraferox:mirerime_seeds", 2, 12, 30, 0.05F),
            new Trade("floraferox:mirecap_token", 10, "minecraft:emerald", 8, "floraferox:flare_cleaver", 1, 2, 30, 0.05F),
            new Trade("floraferox:mirecap_token", 16, "minecraft:emerald", 16, "floraferox:rime_cleaver", 1, 1, 30, 0.05F),
            new Trade("minecraft:emerald", 24, "floraferox:moonwisp_token", 4, "floraferox:crownseed", 1, 3, 30, 0.05F))));

    /** One level's draw: the first offers go straight onto the villager, the last is the listing's own. */
    static VillagerTrades.ItemListing listing(Level lvl) {
        return (Entity trader, RandomSource random) -> {
            List<Trade> pool = new ArrayList<>(lvl.trades());
            int n = Math.min(lvl.amount(), pool.size());
            List<MerchantOffer> picked = new ArrayList<>();
            for (int i = 0; i < n; i++) picked.add(pool.remove(random.nextInt(pool.size())).offer());
            if (trader instanceof AbstractVillager v) for (int i = 0; i < picked.size() - 1; i++) v.getOffers().add(picked.get(i));
            return picked.isEmpty() ? null : picked.get(picked.size() - 1);
        };
    }

    @SubscribeEvent
    public static void trades(VillagerTradesEvent e) {
        if (e.getType() != VerdureVillagers.WEEDWARDEN.get()) return;
        for (int lvl = 1; lvl <= LEVELS.size(); lvl++) {
            var list = e.getTrades().get(lvl);
            list.clear();
            list.add(listing(LEVELS.get(lvl - 1)));
        }
    }
}
