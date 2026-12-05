package com.floraferox.client;

import com.floraferox.FloraFerox;
import com.floraferox.GrottoBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * The deep grottoes' client side (docs/DESIGN.md section 18.5): bog water's look, its still surface repeating every four
 * blocks (block/bog_water_still_<x>_<z>, from _toolkit/fluidgen with --macro 4) with the plain still sprite as fallback.
 */
@EventBusSubscriber(modid = FloraFerox.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class GrottoClient {
    private GrottoClient() { }

    private static final ResourceLocation STILL = FloraFerox.id("block/bog_water_still");
    private static final ResourceLocation FLOW = FloraFerox.id("block/bog_water_flow");
    private static final ResourceLocation OVERLAY = ResourceLocation.withDefaultNamespace("block/water_overlay");
    private static final ResourceLocation[] PARTS = new ResourceLocation[16];
    static {
        for (int i = 0; i < 16; i++) PARTS[i] = FloraFerox.id("block/bog_water_still_" + (i >> 2) + "_" + (i & 3));
    }

    @SubscribeEvent
    static void fluids(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return STILL;
            }

            @Override
            public ResourceLocation getStillTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
                return PARTS[(Math.floorMod(pos.getX(), 4) << 2) | Math.floorMod(pos.getZ(), 4)];
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return FLOW;
            }

            @Override
            public ResourceLocation getOverlayTexture() {
                return OVERLAY;
            }
        }, GrottoBlocks.BOG_WATER_TYPE.get());
    }
}
