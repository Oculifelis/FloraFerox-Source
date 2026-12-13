package com.floraferox;

import com.floraferox.VerdureRules.DamageClass;
import com.floraferox.VerdureRules.Wild;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Hoarfrost Bloom (1.25, docs/DESIGN.md section 19): the ice boss, 300 health and one phase. Its jaws lunge and bite
 * through the Wild brain; on top of that it throws a fan of icicles from the halo of petals behind its head and, when
 * hurt below half, breathes a frost-spore cloud that slows everything near it. Its bar, arena and bag come from Fundamentum
 * (data/floraferox/fundamentum/bosses and boss_bags).
 */
public class HoarfrostBloom extends WildMob {
    /** Ticks between icicle fans, and the range they fly. */
    static final int VOLLEY_EVERY = 90;
    static final double VOLLEY_RANGE = 16.0;
    /** The spore cloud: its radius, how long it chills, and the ticks between clouds. */
    static final double CLOUD_RADIUS = 6.0, CLOUD_HALF_HEIGHT = 2.0;
    static final int CLOUD_EVERY = 200, CLOUD_CHILL_TICKS = 100;
    static final float CLOUD_AT = 0.5F;

    private static final int FAN_TELL = 16, CLOUD_TELL = 24;
    private int fanWindup, cloudWindup;
    private Vec3 cloudCenter;
    private BlockPos cocoon;
    private int volleyIn = VOLLEY_EVERY, cloudIn = CLOUD_EVERY;
    /** For tests: icicle fans thrown and clouds breathed. */
    public int fans, clouds;

    public HoarfrostBloom(EntityType<? extends Monster> type, Level level) {
        super(type, level, Wild.HOARFROST_BLOOM);
    }

    void setCocoon(BlockPos pos) {
        cocoon = pos.immutable();
    }

    boolean belongsTo(BlockPos pos) {
        if (cocoon != null) return cocoon.equals(pos);
        // Earlier saves only have Fundamentum's spawn position.
        var boss = com.fundamentum.boss.Bosses.get(this);
        return boss != null && BlockPos.containing(boss.home()).below().equals(pos);
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag out) {
        super.addAdditionalSaveData(out);
        if (cocoon != null) out.putLong("FrozenCocoon", cocoon.asLong());
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag in) {
        super.readAdditionalSaveData(in);
        cocoon = in.contains("FrozenCocoon", net.minecraft.nbt.Tag.TAG_LONG) ? BlockPos.of(in.getLong("FrozenCocoon")) : null;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        BossBarNames.refreshDataName(this);
        if (cloudWindup > 0) {
            if (volleyIn > 0) volleyIn--;
            if (cloudIn > 0) cloudIn--;
            if (--cloudWindup == 0) {
                cloud(level, cloudCenter);
                cloudCenter = null;
            } else if (cloudWindup % 3 == 0) {
                warnCloud(level, cloudCenter);
            }
            return;
        }
        LivingEntity t = getTarget();
        if (t == null || !t.isAlive()) {
            fanWindup = 0;
            return;
        }
        if (volleyIn > 0) volleyIn--;
        if (cloudIn > 0) cloudIn--;
        double distance = distanceTo(t);
        if (fanWindup > 0) {
            if (--fanWindup == 0) {
                if (hasLineOfSight(t) && distance <= VOLLEY_RANGE) icicles(level, t);
            } else if (fanWindup % 3 == 0) {
                level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + getBbHeight() * 0.9, getZ(), 12, 0.45, 0.28, 0.45, 0.01);
            }
            return;
        }
        if (cloudIn == 0 && getHealth() < getMaxHealth() * CLOUD_AT && distance <= CLOUD_RADIUS) {
            cloudIn = CLOUD_EVERY;
            cloudWindup = CLOUD_TELL;
            cloudCenter = position();
            warnCloud(level, cloudCenter);
        } else if (volleyIn == 0 && distance > 4.0 && distance <= VOLLEY_RANGE && hasLineOfSight(t)) {
            volleyIn = VOLLEY_EVERY;
            fanWindup = FAN_TELL;
        }
    }

    private void warnCloud(ServerLevel level, Vec3 center) {
        for (int i = 0; i < 24; i++) {
            double angle = i * Math.PI / 12;
            level.sendParticles(ParticleTypes.SNOWFLAKE, center.x + CLOUD_RADIUS * Math.cos(angle), center.y + 0.25,
                    center.z + CLOUD_RADIUS * Math.sin(angle), 1, 0.05, 0.08, 0.05, 0);
        }
    }

    /** Three icicles from the halo at its prey, a little apart. */
    private void icicles(ServerLevel level, LivingEntity t) {
        Vec3 from = position().add(0, getBbHeight() * 0.9, 0);
        for (int k = -1; k <= 1; k++) {
            Seedshot s = new Seedshot(level, this, VerdureItems.SHOTS.get("rime_mote").get(), DamageClass.RANGED, (float) Wild.HOARFROST_BLOOM.attack, 3, 40, 0.0);
            s.clinging();
            String element = VerdureElements.element(this, VerdureElements.Attack.RIME);
            if (element != null) s.element(VerdureElements.type(element));
            Vec3 aim = t.getBoundingBox().getCenter().subtract(from).yRot(k * 0.22F);
            s.setPos(from.add(aim.normalize().scale(1.2)));
            s.shoot(aim.x, aim.y, aim.z, 1.1F, 1.0F);
            level.addFreshEntity(s);
        }
        fans++;
    }

    /** The burst uses the marked ring and solid cover blocks it. */
    private void cloud(ServerLevel level, Vec3 center) {
        level.sendParticles(ParticleTypes.SNOWFLAKE, center.x, center.y + 1.5, center.z, 80, CLOUD_RADIUS * 0.4, 0.8, CLOUD_RADIUS * 0.4, 0.05);
        level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, center.x, center.y + 1.0, center.z, 40, CLOUD_RADIUS * 0.4, 0.6, CLOUD_RADIUS * 0.4, 0.02);
        AABB area = new AABB(center, center).inflate(CLOUD_RADIUS, CLOUD_HALF_HEIGHT, CLOUD_RADIUS);
        Vec3 origin = center.add(0, 0.75, 0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e != this && e.isAlive() && !(e instanceof Enemy))) {
            Vec3 offset = e.position().subtract(center);
            if (Math.abs(offset.y) > CLOUD_HALF_HEIGHT || offset.horizontalDistanceSqr() > CLOUD_RADIUS * CLOUD_RADIUS) continue;
            if (level.clip(new ClipContext(origin, e.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) continue;
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, CLOUD_CHILL_TICKS, 2), this);
            e.setTicksFrozen(Math.max(e.getTicksFrozen(), e.getTicksRequiredToFreeze() + 40));
        }
        clouds++;
    }

    /** Frost is its element: powder snow does it no harm. */
    @Override
    public boolean canFreeze() { return false; }
}
