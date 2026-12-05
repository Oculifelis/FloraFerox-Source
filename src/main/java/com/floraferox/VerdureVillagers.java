package com.floraferox;

import com.google.common.collect.ImmutableSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

/**
 * The Weedwarden (docs/DESIGN.md, section 7): Terraria's town NPC, a villager's trade here. Any unemployed villager near a
 * Grafting Bench takes it up; her "Bounties" (VerdureTrades on 1.20.1, from the trade sets
 * tools/gen/verdure/content.py writes) take the hunt's tokens for seeds, genes, guides, charms and weapons.
 */
public final class VerdureVillagers {
    private VerdureVillagers() { }

    public static final DeferredRegister<PoiType> POI_TYPES = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, FloraFerox.MODID);
    public static final DeferredRegister<VillagerProfession> PROFESSIONS = DeferredRegister.create(Registries.VILLAGER_PROFESSION, FloraFerox.MODID);

    public static final RegistryObject<PoiType> WEEDWARDEN_POI = POI_TYPES.register("weedwarden",
            () -> new PoiType(ImmutableSet.copyOf(VerdureBlocks.GRAFTING_BENCH.get().getStateDefinition().getPossibleStates()), 1, 1));

    public static final RegistryObject<VillagerProfession> WEEDWARDEN = PROFESSIONS.register("weedwarden",
            () -> new VillagerProfession("weedwarden",
                    poi -> poi.is(WEEDWARDEN_POI.getKey()), poi -> poi.is(WEEDWARDEN_POI.getKey()), ImmutableSet.of(), ImmutableSet.of(),
                    SoundEvents.VILLAGER_WORK_FARMER));
}
