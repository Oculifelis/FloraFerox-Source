package com.floraferox;

import com.fundamentum.summon.Summons;
import com.fundamentum.whip.WhipTags;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * 1.25: the Rime Moth, the ice boss's summon. A frost moth that flies after its prey and stings with ice, slowing it; every
 * 12 seconds it also freezes whatever its owner's whip has marked. It takes no fall damage and does not freeze. Its sting rate
 * comes from its pet entry (Pets), its health, damage and speed from Fundamentum's summon entry.
 */
public class RimeMoth extends PathfinderMob implements Looks.Wearer {
    private static final EntityDataAccessor<String> LOOK_DATA = SynchedEntityData.defineId(RimeMoth.class, EntityDataSerializers.STRING);

    @Override
    public EntityDataAccessor<String> lookData() { return LOOK_DATA; }

    private static final EntityDataAccessor<Integer> ANIM = SynchedEntityData.defineId(RimeMoth.class, EntityDataSerializers.INT);
    public static final int TELL = 3, STRIKE = 4, RECOVER = 4;
    public static final double REACH = 1.2;
    /** Ticks of Slowness I a sting gives. */
    public static final int SLOW_TICKS = 60;
    /** Ticks between freezes of the whip-marked target, and how far the moth reaches for it. */
    public static final int FREEZE_EVERY = 240;
    public static final double FREEZE_RANGE = 16.0;

    /** The sheets' timings, for the renderer's rig. */
    public static final CaveGrazer.Timing TIMING = new CaveGrazer.Timing(TELL, STRIKE, RECOVER, 4, REACH, 0.4F, 0.7F);

    public final StrikeBrain brain = new StrikeBrain(new StrikeBrain.Timing() {
        public int tell() { return TELL; }
        public int strike() { return STRIKE; }
        public int recover() { return RECOVER; }
        public int cooldown() { return Math.max(0, Pets.of(RimeMoth.this).biteInterval() - TELL - STRIKE - RECOVER); }
        public double reach() { return REACH; }
        public float tellEnd() { return 0.4F; }
        public float strikeEnd() { return 0.7F; }
    });

    /** For tests: stings landed, marked targets frozen. */
    public int stings, freezes;
    private int freezeClock;
    private VerdureElements.Sources sources;

    public RimeMoth(EntityType<? extends RimeMoth> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 16.0).add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.MOVEMENT_SPEED, 0.35).add(Attributes.FLYING_SPEED, 0.6).add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(LOOK_DATA, "");
        entityData.define(ANIM, 0);
    }

    /** The brain's state and its ticks, synced for the renderer: state * 1000 + ticks. */
    public int anim() { return entityData.get(ANIM); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new ChaseGoal(this));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    /** Flies to its prey; the brain does the stinging. A melee goal, so Fundamentum adds none of its own. */
    static final class ChaseGoal extends MeleeAttackGoal {
        ChaseGoal(RimeMoth mob) { super(mob, 1.2, true); }

        @Override
        protected void checkAndPerformAttack(LivingEntity target, double distance) { }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float damageModifier, DamageSource source) {
        return false;
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public net.minecraft.world.damagesource.DamageSources damageSources() {
        return sources == null ? sources = new VerdureElements.Sources(this) : sources;
    }

    /** For tests: an owner that is not on the player list. */
    ServerPlayer testOwner;

    /** The player this moth was summoned by, if it is a minion and they are online. */
    private ServerPlayer owner() {
        return testOwner != null ? testOwner : Summons.owner(this);
    }

    /** Freezes a target solid, as powder snow would. */
    public static void freeze(LivingEntity target) {
        target.setTicksFrozen(Math.max(target.getTicksFrozen(), target.getTicksRequiredToFreeze() + 60));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        LivingEntity t = getTarget();
        if (t != null && !t.isAlive()) t = null;
        boolean prey = t != null && hasLineOfSight(t);
        double gap = prey ? Math.max(0.0, distanceTo(t) - (getBbWidth() + t.getBbWidth()) * 0.5) : Double.MAX_VALUE;
        switch (brain.tick(prey, gap)) {
            case TELL -> playSound(SoundEvents.PHANTOM_FLAP, 0.3F, 1.8F + (random.nextFloat() - 0.5F) * 0.2F);
            case STRIKE -> {
                if (prey && gap <= REACH + 0.5 && doHurtTarget(t)) {
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW_TICKS, 0), this);
                    stings++;
                    playSound(SoundEvents.GLASS_HIT, 0.4F, 1.6F);
                }
            }
            default -> { }
        }
        if (++freezeClock >= FREEZE_EVERY) {
            ServerPlayer owner = owner();
            LivingEntity marked = owner == null ? null : WhipTags.focus(owner);
            if (marked != null && marked.isAlive() && marked.distanceToSqr(this) <= FREEZE_RANGE * FREEZE_RANGE) {
                freeze(marked);
                freezes++;
                freezeClock = 0;
                playSound(SoundEvents.POWDER_SNOW_PLACE, 0.6F, 1.4F);
            } else {
                freezeClock = FREEZE_EVERY;                          // ready, waiting for a mark in reach
            }
        }
        if (prey && brain.rooted()) getLookControl().setLookAt(t, 30F, 30F);
        entityData.set(ANIM, brain.state().ordinal() * 1000 + Math.min(999, brain.ticksInState()));
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag out) { super.addAdditionalSaveData(out); Looks.save(this, out); }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag in) { super.readAdditionalSaveData(in); Looks.load(this, in); }
}
