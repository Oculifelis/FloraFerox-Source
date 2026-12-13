package com.floraferox.client;

import com.floraferox.BossBarNames;
import com.floraferox.FloraFerox;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;

/**
 * Each Flora Ferox boss draws its own boss bar: a frame in the boss's look over a fill in its colours. The boss is
 * found from the bar name's translation key by {@link BossBarNames#keyFor}, so name tags never break it.
 *
 * <p>Sprites live in {@code textures/gui/sprites/boss_bar/}: {@code <id>_frame} (206x23, the fill's corner at 12,9),
 * {@code <id>_background} and {@code <id>_progress} (182x5, notches baked in), and {@code <id>_enraged_*} fills.
 * The fill sits {@link #SHIFT} below vanilla's bar row so the frame clears the name, and each bar takes
 * {@link #EXTRA} more rows than vanilla's.
 */
@EventBusSubscriber(modid = FloraFerox.MODID, value = Dist.CLIENT)
public final class BossBarOverlay {
    static final int W = 182, H = 5, FRAME_W = 206, FRAME_H = 23, FILL_X = 12, FILL_Y = 9, SHIFT = 8, EXTRA = 12;

    private BossBarOverlay() {}

    private static Identifier sprite(String name) {
        return Identifier.fromNamespaceAndPath(FloraFerox.MODID, "boss_bar/" + name);
    }

    @SubscribeEvent
    static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress ev) {
        LerpingBossEvent bar = ev.getBossEvent();
        String key = BossBarNames.keyFor(bar.getName());
        if (key == null) return;
        ev.setCanceled(true);
        String boss = key.endsWith("_enraged") ? key.substring(0, key.length() - "_enraged".length()) : key;
        GuiGraphicsExtractor g = ev.getGuiGraphics();
        int x = ev.getX();
        int y = ev.getY() + SHIFT;
        g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(key + "_background"), x, y, W, H);
        int width = Mth.lerpDiscrete(bar.getProgress(), 0, W);
        if (width > 0) {
            g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(key + "_progress"), W, H, 0, 0, x, y, width, H);
        }
        g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(boss + "_frame"), x - FILL_X, y - FILL_Y, FRAME_W, FRAME_H);
        Font font = Minecraft.getInstance().font;
        Component name = bar.getName();
        g.text(font, name, g.guiWidth() / 2 - font.width(name) / 2, ev.getY() - 9, -1);
        ev.setIncrement(ev.getIncrement() + EXTRA);
    }
}
