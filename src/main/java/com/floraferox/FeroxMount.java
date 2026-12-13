package com.floraferox;

import com.fundamentum.mount.MountEntity;
import com.fundamentum.mount.Mounts;
import com.fundamentum.mount.RiderActions;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 1.24's mounts: nine plant beasts a player tames in the wild, bonds at the Bonding Stump and then calls from Fundamentum's
 * mount slot. One class for all nine; what each does comes from its mount entry (MountRules, {@code floraferox/mounts}):
 * the offering that lets a rider on, how long it bucks before it calms, its gore on the attack key and its ability on the
 * mount ability key (leap, burst, charge, shell, vine, stomp), and its passive swim or glide. Walking on water and
 * climbing are Fundamentum's own mount traits ({@code fundamentum/mounts}). A wild or tamed one is saved with the world; a
 * summoned one never is.
 */
public class FeroxMount extends MountEntity implements RiderActions, Looks.Wearer {
    /** 1.20.1: the look rides on the mount's synced data. */
    private static final EntityDataAccessor<String> LOOK_DATA = SynchedEntityData.defineId(FeroxMount.class, EntityDataSerializers.STRING);

    @Override
    public EntityDataAccessor<String> lookData() { return LOOK_DATA; }

    /** 1.20.1 seats riders by the riding offset: the kind's seat height. */
    @Override
    public double getPassengersRidingOffset() { return kind.seat; }

    /** 1.20.1 has no body slot for a mob: the barding sits in the chest slot. */
    public ItemStack getBodyArmorItem() { return getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST); }

    /** Each mount's id, hitbox and seat; its stats are data (Fundamentum's mount entry and MountRules). */
    public enum Kind {
        MIRE_SKATER("mire_skater", 1.8F, 2.4F, 2.0F),
        STILT_STRIDER("stilt_strider", 1.4F, 3.0F, 2.6F),
        VINEWYRM("vinewyrm", 1.6F, 1.8F, 1.5F),
        BOG_STUMP("bog_stump", 2.0F, 1.6F, 1.4F),
        THORN_BOAR("thorn_boar", 1.1F, 1.3F, 1.1F),
        ACORN_BEETLE("acorn_beetle", 1.3F, 1.6F, 1.4F),
        SEED_SPIDER("seed_spider", 1.8F, 1.4F, 1.2F),
        LESHY("leshy", 1.2F, 2.6F, 1.5F),
        MOSSBACK("mossback", 1.8F, 1.6F, 1.4F);

        public final String id;
        public final float width, height, seat;

        Kind(String id, float width, float height, float seat) {
            this.id = id;
            this.width = width;
            this.height = height;
            this.seat = seat;
        }
    }

    private static final EntityDataAccessor<Integer> ANIM = SynchedEntityData.defineId(FeroxMount.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SHELL = SynchedEntityData.defineId(FeroxMount.class, EntityDataSerializers.BOOLEAN);
    /** Tell, strike and recovery ticks of the gore, for the renderer's rig. */
    public static final int TELL = 3, STRIKE = 4, RECOVER = 5;
    public static final CaveGrazer.Timing TIMING = new CaveGrazer.Timing(TELL, STRIKE, RECOVER, 4, 1.5, 0.4F, 0.7F);

    public final Kind kind;
    private @Nullable UUID owner;
    private boolean fed;
    private int temper, goreTimer, goreCooldown, abilityCooldown, shellTicks, chargeTicks, burstTicks, regenTimer;
    private Vec3 burstPush = Vec3.ZERO;
    private boolean statsApplied;
    private boolean loadedHealth;
    private @Nullable Vec3 chargeSample;
    private final Set<Integer> chargeHit = new HashSet<>();
    /** For tests: gores landed, abilities used and riders thrown. */
    public int gores, abilities, bucks;

    public FeroxMount(EntityType<? extends FeroxMount> type, Level level, Kind kind) {
        super(type, level);
        this.kind = kind;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return MountEntity.createAttributes().add(Attributes.FOLLOW_RANGE, 16.0);
    }

    /** Wild ones spawn on lit solid ground (where is the biome modifiers' call). */
    public static boolean checkSpawn(EntityType<FeroxMount> type, net.minecraft.world.level.ServerLevelAccessor level,
                                     net.minecraft.world.entity.MobSpawnType reason, net.minecraft.core.BlockPos pos,
                                     net.minecraft.util.RandomSource random) {
        return checkMobSpawnRules(type, level, reason, pos, random) && level.getRawBrightness(pos, 0) > 8;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ANIM, 0);
        this.entityData.define(SHELL, false);
        this.entityData.define(LOOK_DATA, "");
    }

    /** The gore's state and its ticks for the renderer: state * 1000 + ticks (StrikeBrain's states). */
    public int anim() {
        return entityData.get(ANIM);
    }

    public boolean shelled() {
        return entityData.get(SHELL);
    }

    public MountRules.Mount rules() {
        return MountRules.of(this);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.4));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    /** Called as Fundamentum summons it from a bond: no wandering, and its look, health and stats from the bond. */
    void summonedFrom(ItemStack bond) {
        goalSelector.removeAllGoals(g -> true);
        MountRules.Bond b = MountRules.bond(bond);
        setCustomName(MountRules.mountName(bond, this));
        if (!b.look().isEmpty()) Looks.set(this, b.look());
        ItemStack barding = MountRules.bondBarding(bond);
        if (!barding.isEmpty()) wearBarding(barding);
        applyStats();
        if (b.health() > 0) {
            long elapsed = Math.max(0, level().getGameTime() - b.time());
            float regained = (float) elapsed / Math.max(1, rules().regenTicks());
            setHealth(Math.min(getMaxHealth(), b.health() + regained));
        }
    }

    /** The mount entry's armour and knockback resistance (Fundamentum's entry sets speed, jump, step and health). */
    void applyStats() {
        statsApplied = true;
        MountRules.Mount r = rules();
        set(Attributes.ARMOR, r.armor());
        set(Attributes.KNOCKBACK_RESISTANCE, r.knockbackResistance());
        if (!Mounts.isSummoned(this)) {                          // a wild one takes the bond's stats too, so taming feels the same
            set(Attributes.MOVEMENT_SPEED, r.wildSpeed());
            set(Attributes.MAX_HEALTH, r.wildHealth());
            set(Attributes.JUMP_STRENGTH, r.wildJump());
            if (getHealth() > getMaxHealth() || !loadedHealth && tickCount <= 1) setHealth(getMaxHealth());
        }
    }

    // ---- the barding ----------------------------------------------------------------------------------------------

    private static final UUID BARDING_ARMOR = UUID.fromString("5b1f6e2a-3c4d-4e8f-9a0b-7c6d5e4f3a21");

    /** Wears a barding in the body slot (empty takes it off). A summoned one never drops it: its bond keeps it. */
    public void wearBarding(ItemStack stack) {
        setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, stack);
        setDropChance(net.minecraft.world.entity.EquipmentSlot.CHEST, Mounts.isSummoned(this) ? 0.0F : 2.0F);
        applyBarding();
    }

    /** The barding's armour and toughness from its table entry, as a modifier that follows what is worn. */
    void applyBarding() {
        MountRules.Barding b = MountRules.barding(getBodyArmorItem());
        bardingWorn = getBodyArmorItem().getItem();
        for (var a : List.of(Attributes.ARMOR, Attributes.ARMOR_TOUGHNESS)) {
            AttributeInstance i = getAttribute(a);
            if (i == null) continue;
            i.removeModifier(BARDING_ARMOR);
            double v = b == null ? 0 : a == Attributes.ARMOR ? b.armor() : b.toughness();
            if (v > 0) i.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(BARDING_ARMOR, "floraferox barding", v,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION));
        }
    }

    private net.minecraft.world.item.Item bardingWorn = net.minecraft.world.item.Items.AIR;

    private void set(net.minecraft.world.entity.ai.attributes.Attribute a, double v) {
        AttributeInstance i = getAttribute(a);
        if (i != null && v >= 0) i.setBaseValue(v);
    }

    // ---- taming ---------------------------------------------------------------------------------------------------

    public boolean isTamed() {
        return owner != null;
    }

    public @Nullable UUID owner() {
        return owner;
    }

    public boolean fed() {
        return fed;
    }

    public int temper() {
        return temper;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (Mounts.isSummoned(this) || isVehicle() || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        if (owner != null && !owner.equals(player.getUUID())) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        MountRules.Mount r = rules();
        if (owner != null && held.isEmpty() && player.isSecondaryUseActive() && !getBodyArmorItem().isEmpty()) {
            MountGear.unequip(this, player);
            return InteractionResult.SUCCESS;
        }
        if (owner == null && !fed && r.offering() != null && held.is(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(r.offering()))) {
            if (!player.getAbilities().instabuild) held.shrink(1);
            fed = true;
            burst(ParticleTypes.HAPPY_VILLAGER, 8);
            playSound(SoundEvents.GENERIC_EAT, 0.8F, 1.0F);
            return InteractionResult.SUCCESS;
        }
        if ((fed || owner != null) && !player.isSecondaryUseActive()) {
            getNavigation().stop();
            player.startRiding(this);
            return InteractionResult.SUCCESS;
        }
        if (owner == null) {
            playSound(SoundEvents.HORSE_ANGRY, 0.8F, 1.3F);       // it won't let anyone on until offered its food
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    /** One tick of a rider breaking it in: it bucks now and then, less as its temper wears down, and calms at the end. */
    private void breakIn(Player rider) {
        MountRules.Mount r = rules();
        temper++;
        if (temper >= r.calmTicks()) {
            tame(rider);
            return;
        }
        if (tickCount % 20 == 0 && random.nextFloat() < r.buckChance() * (1.0F - (float) temper / r.calmTicks())) {
            ejectPassengers();
            rider.setDeltaMovement(rider.getDeltaMovement().add(0, 0.5, 0));
            rider.hurtMarked = true;
            playSound(SoundEvents.HORSE_ANGRY, 1.0F, 0.9F);
            bucks++;
        }
    }

    public void tame(Player player) {
        owner = player.getUUID();
        fed = false;
        setPersistenceRequired();
        burst(ParticleTypes.HEART, 7);
        playSound(SoundEvents.PLAYER_LEVELUP, 0.6F, 1.4F);
    }

    // ---- ticking --------------------------------------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;
        if (!statsApplied) applyStats();
        if (getBodyArmorItem().getItem() != bardingWorn) applyBarding();
        if (goreTimer > 0) goreTimer--;
        if (goreCooldown > 0) goreCooldown--;
        if (abilityCooldown > 0) abilityCooldown--;
        if (getControllingPassenger() instanceof Player rider && owner == null && !Mounts.isSummoned(this)) breakIn(rider);
        if (shellTicks > 0 && --shellTicks == 0) entityData.set(SHELL, false);
        if (chargeTicks > 0) charging();
        if (burstTicks > 0) {
            burstTicks--;
            setDeltaMovement(burstPush);
            hurtMarked = true;
        }
        MountRules.Mount r = rules();
        if (r.glides() && isVehicle() && !onGround() && !isInWater() && getDeltaMovement().y < -r.glideFall()) {
            Vec3 v = getDeltaMovement();
            setDeltaMovement(v.x, -r.glideFall(), v.z);
            resetFallDistance();
        }
        if (getHealth() < getMaxHealth() && ++regenTimer >= r.regenTicks()) {
            regenTimer = 0;
            heal(1.0F);
        }
        int state = goreTimer <= 0 ? 0 : goreTimer > STRIKE + RECOVER ? 1 : goreTimer > RECOVER ? 2 : 3;
        int ticks = state == 1 ? TELL + STRIKE + RECOVER - goreTimer : state == 2 ? STRIKE + RECOVER - goreTimer : RECOVER - goreTimer;
        entityData.set(ANIM, state * 1000 + Math.max(0, ticks));
    }

    @Override
    protected Vec3 getRiddenInput(Player controller, Vec3 selfInput) {
        if (shellTicks > 0 || chargeTicks > 0) return Vec3.ZERO;
        if (rules().swims() && isInWater()) {
            float pitch = controller.getXRot() * ((float) Math.PI / 180.0F);
            float forward = controller.zza;
            return new Vec3(controller.xxa * 0.5F, -Math.sin(pitch) * forward, Math.cos(pitch) * forward);
        }
        return super.getRiddenInput(controller, selfInput);
    }

    @Override
    public void travel(Vec3 input) {
        if (rules().swims() && isInWater() && isVehicle()) {
            moveRelative(getSpeed() * 0.6F, input);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.85));
        } else {
            super.travel(input);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, shellTicks > 0 ? amount * (float) rules().ability().power() : amount);
    }

    @Override
    public boolean shouldBeSaved() {
        return !Mounts.isSummoned(this);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag out) {
        super.addAdditionalSaveData(out);
        Looks.save(this, out);
        out.putString("Tamer", owner == null ? "" : owner.toString());
        out.putBoolean("Fed", fed);
        out.putInt("Temper", temper);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag in) {
        super.readAdditionalSaveData(in);
        loadedHealth = in.contains("Health");
        Looks.load(this, in);
        String o = NbtOr.stringOr(in, "Tamer", "");
        owner = o.isEmpty() ? null : UUID.fromString(o);
        fed = NbtOr.boolOr(in, "Fed", false);
        temper = NbtOr.intOr(in, "Temper", 0);
    }

    // ---- the rider's keys -----------------------------------------------------------------------------------------

    /** The attack key: a gore or bite at whatever is in front, of the mount's damage type (its look may change it). */
    @Override
    public void riderAttack(Player rider) {
        if (goreCooldown > 0 || !(level() instanceof ServerLevel level)) return;
        MountRules.Mount r = rules();
        goreCooldown = r.goreCooldown();
        goreTimer = TELL + STRIKE + RECOVER;
        Vec3 look = Vec3.directionFromRotation(0, getYRot());
        LivingEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r.goreReach()), e -> e != this && e != rider && e.isAlive())) {
            Vec3 to = e.position().subtract(position());
            Vec3 flat = new Vec3(to.x, 0, to.z);
            if (flat.lengthSqr() > 1.0E-4 && flat.normalize().dot(look) < 0.3) continue;
            double d = distanceToSqr(e);
            if (d < bestD) {
                bestD = d;
                best = e;
            }
        }
        playSound(SoundEvents.HOGLIN_ATTACK, 0.8F, 1.2F);
        if (best != null && best.hurt(goreSource(level, rider), (float) r.goreDamage())) gores++;
    }

    DamageSource goreSource(ServerLevel level, Player rider) {
        String type = rules().goreType(Looks.id(this));
        return VerdureDamage.source(level, net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE,
                new ResourceLocation(type)), this, rider);
    }

    /** The ability key: what it does is the mount entry's ability kind. */
    @Override
    public void riderAbility(Player rider, int heldTicks) {
        if (abilityCooldown > 0 || !(level() instanceof ServerLevel level)) return;
        MountRules.Ability a = rules().ability();
        boolean used = switch (a.kind()) {
            case "leap" -> leap(a, heldTicks);
            case "burst" -> burst(a, rider);
            case "charge" -> startCharge(a);
            case "shell" -> shell(a);
            case "vine" -> vine(level, a, rider);
            case "stomp" -> stomp(level, a, rider);
            default -> false;
        };
        if (used) {
            abilityCooldown = a.cooldown();
            abilities++;
        }
    }

    private boolean leap(MountRules.Ability a, int held) {
        if (!onGround()) return false;
        double charge = 0.5 + Math.min(1.0, held / 20.0) * 0.5;
        Vec3 look = Vec3.directionFromRotation(0, getYRot());
        setDeltaMovement(look.x * 0.4, a.power() * charge, look.z * 0.4);
        hurtMarked = true;
        playSound(SoundEvents.GOAT_LONG_JUMP, 1.0F, 0.8F);
        return true;
    }

    /** Server ticks a burst keeps pushing, so the rider's client gets it whatever order the packets land in. */
    private static final int BURST_TICKS = 4;

    /** A rush through water where the rider looks. */
    private boolean burst(MountRules.Ability a, Player rider) {
        if (!isInWater()) return false;
        burstPush = rider.getLookAngle().scale(a.power());
        burstTicks = BURST_TICKS;
        setDeltaMovement(burstPush);
        hurtMarked = true;
        burst(ParticleTypes.BUBBLE, 16);
        playSound(SoundEvents.DOLPHIN_JUMP, 1.0F, 0.7F);
        return true;
    }

    private boolean startCharge(MountRules.Ability a) {
        if (!onGround()) return false;
        chargeTicks = Math.max(1, a.duration());
        chargeSample = null;
        chargeHit.clear();
        playSound(SoundEvents.HOGLIN_ANGRY, 1.0F, 1.0F);
        return true;
    }

    /** Each charge tick: on along its facing (power blocks a tick), goring all it runs into once, harder the faster. */
    private void charging() {
        chargeTicks--;
        MountRules.Ability a = rules().ability();
        Vec3 look = Vec3.directionFromRotation(0, getYRot());
        Vec3 current = position();
        // Charge damage uses the movement that actually happened since the previous push.
        double speed = chargeSample == null ? 0 : current.subtract(chargeSample).dot(look);
        chargeSample = current;
        setDeltaMovement(look.x * a.power(), getDeltaMovement().y, look.z * a.power());
        hurtMarked = true;
        if (!(level() instanceof ServerLevel level)) return;
        Player rider = getControllingPassenger() instanceof Player p ? p : null;
        double fraction = Math.min(1.0, Math.max(0.0, speed / Math.max(0.01, a.power())));
        float dmg = (float) (a.damage() + (a.damageMax() - a.damage()) * fraction);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.4), e -> e != this && e != rider && e.isAlive())) {
            if (!chargeHit.add(e.getId())) continue;
            if (rider != null && e.hurt(goreSource(level, rider), dmg)) gores++;
            e.knockback(1.0, -look.x, -look.z);
        }
        if (horizontalCollision) chargeTicks = 0;
    }

    private boolean shell(MountRules.Ability a) {
        shellTicks = Math.max(1, a.duration());
        entityData.set(SHELL, true);
        setDeltaMovement(0, getDeltaMovement().y, 0);
        playSound(SoundEvents.ARMOR_EQUIP_TURTLE, 1.0F, 0.8F);
        return true;
    }

    /** A vine shot where the rider looks: a creature it hits is pulled in, a block it hits pulls the mount over. */
    private boolean vine(ServerLevel level, MountRules.Ability a, Player rider) {
        Vec3 eye = rider.getEyePosition();
        Vec3 end = eye.add(rider.getLookAngle().scale(a.radius()));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, rider));
        Vec3 reach = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
        AABB box = new AABB(eye, reach).inflate(1.0);
        var hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(level, rider, eye, reach, box,
                e -> e instanceof LivingEntity && e != this && e != rider && e.isAlive(), 0.3F);
        playSound(SoundEvents.VINE_PLACE, 1.0F, 0.8F);
        if (hit != null) {
            Entity e = hit.getEntity();
            Vec3 pull = position().subtract(e.position()).normalize().scale(a.power());
            e.setDeltaMovement(pull.x, Math.max(0.3, pull.y + 0.3), pull.z);
            e.hurtMarked = true;
            return true;
        }
        if (block.getType() == HitResult.Type.BLOCK) {
            Vec3 pull = block.getLocation().subtract(position()).normalize().scale(a.power());
            setDeltaMovement(pull.x, Math.max(0.4, pull.y + 0.4), pull.z);
            hurtMarked = true;
            resetFallDistance();
            return true;
        }
        return false;
    }

    /** It rears and stomps: damage to all round it (not its rider) and a slow. */
    private boolean stomp(ServerLevel level, MountRules.Ability a, Player rider) {
        if (!onGround()) return false;
        goreTimer = TELL + STRIKE + RECOVER;
        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(a.radius()),
                e -> e != this && e != rider && e.isAlive() && e.distanceTo(this) <= a.radius() + getBbWidth() / 2);
        for (LivingEntity e : near) {
            if (e.hurt(goreSource(level, rider), (float) a.damage())) gores++;
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, a.duration(), 0));
        }
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
        playSound(SoundEvents.RAVAGER_STEP, 1.4F, 0.7F);
        return true;
    }

    private void burst(net.minecraft.core.particles.SimpleParticleType p, int n) {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(p, getX(), getY() + getBbHeight() * 0.7, getZ(), n, getBbWidth() / 2, getBbHeight() / 3, getBbWidth() / 2, 0.05);
        }
    }
}
