package com.floraferox;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.fundamentum.event.Events;
import com.fundamentum.event.FEvents;
import com.fundamentum.mount.Mounts;
import com.fundamentum.summon.Summons;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * 1.24: Flora Ferox's own side of Fundamentum's summons and mounts. One place answers "is this a pet" and "whose is it"
 * for tamed creatures, minions and summoned mounts alike, and the pet table ({@code data/<ns>/floraferox/pets/*.json},
 * keyed by the summon item) holds each summon's look and timings plus the whip that speeds it up.
 */
public final class Pets {
    private Pets() { }

    /** Persistent-data key naming the summon item a minion came from. */
    public static final String ITEM = "floraferox_pet_item";

    public record Pet(ResourceLocation item, String look, int whipTier, int whipSpeedTicks, int whipSpeedLevel,
                      int biteInterval, double leapRange, int leapCooldown) {
        static Pet read(JsonObject o) {
            return new Pet(ResourceLocation.parse(GsonHelper.getAsString(o, "item")), GsonHelper.getAsString(o, "look", "base"),
                    GsonHelper.getAsInt(o, "whip_tier", 1), GsonHelper.getAsInt(o, "whip_speed_ticks", 60),
                    GsonHelper.getAsInt(o, "whip_speed_level", 1), GsonHelper.getAsInt(o, "bite_interval", 20),
                    GsonHelper.getAsDouble(o, "leap_range", 4.0), GsonHelper.getAsInt(o, "leap_cooldown", 40));
        }
    }

    public static final DataTable<Pet> PETS = DataTables.register(FloraFerox.id("pets"), "floraferox/pets", Pet::read).keyField("item");

    private static final Pet DEFAULT = new Pet(FloraFerox.id("none"), "base", 1, 60, 1, 20, 4.0, 40);

    /** Hooks Fundamentum's summon event; called once from the mod constructor. */
    public static void init() {
        FEvents.listen(Events.SummonCreated.class, Pets::created);
    }

    static void created(Events.SummonCreated e) {
        if (e.stack() == null || e.stack().isEmpty()) return;
        ResourceLocation item = BuiltInRegistries.ITEM.getKey(e.stack().getItem());
        Pet pet = PETS.get(item);
        if (pet == null) return;
        LivingEntity s = e.summon();
        s.getPersistentData().putString(ITEM, item.toString());
        Looks.set(s, pet.look());                                // before it joins, so the join roll keeps it
    }

    /** The pet entry a minion was made from, or the defaults. */
    public static Pet of(Entity e) {
        String id = com.floraferox.Nbt.getStringOr(e.getPersistentData(), ITEM, "");
        Pet pet = id.isEmpty() ? null : PETS.get(ResourceLocation.tryParse(id));
        return pet == null ? DEFAULT : pet;
    }

    /** The pet entry for a summon item, or null. */
    public static @Nullable Pet of(ItemStack stack) {
        return stack.isEmpty() ? null : PETS.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    /** A Fundamentum minion or a summoned mount. */
    public static boolean isPet(Entity e) {
        return Summons.isMinion(e) || Mounts.isSummoned(e);
    }

    /** True when the player owns this creature: tamed, summoned as a minion, or ridden out as their mount. */
    public static boolean ownedBy(Entity e, Player player) {
        if (e instanceof OwnableEntity own && own.getOwner() == player) return true;
        if (Summons.isMinion(e)) return player.getUUID().toString().equals(com.floraferox.Nbt.getStringOr(e.getPersistentData(), "fundamentum:summon_owner", ""));
        return Mounts.isSummoned(e) && player.getUUID().equals(Mounts.ownerId(e));
    }

    /** A lash speeds up the player's minions whose pet entry names this whip tier or a lower one. */
    public static void lash(ServerPlayer player, int tier) {
        for (Mob m : Summons.minions(player)) {
            Pet pet = of(m);
            if (pet == DEFAULT || pet.whipTier() > tier) continue;
            m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, pet.whipSpeedTicks(), pet.whipSpeedLevel() - 1));
        }
    }
}
