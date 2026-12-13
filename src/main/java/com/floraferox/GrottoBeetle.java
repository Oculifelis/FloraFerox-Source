package com.floraferox;

import com.floraferox.VerdureRules.Wild;
import com.fundamentum.boss.Boss;
import com.fundamentum.boss.Bosses;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The three deep grotto bosses (docs/DESIGN.md section 18): Tuberhorn in the root cellar, Bloomback in the flower grotto
 * and Snaremaw in the carnivorous bog. Each fights with its Wild profile's brain; its bar, phases, arena and bag come from
 * Fundamentum (data/floraferox/fundamentum/bosses and boss_bags). It remembers the lair mound it woke from and marks it
 * cleared when it dies. In the phases its grotto_lairs entry names as enraged it moves and hits harder.
 */
public class GrottoBeetle extends WildMob {
    private static final Identifier ENRAGED = FloraFerox.id("grotto_enraged");

    /** The lair mound it woke from (null for a plain spawn). */
    private BlockPos mound;
    private boolean enraged;

    public GrottoBeetle(EntityType<? extends Monster> type, Level level, Wild profile) {
        super(type, level, profile);
    }

    /** Whether a Wild profile is one of the grotto bosses. */
    public static boolean is(Wild w) {
        return w == Wild.TUBERHORN || w == Wild.BLOOMBACK || w == Wild.SNAREMAW;
    }

    public BlockPos mound() { return mound; }

    public void setMound(BlockPos pos) { mound = pos == null ? null : pos.immutable(); }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        BossBarNames.refreshDataName(this);
        if (tickCount % 20 != 0) return;
        Boss boss = Bosses.get(this);
        GrottoData.Lair lair = GrottoData.lair(FloraFerox.id(profile.id));
        boolean now = boss != null && lair != null && lair.enraged().contains(boss.phase());
        if (now != enraged) enrage(now, lair);
    }

    private void enrage(boolean on, GrottoData.Lair lair) {
        enraged = on;
        AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED), attack = getAttribute(Attributes.ATTACK_DAMAGE);
        if (speed != null) speed.removeModifier(ENRAGED);
        if (attack != null) attack.removeModifier(ENRAGED);
        if (!on) return;
        if (speed != null && lair.speedBonus() != 0F)
            speed.addTransientModifier(new AttributeModifier(ENRAGED, lair.speedBonus(), AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        if (attack != null && lair.damageBonus() != 0F)
            attack.addTransientModifier(new AttributeModifier(ENRAGED, lair.damageBonus(), AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level && mound != null) LairMoundBlock.cleared(level, mound, this);
    }

    /** Taken away without dying (Peaceful, a command): its mound is ready again. */
    @Override
    public void remove(Entity.RemovalReason reason) {
        if (reason == Entity.RemovalReason.DISCARDED && mound != null && !isDeadOrDying() && level() instanceof ServerLevel level)
            LairMoundBlock.released(level, mound);
        super.remove(reason);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        if (mound != null) out.putLong("GrottoMound", mound.asLong());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        mound = in.getLong("GrottoMound").map(BlockPos::of).orElse(null);
    }
}
