package com.floraferox;

import com.fundamentum.mount.Mounts;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 1.24's mount gear. A barding (listed in {@code floraferox/bardings}) is worn in a mount's body slot: used on a tamed mount
 * of one's own, or used while riding one, it goes on and hands back the one it wore. A bond keeps its summoned mount's
 * barding: a barding right-clicked onto the bond in an inventory goes on it, and an empty right-click takes it off.
 */
public final class MountGear {
    private MountGear() { }

    /** Puts {@code held} (one of it) on the mount and gives the player back what it wore. */
    static void equip(FeroxMount mount, Player player, ItemStack held) {
        ItemStack old = mount.getBodyArmorItem().copy();
        mount.wearBarding(held.split(1));
        if (!old.isEmpty() && !player.getInventory().add(old)) player.drop(old, false);
        mount.level().playSound(null, mount.blockPosition(), SoundEvents.HORSE_ARMOR, SoundSource.NEUTRAL, 0.8F, 1.1F);
    }

    /** Takes the barding off the mount into the player's hands. */
    static void unequip(FeroxMount mount, Player player) {
        ItemStack old = mount.getBodyArmorItem().copy();
        if (old.isEmpty()) return;
        mount.wearBarding(ItemStack.EMPTY);
        if (!player.getInventory().add(old)) player.drop(old, false);
        mount.level().playSound(null, mount.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.NEUTRAL, 0.8F, 0.9F);
    }

    public static class BardingItem extends Item {
        public BardingItem(Properties p) {
            super(p);
        }

        /** Used while riding a mount: it goes on the mount being ridden. */
        @Override
        public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack held = player.getItemInHand(hand);
            if (!(player.getVehicle() instanceof FeroxMount mount) || MountRules.barding(held) == null)
                return net.minecraft.world.InteractionResultHolder.pass(held);
            if (!level.isClientSide()) equip(mount, player, held);
            return net.minecraft.world.InteractionResultHolder.sidedSuccess(held, level.isClientSide());
        }

        /** Used on a tamed mount of the player's own that is not summoned. */
        @Override
        public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
            if (!(target instanceof FeroxMount mount) || !player.getUUID().equals(mount.owner()) || Mounts.isSummoned(mount)
                    || MountRules.barding(stack) == null) return InteractionResult.PASS;
            if (!player.level().isClientSide()) equip(mount, player, stack);
            return InteractionResult.SUCCESS;
        }
    }

    public static class BondItem extends Item {
        public BondItem(Properties p) {
            super(p);
        }

        @Override
        public boolean overrideOtherStackedOnMe(ItemStack self, ItemStack other, Slot slot, ClickAction action, Player player,
                                                SlotAccess access) {
            if (action != ClickAction.SECONDARY || !slot.allowModification(player)) return false;
            ItemStack worn = MountRules.bondBarding(self);
            if (other.isEmpty()) {
                if (worn.isEmpty()) return false;
                MountRules.setBondBarding(self, ItemStack.EMPTY);
                access.set(worn);
            } else {
                if (MountRules.barding(other) == null || !worn.isEmpty() && other.getCount() > 1) return false;
                MountRules.setBondBarding(self, other.split(1));
                if (!worn.isEmpty()) access.set(worn);
            }
            player.playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.8F, 1.0F);
            return true;
        }
    }
}
