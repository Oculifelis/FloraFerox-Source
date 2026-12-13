package com.floraferox;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.fundamentum.event.Events;
import com.fundamentum.event.FEvents;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * 1.24's mount tables and the bond. {@code data/<ns>/floraferox/mounts/*.json} (keyed by entity) holds what each mount
 * does: its taming offering and temper, its gore, its ability and passives, the wild stats and its armour.
 * {@code floraferox/mount_rituals/*.json} (keyed by entity) holds what the Bonding Stump takes to turn a tamed one into its
 * bond: a saddle (held), a grown item and a third item. The bond, worn in Fundamentum's mount slot, keeps the mount's
 * look and health; the health grows back slowly while it is put away.
 */
public final class MountRules {
    private MountRules() { }

    private static final String HP = "floraferox_mount_hp", TIME = "floraferox_mount_time", LOOK = "floraferox_mount_look",
            BARDING = "floraferox_mount_barding";
    private static final String MOUNT_NAME = "ferox_mount_name";
    public static final double STUMP_RANGE = 8.0;
    /** The three tier saddles: the only saddles the Bonding Stump takes. */
    public static final TagKey<Item> SADDLES = TagKey.create(Registries.ITEM, FloraFerox.id("mount_saddles"));

    public record Ability(String kind, double power, double damage, double damageMax, double radius, int cooldown, int duration) {
        static Ability read(@Nullable JsonObject o) {
            if (o == null) return new Ability("none", 0, 0, 0, 0, 0, 0);
            double dmg = GsonHelper.getAsDouble(o, "damage", 0.0);
            return new Ability(GsonHelper.getAsString(o, "kind", "none"), GsonHelper.getAsDouble(o, "power", 1.0), dmg,
                    GsonHelper.getAsDouble(o, "damage_max", dmg), GsonHelper.getAsDouble(o, "radius", 0.0),
                    GsonHelper.getAsInt(o, "cooldown", 40), GsonHelper.getAsInt(o, "duration", 0));
        }
    }

    public record Mount(ResourceLocation entity, @Nullable ResourceLocation offering, int calmTicks, float buckChance, double goreDamage,
                        double goreReach, int goreCooldown, String gore, Map<String, String> lookGore, Ability ability,
                        boolean swims, boolean glides, double glideFall, double armor, double knockbackResistance,
                        double wildSpeed, double wildHealth, double wildJump, int regenTicks) {
        static Mount read(JsonObject o) {
            Map<String, String> looks = new HashMap<>();
            JsonObject lg = GsonHelper.getAsJsonObject(o, "look_gore", new JsonObject());
            for (String k : lg.keySet()) looks.put(k, lg.get(k).getAsString());
            JsonObject g = GsonHelper.getAsJsonObject(o, "gore", new JsonObject());
            JsonObject w = GsonHelper.getAsJsonObject(o, "wild", new JsonObject());
            return new Mount(ResourceLocation.parse(GsonHelper.getAsString(o, "entity")),
                    o.has("offering") ? ResourceLocation.parse(GsonHelper.getAsString(o, "offering")) : null,
                    Math.max(1, GsonHelper.getAsInt(o, "calm_ticks", 300)), GsonHelper.getAsFloat(o, "buck_chance", 0.25F),
                    GsonHelper.getAsDouble(g, "damage", 4.0), GsonHelper.getAsDouble(g, "reach", 1.5), GsonHelper.getAsInt(g, "cooldown", 15),
                    GsonHelper.getAsString(g, "type", FloraFerox.MODID + ":mount_gore"), looks,
                    Ability.read(GsonHelper.getAsJsonObject(o, "ability", null)),
                    GsonHelper.getAsBoolean(o, "swims", false), GsonHelper.getAsBoolean(o, "glides", false),
                    GsonHelper.getAsDouble(o, "glide_fall", 0.12), GsonHelper.getAsDouble(o, "armor", 0.0),
                    GsonHelper.getAsDouble(o, "knockback_resistance", 0.0), GsonHelper.getAsDouble(w, "speed", 0.22),
                    GsonHelper.getAsDouble(w, "health", 20.0), GsonHelper.getAsDouble(w, "jump", 0.6),
                    Math.max(1, GsonHelper.getAsInt(o, "regen_ticks", 600)));
        }

        /** The gore's damage type id for a look (Leshy's ember and frost crowns burn and chill). */
        public String goreType(String look) {
            return lookGore.getOrDefault(look, gore);
        }
    }

    public record Ritual(ResourceLocation entity, ResourceLocation saddle, ResourceLocation grown, int grownCount, ResourceLocation third, int thirdCount,
                         ResourceLocation bond) {
        static Ritual read(JsonObject o) {
            JsonObject grown = GsonHelper.getAsJsonObject(o, "grown"), third = GsonHelper.getAsJsonObject(o, "third");
            return new Ritual(ResourceLocation.parse(GsonHelper.getAsString(o, "entity")), ResourceLocation.parse(GsonHelper.getAsString(o, "saddle")),
                    ResourceLocation.parse(GsonHelper.getAsString(grown, "item")), GsonHelper.getAsInt(grown, "count", 1),
                    ResourceLocation.parse(GsonHelper.getAsString(third, "item")), GsonHelper.getAsInt(third, "count", 1),
                    ResourceLocation.parse(GsonHelper.getAsString(o, "bond")));
        }
    }

    /** A bond's saved state: its mount's look, health (0: whole) and the game time it was put away. */
    public record Bond(String look, float health, long time) { }

    /** A barding's armour, toughness and the colour its overlay is drawn in ({@code floraferox/bardings}, keyed by item). */
    public record Barding(ResourceLocation item, double armor, double toughness, int tint) {
        static Barding read(JsonObject o) {
            String t = GsonHelper.getAsString(o, "tint", "#ffffff").replace("#", "");
            return new Barding(ResourceLocation.parse(GsonHelper.getAsString(o, "item")), GsonHelper.getAsDouble(o, "armor", 0.0),
                    GsonHelper.getAsDouble(o, "toughness", 0.0), Integer.parseInt(t, 16));
        }
    }

    public static final DataTable<Barding> BARDINGS = DataTables.register(FloraFerox.id("bardings"), "floraferox/bardings", Barding::read).keyField("item").synced();

    public static @Nullable Barding barding(ItemStack stack) {
        return stack.isEmpty() ? null : BARDINGS.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    /** The barding a bond keeps for its mount (empty: none). */
    public static ItemStack bondBarding(ItemStack bond) {
        ItemContainerContents contents = bond.get(DataComponents.CONTAINER);
        if (contents != null) return contents.copyOne();
        // Bonds created before 1.24.1 kept only the item ID.
        String id = bond.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getString(BARDING);
        ResourceLocation key = id.isEmpty() ? null : ResourceLocation.tryParse(id);
        return key == null || !BuiltInRegistries.ITEM.containsKey(key) ? ItemStack.EMPTY : new ItemStack(item(key));
    }

    public static void setBondBarding(ItemStack bond, ItemStack barding) {
        CustomData.update(DataComponents.CUSTOM_DATA, bond, t -> t.remove(BARDING));
        if (barding.isEmpty()) bond.remove(DataComponents.CONTAINER);
        else bond.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(java.util.List.of(barding.copyWithCount(1))));
    }

    public static final DataTable<Mount> MOUNTS = DataTables.register(FloraFerox.id("mounts"), "floraferox/mounts", Mount::read).keyField("entity").synced();
    public static final DataTable<Ritual> RITUALS = DataTables.register(FloraFerox.id("mount_rituals"), "floraferox/mount_rituals", Ritual::read).keyField("entity");

    private static final Mount DEFAULT = Mount.read(defaults());

    private static JsonObject defaults() {
        JsonObject o = new JsonObject();
        o.addProperty("entity", FloraFerox.MODID + ":none");
        return o;
    }

    public static Mount of(FeroxMount m) {
        Mount r = MOUNTS.get(BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()));
        return r == null ? DEFAULT : r;
    }

    public static @Nullable Ritual ritual(FeroxMount m) {
        return RITUALS.get(BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()));
    }

    public static void init() {
        FEvents.listen(Events.MountSummon.class, e -> {
            if (e.mount() instanceof FeroxMount m) m.summonedFrom(e.stack());
        });
        FEvents.listen(Events.MountDismiss.class, e -> {
            if (e.mount() instanceof FeroxMount m) {
                boolean died = "died".equals(e.reason()) || !m.isAlive();
                store(e.stack(), m.getData(Looks.LOOK.get()), died ? 0F : m.getHealth(), m.level().getGameTime());
                storeMountName(e.stack(), m);
                setBondBarding(e.stack(), m.getBodyArmorItem());
            }
        });
    }

    public static Bond bond(ItemStack stack) {
        CompoundTag t = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return new Bond(com.floraferox.Nbt.getStringOr(t, LOOK, ""), com.floraferox.Nbt.getFloatOr(t, HP, 0F), com.floraferox.Nbt.getLongOr(t, TIME, 0L));
    }

    /** Keeps a mount's look and health on its bond (health 0: it comes back whole). */
    public static void store(ItemStack stack, String look, float health, long time) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> {
            t.putString(LOOK, look == null ? "" : look);
            t.putFloat(HP, health);
            t.putLong(TIME, time);
        });
    }

    static @Nullable Component mountName(ItemStack stack, FeroxMount mount) {
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        var encoded = data.get(MOUNT_NAME);
        if (encoded == null) return null;
        var ops = RegistryOps.create(NbtOps.INSTANCE, mount.registryAccess());
        return ComponentSerialization.CODEC.parse(ops, encoded).result().orElse(null);
    }

    private static void storeMountName(ItemStack stack, FeroxMount mount) {
        Component name = mount.getCustomName();
        if (name == null) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove(MOUNT_NAME));
            return;
        }
        var ops = RegistryOps.create(NbtOps.INSTANCE, mount.registryAccess());
        ComponentSerialization.CODEC.encodeStart(ops, name).result().ifPresent(encoded ->
                CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put(MOUNT_NAME, encoded)));
    }

    private static Component name(ResourceLocation id) {
        return new ItemStack(item(id)).getHoverName();
    }

    private static Item item(ResourceLocation id) {
        return BuiltInRegistries.ITEM.get(id);
    }

    /**
     * The Bonding Stump: used with a saddle in hand, it takes a tamed mount of the player's standing near it whose ritual
     * names that saddle, with the ritual's grown and third items from the player's inventory, draws the mount in and gives
     * its bond. False (with a message saying what is missing) when nothing matches.
     */
    public static boolean bondAt(ServerLevel level, BlockPos pos, Player player, ItemStack held) {
        FeroxMount best = null;
        Ritual ritual = null;
        boolean free = player.getAbilities().instabuild;
        boolean payable = false;
        double bestDistance = Double.POSITIVE_INFINITY;
        for (FeroxMount m : level.getEntitiesOfClass(FeroxMount.class, new AABB(pos).inflate(STUMP_RANGE),
                m -> m.isAlive() && player.getUUID().equals(m.owner()) && !m.isVehicle())) {
            Ritual candidate = ritual(m);
            if (candidate == null) continue;
            boolean matchingSaddle = held.is(item(candidate.saddle()));
            boolean canPay = matchingSaddle && (free || hasIngredients(player, candidate));
            double distance = m.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            if (best == null || canPay && (!payable || distance < bestDistance)
                    || !payable && matchingSaddle && !held.is(item(ritual.saddle()))) {
                best = m;
                ritual = candidate;
                payable = canPay;
                bestDistance = distance;
            }
        }
        if (best == null) {
            player.displayClientMessage(Component.translatable("block.floraferox.bonding_stump.no_mount"), true);
            return false;
        }
        if (!payable) {
            player.displayClientMessage(Component.translatable("block.floraferox.bonding_stump.needs", best.getDisplayName(),
                    name(ritual.saddle()), ritual.grownCount(), name(ritual.grown()),
                    ritual.thirdCount(), name(ritual.third())), true);
            return false;
        }
        ItemStack bond = new ItemStack(item(ritual.bond()));
        store(bond, best.getData(Looks.LOOK.get()), 0F, level.getGameTime());
        storeMountName(bond, best);
        setBondBarding(bond, best.getBodyArmorItem());
        // Deliver the result before consuming the mount. Block-drop rules do not apply to a trade.
        if (player.getInventory().getFreeSlot() < 0 || !player.getInventory().add(bond)) {
            ItemEntity drop = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, bond);
            drop.setTarget(player.getUUID());
            drop.setDefaultPickUpDelay();
            if (!level.addFreshEntity(drop)) return false;
        }
        if (!free) {
            held.shrink(1);
            take(player, item(ritual.grown()), ritual.grownCount());
            take(player, item(ritual.third()), ritual.thirdCount());
        }
        best.wearBarding(ItemStack.EMPTY);                              // the bond keeps it now, so the discarded mount drops none
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, best.getX(), best.getY() + best.getBbHeight() / 2, best.getZ(), 24,
                best.getBbWidth() / 2, best.getBbHeight() / 2, best.getBbWidth() / 2, 0.1);
        level.sendParticles(ParticleTypes.COMPOSTER, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 16, 0.3, 0.2, 0.3, 0.05);
        best.discard();
        level.playSound(null, pos, SoundEvents.ROOTED_DIRT_PLACE, SoundSource.BLOCKS, 1.0F, 0.7F);
        return true;
    }

    private static boolean hasIngredients(Player player, Ritual ritual) {
        Item grown = item(ritual.grown());
        Item third = item(ritual.third());
        if (grown == third) return count(player, grown) >= (long) ritual.grownCount() + ritual.thirdCount();
        return count(player, grown) >= ritual.grownCount() && count(player, third) >= ritual.thirdCount();
    }

    private static int count(Player player, Item item) {
        int n = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(item)) n += s.getCount();
        }
        return n;
    }

    private static void take(Player player, Item item, int count) {
        for (int i = 0; i < player.getInventory().getContainerSize() && count > 0; i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (!s.is(item)) continue;
            int n = Math.min(count, s.getCount());
            s.shrink(n);
            count -= n;
        }
    }
}
