package com.floraferox;

import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.Entity;

/**
 * Names for this mod's boss bars. The bar always carries the entity type's translation key so the client can pick the
 * boss's own bar look; a name tag rides along as the shown text.
 */
public final class BossBarNames {
    /** Shows only its first argument (the name tag); the second is the type's name, kept for the client's lookup. */
    public static final String NAMED = "boss_bar.floraferox.named";
    /** Bosses with their own bar look (sprites in textures/gui/sprites/boss_bar/, drawn by client.BossBarOverlay). */
    public static final Set<String> BOSSES = Set.of("thorn_matriarch", "briar_king", "carrion_bloom", "crimson_behemoth",
            "hoarfrost_bloom", "bloomback", "snaremaw", "tuberhorn");
    /** Bosses whose enraged phase has its own fill. */
    public static final Set<String> ENRAGED = Set.of("bloomback", "snaremaw", "tuberhorn");
    private static final String ENTITY = "entity." + FloraFerox.MODID + ".";
    private static final String BOSS = "boss." + FloraFerox.MODID + ".";

    private BossBarNames() {}

    public static Component of(Entity e) {
        Component type = e.getType().getDescription();
        Component tag = e.getCustomName();
        return tag == null ? type : Component.translatable(NAMED, tag, type);
    }

    /** Keep the data-defined phase key while showing a boss's custom name. */
    static void refreshDataName(net.minecraft.world.entity.LivingEntity entity) {
        var boss = com.fundamentum.boss.Bosses.get(entity);
        if (boss == null) return;
        var bar = boss.bar();
        Component current = bar.getName();
        Component base = current;
        if (current.getContents() instanceof TranslatableContents contents && contents.getKey().equals(NAMED)
                && contents.getArgs().length > 1 && contents.getArgs()[1] instanceof Component original) {
            base = original;
        }
        Component tag = entity.getCustomName();
        String key = keyFor(base);
        if (key == null) return;
        if (tag != null && key.endsWith("_enraged")) {
            tag = Component.translatable("boss_bar.floraferox.named_enraged", tag);
        }
        Component updated = tag == null ? base : Component.translatable(NAMED, tag, base);
        if (!current.equals(updated)) bar.setName(updated);
    }

    /** The sprite key for a bar name: {@code <id>} or {@code <id>_enraged}; null when it isn't one of ours. */
    public static String keyFor(Component name) {
        if (!(name.getContents() instanceof TranslatableContents t)) return null;
        String key = t.getKey();
        if (key.equals(BossBarNames.NAMED)) {
            Object[] args = t.getArgs();
            return args.length > 1 && args[1] instanceof Component type ? keyFor(type) : null;
        }
        if (key.startsWith(ENTITY)) {
            String id = key.substring(ENTITY.length());
            return BOSSES.contains(id) ? id : null;
        }
        if (key.startsWith(BOSS) && key.endsWith(".enraged")) {
            String id = key.substring(BOSS.length(), key.length() - ".enraged".length());
            return ENRAGED.contains(id) ? id + "_enraged" : null;
        }
        return null;
    }
}
