package com.floraferox.client;

import com.floraferox.VerdureAnimations;
import com.floraferox.VerdureModels;
import com.floraferox.model.AnimState;
import com.floraferox.model.ModelSpec;
import com.floraferox.model.Pose;
import java.util.EnumSet;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;

/**
 * A vanilla EntityModel built from a shared {@link ModelSpec} and animated by shared
 * animation code (VerdureAnimations) through the {@link Pose} interface.
 * On 1.21.1 the renderer hands the entity's per-mob extras in through {@link #extra} just before setupAnim.
 */
public class SpecModel<E extends Entity> extends HierarchicalModel<E> {
    private static final float DEG = (float) Math.PI / 180F;
    private final ModelPart root;
    public final AnimState anim = new AnimState();
    /** Set by the renderer for the current entity: fills the mob's own fields of {@link #anim}. */
    public Consumer<AnimState> extra = a -> {};
    private final ModelPart[] parts;
    private final BiConsumer<Pose, AnimState> animation;
    /** Its baked hurt, death and look clips, or null when it has none. */
    private final VerdureModels.Extra clips;
    /** How much of the normal motion still plays (it fades out as the death clip takes over). */
    private float keep = 1F;

    private final Pose pose = new Pose() {
        @Override
        public void rot(int i, float x, float y, float z) {
            ModelPart p = parts[i];
            p.xRot += x * keep;
            p.yRot += y * keep;
            p.zRot += z * keep;
        }

        @Override
        public void move(int i, float x, float y, float z) {
            ModelPart p = parts[i];
            p.x += x * keep;
            p.y += y * keep;
            p.z += z * keep;
        }

        @Override
        public void scale(int i, float s) {
            ModelPart p = parts[i];
            p.xScale *= s;
            p.yScale *= s;
            p.zScale *= s;
        }

        @Override
        public void scale(int i, float x, float y, float z) {
            ModelPart p = parts[i];
            p.xScale *= x;
            p.yScale *= y;
            p.zScale *= z;
        }

        @Override
        public void visible(int i, boolean v) { parts[i].visible = v; }
    };

    public SpecModel(ModelPart root, ModelSpec spec, BiConsumer<Pose, AnimState> animation) {
        this.root = root;
        this.animation = animation;
        this.clips = VerdureModels.extra(spec.name);
        this.parts = new ModelPart[spec.parts.length];
        for (int i = 0; i < spec.parts.length; i++) {
            ModelSpec.Part p = spec.parts[i];
            parts[i] = (p.parent < 0 ? root : parts[p.parent]).getChild(p.name);
        }
    }

    public static LayerDefinition createLayer(ModelSpec spec) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition[] defs = new PartDefinition[spec.parts.length];
        for (int i = 0; i < spec.parts.length; i++) {
            ModelSpec.Part p = spec.parts[i];
            CubeListBuilder cubes = CubeListBuilder.create();
            for (ModelSpec.Cube c : p.cubes) {
                cubes.texOffs(c.u, c.v).mirror(c.mirror);
                if (c.w == 0 || c.h == 0 || c.d == 0) {
                    // a flat plane: one face, seen from both sides (its two coincident faces, drawn without culling,
                    // flickered against each other: z-fighting)
                    Direction face = c.h == 0 ? Direction.UP : c.w == 0 ? Direction.EAST : Direction.NORTH;
                    cubes.addBox(c.x, c.y, c.z, c.w, c.h, c.d, EnumSet.of(face));
                } else {
                    cubes.addBox(c.x, c.y, c.z, c.w, c.h, c.d, new CubeDeformation(c.inflate));
                }
            }
            PartDefinition parent = p.parent < 0 ? mesh.getRoot() : defs[p.parent];
            defs[i] = parent.addOrReplaceChild(p.name, cubes, PartPose.offsetAndRotation(p.px, p.py, p.pz, p.rx, p.ry, p.rz));
        }
        return LayerDefinition.create(mesh, spec.texWidth, spec.texHeight);
    }

    @Override
    public ModelPart root() { return root; }

    @Override
    public void setupAnim(E entity, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
        AnimState a = anim;
        a.reset();
        a.age = age;
        a.limbSwing = limbSwing;
        a.limbAmount = limbAmount;
        a.headYaw = headYaw * DEG;
        a.headPitch = headPitch * DEG;
        extra.accept(a);
        root.getAllParts().forEach(p -> { p.resetPose(); p.visible = true; });
        AnimState s = a;
        keep = s.death >= 0F && clips != null && clips.death() != null ? 1F - smooth(s.death / 0.2F) : 1F;
        animation.accept(pose, s);
        keep = 1F;
        if (clips == null) return;
        if (s.death >= 0F && clips.death() != null) {
            VerdureAnimations.extra(pose, clips.death(), s.death, false, 1F);
            return;
        }
        if (s.hurt >= 0F && clips.hurt() != null) VerdureAnimations.extra(pose, clips.hurt(), s.hurt, false, 1F);
        if (clips.look() != null && s.mode == 0) {
            // now and then, standing still, it looks around: 4 s in every 20 s, faded in and out
            float t = (s.age % LOOK_EVERY) / LOOK_TICKS;
            float w = t < 1F ? smooth(Math.min(t, 1F - t) * 5F) * (1F - Math.min(1F, s.limbAmount * 3F)) : 0F;
            if (w > 0F) VerdureAnimations.extra(pose, clips.look(), t, true, w);
        }
    }

    private static final float LOOK_EVERY = 400F, LOOK_TICKS = 80F;

    private static float smooth(float x) {
        x = Math.max(0F, Math.min(1F, x));
        return x * x * (3F - 2F * x);
    }
}
