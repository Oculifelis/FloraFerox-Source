package com.floraferox.client;

import com.floraferox.BossBarNames;
import com.floraferox.FloraFerox;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;

/**
 * Each Flora Ferox boss draws its own boss bar: a frame in the boss's look over a fill in its colours. The boss is
 * found from the bar name's translation key by {@link BossBarNames#keyFor}, so name tags never break it.
 *
 * <p>Plain textures (no GUI sprite atlas before 1.20.2) in {@code textures/gui/sprites/boss_bar/}:
 * {@code <id>_frame} (206x23, the fill's corner at 12,9),
 * {@code <id>_background} and {@code <id>_progress} (182x5, notches baked in), and {@code <id>_enraged_*} fills.
 * The fill sits {@link #SHIFT} below vanilla's bar row so the frame clears the name, and each bar takes
 * {@link #EXTRA} more rows than vanilla's.
 */
@EventBusSubscriber(modid = FloraFerox.MODID, value = Dist.CLIENT)
public final class BossBarOverlay {
    static final int W = 182, H = 5, FRAME_W = 206, FRAME_H = 23, FILL_X = 12, FILL_Y = 9, SHIFT = 8, EXTRA = 12;

    private BossBarOverlay() {}

    private static ResourceLocation sprite(String name) {
        return new ResourceLocation(FloraFerox.MODID, "textures/gui/sprites/boss_bar/" + name + ".png");
    }

    @SubscribeEvent
    public static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress ev) {
        LerpingBossEvent bar = ev.getBossEvent();
        String key = BossBarNames.keyFor(bar.getName());
        if (key == null) return;
        ev.setCanceled(true);
        String boss = key.endsWith("_enraged") ? key.substring(0, key.length() - "_enraged".length()) : key;
        GuiGraphics g = ev.getGuiGraphics();
        int x = ev.getX();
        int y = ev.getY() + SHIFT;
        g.blit(sprite(key + "_background"), x, y, 0f, 0f, W, H, W, H);
        float p = bar.getProgress();
        int width = Mth.floor(p * (W - 1)) + (p > 0 ? 1 : 0); // Mth.lerpDiscrete(p, 0, W) of later versions
        if (width > 0) {
            g.blit(sprite(key + "_progress"), x, y, 0f, 0f, width, H, W, H);
        }
        g.blit(sprite(boss + "_frame"), x - FILL_X, y - FILL_Y, 0f, 0f, FRAME_W, FRAME_H, FRAME_W, FRAME_H);
        Font font = Minecraft.getInstance().font;
        Component name = bar.getName();
        g.drawString(font, name, g.guiWidth() / 2 - font.width(name) / 2, ev.getY() - 9, 0xFFFFFF);
        ev.setIncrement(ev.getIncrement() + EXTRA);
    }
}
