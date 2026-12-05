package com.floraferox.client;

import com.floraferox.FloraFerox;
import com.floraferox.GunEnchants;
import com.floraferox.GunTrigger;
import com.floraferox.VerdureItems;
import com.floraferox.VerdureWeapons;
import com.fundamentum.pose.FirstPersonHands;
import com.fundamentum.pose.PosePlayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

/**
 * 1.10, the seed guns handle like Quiverfall's guns (Oculifelis): left click is the trigger (GunTrigger) and never
 * swings or breaks blocks; the gun is held up and aimed (the Pulse Pistol as a bow, the two big guns in both hands as a
 * crossbow); a pellet counter sits beside the hotbar; and every shot kicks the camera up a little and lets it settle,
 * never moving where the player aims.
 *
 * <p>1.11 (Oculifelis, 2026-11-04: "not held right in first person", "should be one handed", "shooting animations like
 * UR guns have kinda"): every seed gun is held as a pistol, one arm up along the look in third person (GunAnim.pistol());
 * in first person the player's own fist closes on its grip (Fundamentum's FirstPersonHands), it no longer dips each shot
 * (the durability change made vanilla re-equip it), it is raised once when taken in hand, and each shot kicks gun and
 * arm together (GunAnim, from gun_anim JSON).
 */
@EventBusSubscriber(modid = FloraFerox.MODID, value = Dist.CLIENT)
public final class GunHandling {
    private GunHandling() { }

    /** Camera kick per tier, in degrees; a Bloom Shot kicks harder. */
    static final float[] KICK = {0F, 1.4F, 2.0F, 1.1F};

    private static boolean down;
    /**
     * The gun the trigger was pulled on, by item and hotbar slot. 1.20: never by stack identity, since every shot's
     * durability change makes the server send a new stack, which used to read as a swap and re-press the trigger.
     */
    private static @Nullable Item pulledItem;
    private static int pulledSlot = -1;
    private static float lastCooldown;
    private static float kick;
    /** The client's own clock (ticks), when the last shot's kick and the last draw started, and what was drawn. */
    private static long clock;
    private static float shotAt = -1000F, drawAt = -1000F;
    private static @Nullable Item drawItem;
    private static int drawSlot = -1;
    /** Ticks to raise a gun taken in hand. */
    static final float DRAW_TICKS = 5F;

    static boolean holdingGun(@Nullable Player p) {
        return p != null && p.getMainHandItem().getItem() instanceof VerdureWeapons.BloomGun;
    }

    /** A seed gun or (1.12) a sceptre in the main hand: left click is its trigger. */
    static boolean holdingTrigger(@Nullable Player p) {
        return p != null && GunTrigger.triggers(p.getMainHandItem());
    }

    /** 1.12: other players' last shots on this client's clock, by entity id (GunTrigger.Shot). */
    private static final java.util.Map<Integer, Float> OTHERS = new java.util.concurrent.ConcurrentHashMap<>();

    /** The server says this player fired a seed gun. */
    public static void shotBy(int entity) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getId() == entity) return;      // our own shots are timed by the cooldown
        OTHERS.put(entity, (float) clock);
        if (OTHERS.size() > 64) OTHERS.entrySet().removeIf(en -> clock - en.getValue() > 40F);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        clock++;
        if (p != null) {
            Item held = p.getMainHandItem().getItem();
            int slot = p.getInventory().selected;
            if (held != drawItem || slot != drawSlot) {
                drawItem = held;
                drawSlot = slot;
                drawAt = clock;
            }
        }
        boolean want = mc.screen == null && p != null && p.isAlive() && !p.isSpectator() && holdingTrigger(p) && mc.options.keyAttack.isDown();
        if (want && down && (p.getMainHandItem().getItem() != pulledItem || p.getInventory().selected != pulledSlot)) send(false);    // swapped guns while firing: let go first
        if (want != down) send(want);
        // a shot starts the gun's cooldown: that is when the camera kicks
        if (holdingGun(p) && mc.level != null) {
            ItemStack gun = p.getMainHandItem();
            float cd = p.getCooldowns().getCooldownPercent(gun.getItem(), 0F);
            if (cd > lastCooldown + 0.3F) {
                int tier = ((VerdureWeapons.BloomGun) gun.getItem()).tier();
                kick = KICK[tier] * (GunEnchants.has(gun, GunEnchants.BLOOM_SHOT) ? 1.4F : 1F);
                shotAt = clock;
            }
            lastCooldown = cd;
        } else {
            lastCooldown = 0F;
        }
    }

    private static void send(boolean value) {
        Minecraft mc = Minecraft.getInstance();
        down = value;
        pulledItem = value && mc.player != null ? mc.player.getMainHandItem().getItem() : null;
        pulledSlot = value && mc.player != null ? mc.player.getInventory().selected : -1;
        if (mc.getConnection() != null) GunTrigger.send(value);
    }

    /** Left click with a seed gun or sceptre is the trigger, so the vanilla attack (and block breaking) is cancelled. */
    @SubscribeEvent
    public static void click(InputEvent.InteractionKeyMappingTriggered e) {
        if (e.isAttack() && e.getHand() == InteractionHand.MAIN_HAND && holdingTrigger(Minecraft.getInstance().player)) {
            e.setCanceled(true);
            e.setSwingHand(false);
        }
    }

    /**
     * Recoil: the camera kicks up and settles back over about half a second. 1.20: timed on the client's own clock, not
     * the level's game time, which the server's time sync can step back or forward mid-kick (a jolt or a lost kick).
     */
    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !holdingGun(mc.player)) return;
        float t = sinceShot((float) e.getPartialTick());
        if (t >= 0F && t <= 12F) e.setPitch(e.getPitch() - kick * (float) Math.exp(-t * 0.35F) * Math.min(1F, t * 2F + 0.3F));
    }

    /** Ticks since the local player's last shot, smooth between ticks. */
    static float sinceShot(float pt) {
        return clock + pt - shotAt;
    }

    static @Nullable GunAnim anim(ItemStack stack) {
        return stack.getItem() instanceof VerdureWeapons.BloomGun ? GunAnim.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()) : null;
    }

    /**
     * Where a seed gun sits in first person: vanilla's held-item spot, raised over DRAW_TICKS when taken in hand (never
     * dipped by the re-equip a shot's durability change sets off), with the shot's kick on the hand.
     */
    static void place(PoseStack pose, HumanoidArm arm, ItemStack stack, float pt) {
        int inv = arm == HumanoidArm.RIGHT ? 1 : -1;
        float e = Mth.clamp((clock + pt - drawAt) / DRAW_TICKS, 0F, 1F);
        float low = (1F - e) * (1F - e);
        pose.translate(inv * 0.56F, -0.52F - 0.6F * low, -0.72F);
        GunAnim a = anim(stack);
        if (a != null) a.applyHandKick(pose, sinceShot(pt), inv < 0);
    }

    /** Fundamentum's first-person hands: the trigger hand's fist on the gun's grip, following its draw and kick. */
    static final FirstPersonHands.Frame FRAME = new FirstPersonHands.Frame() {
        @Override
        public boolean place(PoseStack pose, AbstractClientPlayer player, ItemStack stack, HumanoidArm arm, float pt, float equip) {
            if (anim(stack) == null) return false;
            GunHandling.place(pose, arm, stack, pt);
            return true;
        }

        @Override
        public boolean gripFrame(PoseStack pose, ItemStack stack, boolean leftHanded) {
            GunAnim a = anim(stack);
            if (a == null) return false;
            a.applyGripFrame(pose, leftHanded);
            return true;
        }

        @Override
        public PosePlayer.@Nullable FirstPerson firstPerson(ItemStack stack) {
            GunAnim a = anim(stack);
            return a == null ? null : new PosePlayer.FirstPerson("gun", null, new float[] {a.armPitch, a.armYaw, 0F}, null, false, 0F);
        }
    };

    /** The seed guns' hold; 1.20.1 has no client-extension event, BloomGun.initializeClient hands this out. */
    public static final IClientItemExtensions HELD = new IClientItemExtensions() {
        @Override
        public HumanoidModel.@Nullable ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
            return GunAnim.pistol();
        }

        @Override
        public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack, float pt, float equip, float swing) {
            GunHandling.place(pose, arm, stack, pt);
            return true;
        }
    };

    /**
     * The third-person arm's kick, or null: the local player's from its own shots, (1.12) everyone else's from
     * GunTrigger.Shot. 26.1 sets it on the render state; 1.20.1's arm pose asks for it with the entity.
     */
    static @Nullable Float armKick(LivingEntity entity) {
        Minecraft mc = Minecraft.getInstance();
        if (!(entity instanceof Player player)) return null;
        GunAnim a = anim(player.getMainHandItem());
        if (a == null) return null;
        float pt = mc.getPartialTick();
        float since;
        if (player == mc.player) {
            since = sinceShot(pt);
        } else {
            Float at = OTHERS.get(player.getId());
            if (at == null) return null;
            since = clock - at + pt;
        }
        return a.armRise * a.kickAmount(since);
    }

    /** The mod-bus half: the first-person frame, the gun_anim reload and the pellet counter. */
    @EventBusSubscriber(modid = FloraFerox.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        private ModBus() { }

        @SubscribeEvent
        public static void setup(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e) {
            e.enqueueWork(() -> {
                FirstPersonHands.registerFrame(FRAME);
                GunAnim.pistol();
            });
        }

        @SubscribeEvent
        public static void reload(net.minecraftforge.client.event.RegisterClientReloadListenersEvent e) {
            e.registerReloadListener(new ResourceManagerReloadListener() {
                @Override
                public void onResourceManagerReload(ResourceManager manager) {
                    GunAnim.reset();
                }
            });
        }

        @SubscribeEvent
        public static void layers(net.minecraftforge.client.event.RegisterGuiOverlaysEvent e) {
            e.registerAboveAll("seed_gun_hud", (gui, g, pt, w, h) -> GunHandling.hud(g));
        }
    }

    /** The pellets you carry, bottom right past the hotbar: the next pellet's icon and the count (∞ with Infinity). */
    static void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (p == null || mc.options.hideGui || !holdingGun(p)) return;
        ItemStack gun = p.getMainHandItem();
        ItemStack next = VerdureWeapons.BloomGun.ammo(p);
        boolean infinite = p.getAbilities().instabuild || GunEnchants.has(gun, GunEnchants.INFINITY);
        int count = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(VerdureItems.SEED_PELLET.get()) || s.is(VerdureItems.BURR_PELLET.get())) count += s.getCount();
        }
        int x = Math.min(g.guiWidth() / 2 + 91 + 30, g.guiWidth() - 52);
        int y = g.guiHeight() - 20;
        g.renderItem(next.isEmpty() ? new ItemStack(VerdureItems.SEED_PELLET.get()) : next, x, y - 2);
        String text = infinite ? "∞" : String.valueOf(count);
        g.drawString(mc.font, Component.literal(text), x + 18, y + 2, !infinite && count == 0 ? 0xFFFF5050 : 0xFFE8F0D0, true);
    }
}
