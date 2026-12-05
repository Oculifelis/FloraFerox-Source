package com.floraferox.client;

import com.floraferox.FloraFerox;
import com.floraferox.GrottoBlocks;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSources;

/**
 * The deep grottoes' client side (docs/DESIGN.md section 18.5): bog water's look, its still surface repeating every four
 * blocks (block/bog_water_still_<x>_<z>, from _toolkit/fluidgen with --macro 4) with the plain still sprite as fallback.
 */
@EventBusSubscriber(modid = FloraFerox.MODID, value = Dist.CLIENT)
public final class GrottoClient {
    private GrottoClient() { }

    @SubscribeEvent
    static void fluids(RegisterFluidModelsEvent event) {
        Identifier still = FloraFerox.id("block/bog_water_still");
        event.register(new FluidModel.Unbaked(new Material(still), new Material(FloraFerox.id("block/bog_water_flow")),
                new Material(Identifier.withDefaultNamespace("block/water_overlay")), FluidTintSources.constant(0xFFFFFFFF),
                FluidTextures.macroStill(still)), GrottoBlocks.BOG_WATER, GrottoBlocks.FLOWING_BOG_WATER);
    }
}
