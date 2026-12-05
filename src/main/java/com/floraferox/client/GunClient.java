package com.floraferox.client;

import com.floraferox.FloraFerox;
import com.floraferox.GunEnchants;
import com.floraferox.VerdureWeapons;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.client.event.ComputeFovModifierEvent;

/**
 * 1.8, the seed guns' enchantments on the client (GunEnchants): the Heartsight model (on 1.20.1 the floraferox:sight
 * item property, VerdureClient), and Heartsight's zoom while sneaking with the gun in hand.
 */
@EventBusSubscriber(modid = FloraFerox.MODID, value = Dist.CLIENT)
public final class GunClient {
    private GunClient() { }

    /** Heartsight's zoom, 0 to 1, this tick and last (eased in and out over GunEnchants.SIGHT_TICKS). */
    private static float zoom, zoomO;

    static boolean sighting(Player p) {
        if (p == null || !p.isShiftKeyDown()) return false;
        ItemStack held = p.getMainHandItem();
        return held.getItem() instanceof VerdureWeapons.BloomGun && GunEnchants.has(held, GunEnchants.HEARTSIGHT);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        zoomO = zoom;
        float step = 1F / GunEnchants.SIGHT_TICKS;
        zoom = Mth.clamp(zoom + (sighting(Minecraft.getInstance().player) ? step : -step), 0F, 1F);
    }

    @SubscribeEvent
    public static void fov(ComputeFovModifierEvent e) {
        if (e.getPlayer() != Minecraft.getInstance().player) return;
        float z = Mth.lerp(Minecraft.getInstance().getFrameTime(), zoomO, zoom);
        if (z > 0F) e.setNewFovModifier(e.getNewFovModifier() * Mth.lerp(z * z * (3F - 2F * z), 1F, GunEnchants.SIGHT_FOV));
    }
}
