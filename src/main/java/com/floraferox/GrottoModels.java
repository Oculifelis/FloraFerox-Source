package com.floraferox;

import com.floraferox.model.ModelSpec;
import com.floraferox.model.ModelSpec.Cube;
import com.floraferox.model.ModelSpec.Part;
import java.util.Set;

/**
 * The grotto bosses' models until their shapes are baked into VerdureModels (docs/DESIGN.md section 18.6). game.py
 * writes the r4 shapes (tools/gen/verdure/grotto_beetles.py) once the generator next runs; until then get() hands back a
 * plain six-legged stand-in so the renderer and the layer registry have something to bake, and clips() gives the bosses a
 * still walk and attack.
 *
 * TODO(detail textures): textures/entity/tuberhorn.png, bloomback.png and snaremaw.png (each with its _glow) are painted
 * by tools/bossmodels/*_detail.py; the stand-in's UVs only match a 64 x 64 sheet.
 */
public final class GrottoModels {
    private GrottoModels() { }

    /** The three bosses whose shapes the generator has not baked yet. */
    public static final Set<String> BOSSES = Set.of("tuberhorn", "bloomback", "snaremaw");
    private static final VerdureModels.Clip STILL = new VerdureModels.Clip(new int[0], new float[0]);

    /** A model by key: VerdureModels' when it has one, else the stand-in for a grotto boss. */
    public static ModelSpec get(String key) {
        try {
            return VerdureModels.get(key);
        } catch (IllegalArgumentException e) {
            if (BOSSES.contains(base(key))) return standIn(base(key));
            throw e;
        }
    }

    /** A model's baked clips: VerdureModels' when it has them, else a still walk and attack for a grotto boss. */
    public static VerdureModels.Clip[] clips(String key) {
        VerdureModels.Clip[] c = VerdureModels.clips(key);
        if (c == null && BOSSES.contains(base(key))) return new VerdureModels.Clip[] { STILL, STILL };
        return c;
    }

    private static String base(String key) {
        int slash = key.indexOf('/');
        return slash < 0 ? key : key.substring(0, slash);
    }

    /** A beetle: body, head, six legs and its boss's mark (Tuberhorn's horn, Bloomback's petals, Snaremaw's jaws). */
    static ModelSpec standIn(String boss) {
        Cube[] mark = switch (boss) {
            case "tuberhorn" -> new Cube[] { new Cube(0, 48, -1.5F, -9F, -6F, 3, 9, 3, 0F, false) };
            case "bloomback" -> new Cube[] { new Cube(0, 48, -6F, -4F, -6F, 12, 2, 12, 0F, false) };
            default -> new Cube[] { new Cube(0, 48, -4F, -1F, -5F, 3, 2, 5, 0F, false), new Cube(0, 48, 1F, -1F, -5F, 3, 2, 5, 0F, true) };
        };
        Part[] parts = new Part[10];
        parts[0] = new Part("body", -1, 0F, 14F, 0F, 0F, 0F, 0F, new Cube[] { new Cube(0, 0, -7F, -5F, -9F, 14, 9, 18, 0F, false) });
        parts[1] = new Part("head", 0, 0F, -1F, -9F, 0F, 0F, 0F, new Cube[] { new Cube(0, 28, -4F, -3F, -6F, 8, 6, 6, 0F, false) });
        parts[2] = new Part("mark", "bloomback".equals(boss) ? 0 : 1, 0F, "bloomback".equals(boss) ? -5F : -3F,
                "bloomback".equals(boss) ? 0F : -3F, 0F, 0F, 0F, mark);
        int i = 3;
        for (int side = 0; side < 2; side++)
            for (int row = 0; row < 3; row++) {
                float x = side == 0 ? -7F : 7F;
                parts[i++] = new Part("leg_" + (side == 0 ? "l" : "r") + row, 0, x, 2F, -6F + row * 6F, 0F, 0F, side == 0 ? 0.6F : -0.6F,
                        new Cube[] { new Cube(28, 28, -1F, 0F, -1F, 2, 9, 2, 0F, side == 1) });
            }
        return new ModelSpec(boss, 64, 64, java.util.Arrays.copyOf(parts, i));
    }
}
