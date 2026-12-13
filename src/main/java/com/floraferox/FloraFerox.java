package com.floraferox;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

/**
 * Flora Ferox (docs/DESIGN.md), inspired by Violent Verdure, the Terraria mod by Violytta Ran: the Pulse Gnat, the Mire
 * Ghast, the Dusk Sprig and the Moon Tick (1.0, first built inside Ars Moriendi), and in 1.1 the herbs they grow from, the
 * Grafting Bench, the brews, the gear, the tokens and the Weedwarden.
 */
@Mod(FloraFerox.MODID)
public final class FloraFerox {
    public static final String MODID = "floraferox";

    public FloraFerox(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, VerdureConfig.SPEC);   // 1.26: on/off switches by group
        GrottoData.init();                               // 1.21: the deep grottoes' tables, blocks and items (section 18)
        GrottoBlocks.init();
        GrottoItems.init();
        GrottoBlocks.FLUID_TYPES.register(modBus);
        GrottoBlocks.FLUIDS.register(modBus);
        VerdureEntities.ENTITIES.register(modBus);
        Looks.ATTACHMENTS.register(modBus);
        VerdureBlocks.BLOCKS.register(modBus);
        VerdureBlocks.MENUS.register(modBus);
        VerdureBlocks.FEATURES.register(modBus);
        VerdureItems.ITEMS.register(modBus);
        VerdureItems.ARMOR_MATERIALS.register(modBus);
        VerdurePotions.EFFECTS.register(modBus);
        VerdurePotions.POTIONS.register(modBus);
        VerdureVillagers.POI_TYPES.register(modBus);
        VerdureVillagers.PROFESSIONS.register(modBus);
        VerdureModEvents.TABS.register(modBus);
        modBus.addListener(VerdureGameTests::onRegisterTests);
        modBus.addListener(GunTrigger::payloads);
        modBus.addListener(Looks::payloads);
        VerdureWeapons.Whip.register();                  // 1.6: the whips are Fundamentum cord whips
        Pets.init();
        MountRules.init();                               // 1.24: mount tables, the bond's look and health                                     // 1.24: pet table and the summon look hook
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
