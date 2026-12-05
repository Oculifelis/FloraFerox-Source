package com.floraferox.client;

import com.floraferox.FloraFerox;
import com.floraferox.GunEnchants;
import com.floraferox.VerdureWeapons;
import com.floraferox.VerdureItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import org.jetbrains.annotations.Nullable;

/**
 * 1.8, the seed guns' enchantments on the client (GunEnchants): the item model condition that picks the Heartsight
 * model, and Heartsight's zoom while sneaking with the gun in hand.
 */
@EventBusSubscriber(modid = FloraFerox.MODID, value = Dist.CLIENT)
public final class GunClient {
    private GunClient() { }

    /**
     * 1.21.1 item model properties (26.1: item model conditions, see tools/port/1.21.1/resources.py):
     * {@code floraferox:heartsight} and {@code floraferox:enchanted} on the seed guns, and the vanilla bow and crossbow
     * pull properties on the Heart Bows and Arbalests.
     */
    @EventBusSubscriber(modid = FloraFerox.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void properties(FMLClientSetupEvent e) {
            e.enqueueWork(() -> {
                for (var holder : VerdureItems.ITEMS.getEntries()) {
                    Item item = holder.get();
                    if (!(item instanceof VerdureWeapons.BloomGun)) continue;
                    ItemProperties.register(item, FloraFerox.id("heartsight"), (stack, level, entity, seed) -> GunEnchants.has(stack, GunEnchants.HEARTSIGHT) ? 1F : 0F);
                    ItemProperties.register(item, FloraFerox.id("enchanted"), (stack, level, entity, seed) -> stack.isEnchanted() ? 1F : 0F);
                }
                ResourceLocation pull = ResourceLocation.withDefaultNamespace("pull"), pulling = ResourceLocation.withDefaultNamespace("pulling");
                for (var bow : VerdureItems.BOWS.values()) {
                    ItemProperties.register(bow.get(), pull, (stack, level, entity, seed) -> entity == null || entity.getUseItem() != stack ? 0F
                            : (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks()) / 20F);
                    ItemProperties.register(bow.get(), pulling, (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1F : 0F);
                }
                for (var crossbow : VerdureItems.CROSSBOWS.values()) {
                    ItemProperties.register(crossbow.get(), pull, (stack, level, entity, seed) -> entity == null || CrossbowItem.isCharged(stack) ? 0F
                            : (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks()) / (float) CrossbowItem.getChargeDuration(stack, entity));
                    ItemProperties.register(crossbow.get(), pulling, (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack
                            && !CrossbowItem.isCharged(stack) ? 1F : 0F);
                    ItemProperties.register(crossbow.get(), ResourceLocation.withDefaultNamespace("charged"), (stack, level, entity, seed) -> CrossbowItem.isCharged(stack) ? 1F : 0F);
                }
            });
        }
    }

    /** Heartsight's zoom, 0 to 1, this tick and last (eased in and out over GunEnchants.SIGHT_TICKS). */
    private static float zoom, zoomO;

    static boolean sighting(Player p) {
        if (p == null || !p.isShiftKeyDown()) return false;
        ItemStack held = p.getMainHandItem();
        return held.getItem() instanceof VerdureWeapons.BloomGun && GunEnchants.has(held, GunEnchants.HEARTSIGHT);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        zoomO = zoom;
        float step = 1F / GunEnchants.SIGHT_TICKS;
        zoom = Mth.clamp(zoom + (sighting(Minecraft.getInstance().player) ? step : -step), 0F, 1F);
    }

    @SubscribeEvent
    public static void fov(ComputeFovModifierEvent e) {
        if (e.getPlayer() != Minecraft.getInstance().player) return;
        float z = Mth.lerp(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true), zoomO, zoom);
        if (z > 0F) e.setNewFovModifier(e.getNewFovModifier() * Mth.lerp(z * z * (3F - 2F * z), 1F, GunEnchants.SIGHT_FOV));
    }
}
