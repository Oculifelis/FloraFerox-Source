package com.floraferox.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.floraferox.FloraFerox;
import com.floraferox.Looks;
import com.floraferox.VerdureLooks.Look;
import com.floraferox.VerdureModels;
import com.floraferox.model.AnimState;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/**
 * Generic renderer for every Flora Ferox mob: cutout base texture plus an additive, fullbright glow layer
 * (RenderType.eyes) that lights only the luminous parts painted in the {@code _glow} texture. Each of the mob's looks
 * (Looks, docs/DESIGN.md section 12) has its own texture and glow, and some their own model.
 */
public class SpecRenderer<T extends Mob> extends MobRenderer<T, SpecModel<T>> {
    private final ResourceLocation texture;
    private final RenderType glow;
    private final SpecModel<T> base;
    private final ResourceLocation[][] textures;          // [phase - 1][look]: a boss's paint changes with its fight
    private final RenderType[][] glows;
    private final SpecModel<T>[] models;
    private final Map<String, Integer> index = new HashMap<>();
    private final float scale;
    private int minBlockLight;
    private final BiConsumer<T, AnimState> extractor;
    /** It has a baked death clip, which replaces the vanilla sideways tip-over. */
    private final boolean ownDeath;

    /** own: a look's own model by its key ("mob/look"). */
    @SuppressWarnings("unchecked")
    public SpecRenderer(EntityRendererProvider.Context ctx, SpecModel<T> model, String name, float shadow, float scale, BiConsumer<T, AnimState> extractor,
                        Function<String, SpecModel<T>> own) {
        super(ctx, model, shadow * scale);
        this.texture = FloraFerox.id("textures/entity/" + name + ".png");
        this.scale = scale;
        this.extractor = extractor;
        VerdureModels.Extra ex = VerdureModels.extra(name);
        this.ownDeath = ex != null && ex.death() != null;
        this.glow = RenderType.eyes(FloraFerox.id("textures/entity/" + name + "_glow.png"));
        this.base = model;
        Look[] looks = Looks.of(name);
        int phases = VerdureModels.phases(name);
        textures = new ResourceLocation[phases][looks.length];
        glows = new RenderType[phases][looks.length];
        models = new SpecModel[looks.length];
        for (int i = 0; i < looks.length; i++) {
            String id = looks[i].id();
            index.put(id, i);
            textures[0][i] = i == 0 ? texture : FloraFerox.id("textures/entity/" + name + "/" + id + ".png");
            glows[0][i] = i == 0 ? glow : RenderType.eyes(FloraFerox.id("textures/entity/" + name + "/" + id + "_glow.png"));
            for (int n = 2; n <= phases; n++) {                // <name>_phase<n>.png, <name>/<look>_phase<n>.png
                String stem = "textures/entity/" + name + (i == 0 ? "" : "/" + id) + "_phase" + n;
                textures[n - 1][i] = FloraFerox.id(stem + ".png");
                glows[n - 1][i] = RenderType.eyes(FloraFerox.id(stem + "_glow.png"));
            }
            models[i] = looks[i].model() ? own.apply(name + "/" + id) : model;
        }
        addLayer(new EyesLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbAmount,
                               float partial, float age, float headYaw, float headPitch) {
                if (entity.isInvisible()) return;
                // the glow's brightness comes from the animation (a pulse, a fade in death): tint the additive pass
                int g = Math.round(Math.max(0F, Math.min(1F, getParentModel().anim.glow)) * 255F);
                if (g == 0) return;
                getParentModel().renderToBuffer(pose, buffers.getBuffer(glowType(entity)), 15728640, OverlayTexture.NO_OVERLAY,
                        0xFF000000 | g << 16 | g << 8 | g);
            }

            @Override
            public RenderType renderType() { return glow; }
        });
        // a worn barding: the mount's own paint again in a tinted, see-through shell a little larger, scaled from its feet
        addLayer(new net.minecraft.client.renderer.entity.layers.RenderLayer<T, SpecModel<T>>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbAmount,
                               float partial, float age, float headYaw, float headPitch) {
                int tint = bardingOf(entity);
                if (tint == 0 || entity.isInvisible()) return;
                pose.pushPose();
                pose.translate(0F, 1.501F, 0F);
                pose.scale(1.06F, 1.04F, 1.06F);
                pose.translate(0F, -1.501F, 0F);
                getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(getTextureLocation(entity))), light,
                        OverlayTexture.NO_OVERLAY, tint);
                pose.popPose();
            }
        });
    }

    /** A worn barding's overlay colour (ARGB, 0: none). */
    private static int bardingOf(Mob entity) {
        com.floraferox.MountRules.Barding b = entity instanceof com.floraferox.FeroxMount ? com.floraferox.MountRules.barding(entity.getBodyArmorItem()) : null;
        return b == null ? 0 : 0x9A000000 | b.tint() & 0xFFFFFF;
    }

    /** The emissive pass; a creature with several forms picks one per entity. */
    protected RenderType glowType(T entity) { return glows[phase()][lookOf(entity)]; }

    /**
     * Its paint's phase (0-based) for the entity being drawn: the animation's stage (1 when it has none), as far as it
     * has. 1.21.1: read from the model's animation state, which setupAnim fills before the texture is asked for.
     */
    private int phase() { return Math.max(0, Math.min(textures.length, getModel().anim.stage) - 1); }

    private int lookOf(T entity) { return index.getOrDefault(entity.getData(Looks.LOOK), 0); }

    /** Never render darker than this block light (small night flyers must stay readable). */
    public SpecRenderer<T> minBlockLight(int light) {
        this.minBlockLight = light;
        return this;
    }

    @Override
    protected int getBlockLightLevel(T entity, net.minecraft.core.BlockPos pos) {
        return Math.max(minBlockLight, super.getBlockLightLevel(entity, pos));
    }

    public static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(FloraFerox.id(name), "main");
    }

    @Override
    public void render(T entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        SpecModel<T> m = models[lookOf(entity)];
        this.model = m;
        m.extra = a -> {
            extractor.accept(entity, a);
            if (entity.hurtTime > 0) a.hurt = Math.min(1F, (10 - entity.hurtTime + partial) / 10F);
            if (entity.deathTime > 0) a.death = Math.min(1F, (entity.deathTime + partial) / 20F);
        };
        try {
            super.render(entity, yaw, partial, pose, buffers, light);
        } finally {
            m.extra = a -> {};
            this.model = base;
        }
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) { return textures[phase()][lookOf(entity)]; }

    @Override
    protected float getFlipDegrees(T entity) { return ownDeath ? 0F : super.getFlipDegrees(entity); }

    @Override
    protected void scale(T entity, PoseStack pose, float partial) {
        float s = scale * entity.getAgeScale();               // a baby grazer at half size
        pose.scale(s, s, s);
    }
}
