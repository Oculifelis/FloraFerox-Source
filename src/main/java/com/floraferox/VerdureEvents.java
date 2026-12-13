package com.floraferox;

import com.floraferox.VerdureRules.Ferox;
import com.floraferox.VerdureRules.Kind;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.level.BlockEvent;

/**
 * Game-bus wiring for the Flora Ferox mobs (docs/DESIGN.md, sections 3 and 7): picking a grown herb wakes its
 * family's monster ("similar to fishing during a blood moon"), and (1.3) its burning and frozen strains wake one of the
 * family's new hunters (section 8); picking a flower that looks like one of the herbs now and then does too (1.0's
 * stand-in, kept as a rare fallback).
 */
@EventBusSubscriber(modid = FloraFerox.MODID)
public final class VerdureEvents {
    private VerdureEvents() { }

    /** The family whose herb the flower looks like, or null. */
    public static Kind family(BlockState state) {
        Block b = state.getBlock();
        if (b == Blocks.SUNFLOWER) return Kind.DUSK_SPRIG;                                   // the Duskpetal: a gold-ringed sun
        if (b == Blocks.ROSE_BUSH || b == Blocks.POPPY || b == Blocks.PEONY || b == Blocks.PINK_TULIP) return Kind.PULSE_GNAT;
        if (b == Blocks.BLUE_ORCHID || b == Blocks.CORNFLOWER) return Kind.MOON_TICK;          // the Moonwisp: a blue bud
        if (b == Blocks.LILY_PAD || b == Blocks.MOSS_CARPET || b == Blocks.MANGROVE_PROPAGULE) return Kind.MIRE_GHAST;
        return null;
    }

    public static EntityType<? extends Mob> type(Kind kind) {
        return switch (kind) {
            case PULSE_GNAT -> VerdureEntities.PULSE_GNAT.get();
            case MIRE_GHAST -> VerdureEntities.MIRE_GHAST.get();
            case DUSK_SPRIG -> VerdureEntities.DUSK_SPRIG.get();
            case MOON_TICK -> VerdureEntities.MOON_TICK.get();
        };
    }

    /**
     * 1.26, the common config: creatures whose group is off get no new spawns (natural, chunk generation, spawners, eggs),
     * and natural spawns skip the optional biome mods' biomes while those modules are off.
     */
    @SubscribeEvent
    public static void finalizeSpawn(net.minecraftforge.event.entity.living.MobSpawnEvent.FinalizeSpawn e) {
        if (!VerdureConfig.entityOn(e.getEntity().getType())) {
            e.setSpawnCancelled(true);
            return;
        }
        net.minecraft.world.entity.MobSpawnType why = e.getSpawnType();
        if ((why == net.minecraft.world.entity.MobSpawnType.NATURAL || why == net.minecraft.world.entity.MobSpawnType.CHUNK_GENERATION)
                && FloraFerox.MODID.equals(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getEntity().getType()).getNamespace())) {
            var biome = e.getLevel().getBiome(BlockPos.containing(e.getX(), e.getY(), e.getZ())).unwrapKey();
            if (biome.isPresent() && !VerdureConfig.biomeOn(biome.get().location().getNamespace())) e.setSpawnCancelled(true);
        }
    }

    /**
     * The catch-all for the same rule: summons, herbs and code that adds a creature without a spawn check. Creatures
     * loaded from a saved world are left alone, so switching a group off never deletes anything.
     */
    @SubscribeEvent
    public static void joinLevel(net.minecraftforge.event.entity.EntityJoinLevelEvent e) {
        if (!e.loadedFromDisk() && !e.getLevel().isClientSide() && !VerdureConfig.entityOn(e.getEntity().getType())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void harvest(BlockEvent.BreakEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level) || e.getPlayer().isSpectator() || !VerdureConfig.on("features.flower_ambush")) return;
        if (e.getState().getBlock() instanceof HerbCropBlock crop) {
            if (crop.isMaxAge(e.getState()) && level.getRandom().nextInt(VerdureRules.CROP_WAKE_ONE_IN) == 0) wake(level, e.getPos(), crop.herb);
            return;
        }
        Kind kind = family(e.getState());
        if (kind == null || level.getRandom().nextInt(VerdureRules.HARVEST_ONE_IN) != 0) return;
        wake(level, e.getPos(), kind);
    }

    /** The family's monster rises where the flower was. */
    public static Mob wake(ServerLevel level, BlockPos pos, Kind kind) {
        return rise(level, pos, type(kind), kind == Kind.PULSE_GNAT ? 0.5 : 0.0);
    }

    /** A grown herb's monster: the first strain's is its family's first; the later strains' one of the family's six. */
    public static Mob wake(ServerLevel level, BlockPos pos, Herb herb) {
        Mob mob;
        if (herb.tier == 1) mob = wake(level, pos, herb.kind);
        else {
            List<Ferox> hunters = Arrays.stream(Ferox.values()).filter(f -> f.kind == herb.kind).toList();
            Ferox f = hunters.get(level.getRandom().nextInt(hunters.size()));
            mob = rise(level, pos, VerdureEntities.ferox(f), f == Ferox.LANTERN_LEECH ? 0.5 : 0.0);
        }
        // the strain sets its look (docs/DESIGN.md, section 12 rule 1)
        if (mob != null) Looks.set(mob, Looks.grown(Looks.mob(mob), herb, level, pos, level.getRandom()));
        return mob;
    }

    private static Mob rise(ServerLevel level, BlockPos pos, EntityType<? extends Mob> type, double up) {
        Mob mob = type.create(level);
        if (mob == null) return null;
        mob.moveTo(pos.getX() + 0.5, pos.getY() + up, pos.getZ() + 0.5, level.getRandom().nextFloat() * 360F, 0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
        level.addFreshEntity(mob);
        return mob;
    }
}
