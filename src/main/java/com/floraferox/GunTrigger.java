package com.floraferox;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * 1.10, the seed guns' trigger, as Quiverfall's guns: left click fires. The client reports the attack button going down
 * and up while a seed gun is in the main hand (client/GunHandling); the server fires on the press and again each time
 * the gun comes off cooldown while it is held, so holding fires no faster than clicking. 1.12: a sceptre's trigger is
 * the same left click (its cast; right click is its support, SceptreSupport), and each shot is told to the players
 * watching the shooter ({@link Shot}), so their third-person arm kicks too.
 */
@EventBusSubscriber(modid = FloraFerox.MODID)
public final class GunTrigger {
    private GunTrigger() { }

    /** The trigger went down or came back up. */
    public record Payload(boolean down) {
        static void write(Payload p, FriendlyByteBuf buf) {
            buf.writeBoolean(p.down);
        }

        static Payload read(FriendlyByteBuf buf) {
            return new Payload(buf.readBoolean());
        }
    }

    /** 1.12, server to the players watching: this player fired a seed gun (client/GunHandling kicks their arm). */
    public record Shot(int entity) {
        static void write(Shot s, FriendlyByteBuf buf) {
            buf.writeVarInt(s.entity);
        }

        static Shot read(FriendlyByteBuf buf) {
            return new Shot(buf.readVarInt());
        }
    }

    /** 1.20.1: the two messages ride a Forge channel (26.1: payloads). */
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(FloraFerox.id("gun"), () -> "1", "1"::equals, "1"::equals);

    public static void register() {
        CHANNEL.messageBuilder(Payload.class, 0, NetworkDirection.PLAY_TO_SERVER).encoder(Payload::write).decoder(Payload::read)
                .consumerMainThread((p, ctx) -> {
                    ServerPlayer player = ctx.get().getSender();
                    if (player != null) set(player, p.down());
                    ctx.get().setPacketHandled(true);
                }).add();
        CHANNEL.messageBuilder(Shot.class, 1, NetworkDirection.PLAY_TO_CLIENT).encoder(Shot::write).decoder(Shot::read)
                .consumerMainThread((s, ctx) -> {
                    com.floraferox.client.GunHandling.shotBy(s.entity());
                    ctx.get().setPacketHandled(true);
                }).add();
    }

    /** Client: tell the server the trigger went down or up. */
    public static void send(boolean down) {
        CHANNEL.sendToServer(new Payload(down));
    }

    /** Server: tell the players watching that this one fired. */
    public static void shot(Entity shooter) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> shooter), new Shot(shooter.getId()));
    }

    /** Players holding the trigger, and the hotbar slot they pulled it on. */
    private static final Map<UUID, Integer> HELD = new ConcurrentHashMap<>();

    /** Trigger down: fire now if the gun is ready; up: stop. */
    public static void set(ServerPlayer player, boolean down) {
        if (!down) {
            HELD.remove(player.getUUID());
            return;
        }
        ItemStack gun = player.getMainHandItem();
        if (!triggers(gun)) return;
        HELD.put(player.getUUID(), player.getInventory().selected);
        pull(player, gun, true);
    }

    /** A seed gun or (1.12) a sceptre: left click is its trigger. */
    public static boolean triggers(ItemStack stack) {
        return stack.getItem() instanceof VerdureWeapons.BloomGun || stack.getItem() instanceof VerdureWeapons.PetalStaff;
    }

    public static boolean held(ServerPlayer player) {
        return HELD.containsKey(player.getUUID());
    }

    /** Fires if ready. Held with no pellets left, only the press clicks empty, not every tick after. */
    private static void pull(ServerPlayer player, ItemStack gun, boolean press) {
        if (player.isSpectator() || player.getCooldowns().isOnCooldown(gun.getItem())) return;
        if (gun.getItem() instanceof VerdureWeapons.PetalStaff staff) {
            staff.cast(player.level(), player, InteractionHand.MAIN_HAND);
            return;
        }
        if (!press && VerdureWeapons.BloomGun.ammo(player).isEmpty() && !player.getAbilities().instabuild && !GunEnchants.has(gun, GunEnchants.INFINITY)) return;
        ((VerdureWeapons.BloomGun) gun.getItem()).shoot(player.level(), player, InteractionHand.MAIN_HAND);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer player)) return;
        Integer slot = HELD.get(player.getUUID());
        if (slot == null) return;
        ItemStack gun = player.getMainHandItem();
        // 1.20: switched slots, died, or the gun broke with the trigger down (a broken stack is air, and casting it to a
        // gun crashed the server tick)
        if (player.getInventory().selected != slot || !triggers(gun) || !player.isAlive()) {
            HELD.remove(player.getUUID());
            return;
        }
        pull(player, gun, false);
    }

    @SubscribeEvent
    public static void loggedOut(PlayerEvent.PlayerLoggedOutEvent e) {
        HELD.remove(e.getEntity().getUUID());
    }
}
