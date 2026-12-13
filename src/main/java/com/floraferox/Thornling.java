package com.floraferox;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * 1.24: the Thornling, the Moon whip's summon. A small bramble that hops after its prey and leap-bites from a few blocks
 * off; it takes no fall damage. Its bite rate, leap range and leap cooldown come from its pet entry (Pets), its health,
 * damage and speed from Fundamentum's summon entry.
 */
public class Thornling extends PathfinderMob implements Looks.Wearer {
    private static final EntityDataAccessor<String> LOOK_DATA = SynchedEntityData.defineId(Thornling.class, EntityDataSerializers.STRING);

    @Override
    public EntityDataAccessor<String> lookData() { return LOOK_DATA; }

    private static final EntityDataAccessor<Integer> ANIM = SynchedEntityData.defineId(Thornling.class, EntityDataSerializers.INT);
    /** Tell, bite and recovery in ticks; the rest of the bite interval is cooldown. */
    public static final int TELL = 6, STRIKE = 4, RECOVER = 6;
    public static final double REACH = 1.0, LEAP_MIN = 1.5;
    /** Ticks between hops while it moves. */
    public static final int HOP_EVERY = 8;

    /** The sheets' timings, for the renderer's rig. */
    public static final CaveGrazer.Timing TIMING = new CaveGrazer.Timing(TELL, STRIKE, RECOVER, 4, REACH, 0.4F, 0.7F);

    public final StrikeBrain brain = new StrikeBrain(new StrikeBrain.Timing() {
        public int tell() { return TELL; }
        public int strike() { return STRIKE; }
        public int recover() { return RECOVER; }
        public int cooldown() { return Math.max(0, Pets.of(Thornling.this).biteInterval() - TELL - STRIKE - RECOVER); }
        public double reach() { return REACH; }
        public float tellEnd() { return 0.4F; }
        public float strikeEnd() { return 0.7F; }
    });

    private int leapCooldown;
    /** For tests: bites landed and leaps made. */
    public int bites, leaps;
    private VerdureElements.Sources sources;

    public Thornling(EntityType<? extends Thornling> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 14.0).add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(LOOK_DATA, "");
        this.entityData.define(ANIM, 0);
    }

    /** The brain's state and its ticks, synced for the renderer: state * 1000 + ticks. */
    public int anim() { return entityData.get(ANIM); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ChaseGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    /** Paths to its prey; the brain does the biting. A melee goal, so Fundamentum adds none of its own. */
    static final class ChaseGoal extends MeleeAttackGoal {
        ChaseGoal(Thornling mob) { super(mob, 1.2, true); }

        @Override
        protected void checkAndPerformAttack(LivingEntity target, double distSqr) { }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float damageModifier, DamageSource source) {
        return false;
    }

    @Override
    public net.minecraft.world.damagesource.DamageSources damageSources() {
        return sources == null ? sources = new VerdureElements.Sources(this) : sources;
    }

    @Override
    protected void customServerAiStep() {
        net.minecraft.server.level.ServerLevel level = (net.minecraft.server.level.ServerLevel) level();
        super.customServerAiStep();
        if (leapCooldown > 0) leapCooldown--;
        LivingEntity t = getTarget();
        if (t != null && !t.isAlive()) t = null;
        boolean prey = t != null && hasLineOfSight(t);
        double gap = prey ? gap(t) : Double.MAX_VALUE;
        Pets.Pet pet = Pets.of(this);
        if (prey && onGround() && leapCooldown == 0 && gap >= LEAP_MIN && gap <= pet.leapRange() && brain.state() == StrikeBrain.State.WALK) {
            leap(t);
            leapCooldown = pet.leapCooldown();
        } else if (onGround() && tickCount % HOP_EVERY == 0 && getDeltaMovement().horizontalDistanceSqr() > 0.002 && !brain.rooted()) {
            setDeltaMovement(getDeltaMovement().add(0, 0.28, 0));       // it hops as it goes
        }
        switch (brain.tick(prey, gap)) {
            case TELL -> playSound(SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, 0.7F, 1.4F + (random.nextFloat() - 0.5F) * 0.2F);
            case STRIKE -> {
                if (prey && gap <= REACH + 0.5 && doHurtTarget(t)) {
                    bites++;
                    playSound(SoundEvents.SWEET_BERRY_BUSH_BREAK, 0.8F, 1.3F);
                }
            }
            default -> { }
        }
        if (brain.rooted() && onGround()) {
            getNavigation().stop();
            setDeltaMovement(getDeltaMovement().multiply(0, 1, 0));
            if (prey) getLookControl().setLookAt(t, 30F, 30F);
        }
        entityData.set(ANIM, brain.state().ordinal() * 1000 + Math.min(999, brain.ticksInState()));
    }

    /** A leap that lands it beside its prey. */
    private void leap(LivingEntity t) {
        Vec3 to = t.position().subtract(position());
        Vec3 flat = new Vec3(to.x, 0, to.z);
        double d = flat.length();
        if (d < 1.0E-4) return;
        Vec3 v = flat.normalize().scale(Math.min(1.1, 0.16 * d + 0.25));
        setDeltaMovement(v.x, 0.42, v.z);
        getLookControl().setLookAt(t, 30F, 30F);
        leaps++;
        playSound(SoundEvents.GOAT_LONG_JUMP, 0.6F, 1.6F);
    }

    private double gap(LivingEntity t) {
        return Math.max(0.0, distanceTo(t) - (getBbWidth() + t.getBbWidth()) * 0.5);
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag out) { super.addAdditionalSaveData(out); Looks.save(this, out); }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag in) { super.readAdditionalSaveData(in); Looks.load(this, in); }
}
