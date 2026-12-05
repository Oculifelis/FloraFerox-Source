package com.floraferox;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Flora Ferox (docs/DESIGN.md), inspired by Violent Verdure, the Terraria mod by Violytta Ran: the Pulse Gnat, the Mire
 * Ghast, the Dusk Sprig and the Moon Tick (1.0, first built inside Ars Moriendi), and in 1.1 the herbs they grow from, the
 * Grafting Bench, the brews, the gear, the tokens and the Weedwarden.
 */
@Mod(FloraFerox.MODID)
public final class FloraFerox {
    public static final String MODID = "floraferox";

    public FloraFerox() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        GrottoData.init();                               // 1.21: the deep grottoes' tables, blocks and items (section 18)
        GrottoBlocks.init();
        GrottoItems.init();
        GrottoBlocks.FLUID_TYPES.register(modBus);
        GrottoBlocks.FLUIDS.register(modBus);
        VerdureEntities.ENTITIES.register(modBus);
        VerdureBlocks.BLOCKS.register(modBus);
        VerdureBlocks.MENUS.register(modBus);
        VerdureBlocks.FEATURES.register(modBus);
        VerdureItems.ITEMS.register(modBus);
        VerdurePotions.EFFECTS.register(modBus);
        VerdurePotions.POTIONS.register(modBus);
        VerdureVillagers.POI_TYPES.register(modBus);
        VerdureVillagers.PROFESSIONS.register(modBus);
        VerdureModEvents.TABS.register(modBus);
        VerdureEnchantments.ENCHANTMENTS.register(modBus);
        VerdureSets.LOOT_MODIFIERS.register(modBus);         // 1.20.1: Smelter's Touch
        GunTrigger.register();
        VerdureWeapons.Whip.register();                  // 1.6: the whips are Fundamentum cord whips
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MODID, path);
    }
}
