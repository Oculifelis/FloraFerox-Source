package com.floraferox.mixin;

import com.floraferox.VerdureVillagers;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** A Weedwarden offers her trade set's amount of each level's trades (1.21.1 villagers always take 2). */
@Mixin(Villager.class)
public abstract class VillagerMixin {
    @ModifyArg(method = "updateTrades", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/npc/Villager;addOffersFromItemListings(Lnet/minecraft/world/item/trading/MerchantOffers;[Lnet/minecraft/world/entity/npc/VillagerTrades$ItemListing;I)V"),
            index = 2)
    private int floraferox$amount(int amount) {
        Villager self = (Villager) (Object) this;
        return self.getVillagerData().getProfession() == VerdureVillagers.WEEDWARDEN.get() ? VerdureVillagers.amount(self.getVillagerData().getLevel()) : amount;
    }
}
