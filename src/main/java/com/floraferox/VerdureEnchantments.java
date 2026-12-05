package com.floraferox;

import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * 1.20.1: the seed guns' enchantments as classes (26.1 keeps them as data in data/floraferox/enchantment). Weights,
 * levels, costs and exclusive sets are the data's; Weedkiller's damage is added in {@link GunEnchants#damage}.
 */
@EventBusSubscriber(modid = FloraFerox.MODID)
public final class VerdureEnchantments {
    private VerdureEnchantments() { }

    public static final DeferredRegister<Enchantment> ENCHANTMENTS = DeferredRegister.create(Registries.ENCHANTMENT, FloraFerox.MODID);

    public static final TagKey<Item> SEED_GUNS = TagKey.create(Registries.ITEM, FloraFerox.id("seed_guns"));
    public static final EnchantmentCategory GUNS = EnchantmentCategory.create("FLORAFEROX_SEED_GUNS", item -> item instanceof VerdureWeapons.BloomGun);

    /** One gun enchantment: cost = base + perLevel * (level - 1), as the data's linear costs. */
    public static final class GunEnchantment extends Enchantment {
        private final String id;
        private final int max, minBase, minPer, maxBase, maxPer;
        private final Set<String> excludes;

        GunEnchantment(String id, int weight, int max, int minBase, int minPer, int maxBase, int maxPer, String... excludes) {
            super(weight >= 10 ? Rarity.COMMON : weight >= 5 ? Rarity.UNCOMMON : weight >= 2 ? Rarity.RARE : Rarity.VERY_RARE,
                    GUNS, new EquipmentSlot[] {EquipmentSlot.MAINHAND});
            this.id = id;
            this.max = max;
            this.minBase = minBase;
            this.minPer = minPer;
            this.maxBase = maxBase;
            this.maxPer = maxPer;
            this.excludes = Set.of(excludes);
        }

        @Override public int getMaxLevel() { return max; }
        @Override public int getMinCost(int level) { return minBase + minPer * (level - 1); }
        @Override public int getMaxCost(int level) { return maxBase + maxPer * (level - 1); }

        @Override
        public boolean canEnchant(ItemStack stack) {
            return stack.is(SEED_GUNS);
        }

        @Override
        public boolean canApplyAtEnchantingTable(ItemStack stack) {
            return stack.is(SEED_GUNS);
        }

        @Override
        protected boolean checkCompatibility(Enchantment other) {
            if (!super.checkCompatibility(other)) return false;
            return !(other instanceof GunEnchantment g) || !excludes.contains(g.id) && !g.excludes.contains(id);
        }
    }

    private static RegistryObject<Enchantment> gun(String id, int weight, int max, int minBase, int minPer, int maxBase, int maxPer, String... excludes) {
        return ENCHANTMENTS.register(id, () -> new GunEnchantment(id, weight, max, minBase, minPer, maxBase, maxPer, excludes));
    }

    public static final RegistryObject<Enchantment> HEARTSIGHT = gun("heartsight", 5, 1, 10, 0, 60, 0);
    public static final RegistryObject<Enchantment> SEED_HOPPER = gun("seed_hopper", 5, 1, 12, 0, 62, 0);
    public static final RegistryObject<Enchantment> WEEDKILLER = gun("weedkiller", 5, 5, 5, 8, 55, 8);
    public static final RegistryObject<Enchantment> QUICKDRAW = gun("quickdraw", 5, 3, 12, 10, 62, 10, "bloom_shot");
    public static final RegistryObject<Enchantment> BLOOM_SHOT = gun("bloom_shot", 2, 1, 20, 0, 70, 0);
    public static final RegistryObject<Enchantment> HEARTMEND = gun("heartmend", 2, 1, 20, 0, 70, 0);
    public static final RegistryObject<Enchantment> INFINITY = gun("infinity", 1, 1, 20, 0, 70, 0,
            "seed_hopper", "weedkiller", "bloom_shot", "heartmend");

    /** Weedkiller on a melee blow with the gun in hand (26.1's damage effect counts every hit made with it). */
    @SubscribeEvent
    public static void melee(LivingHurtEvent e) {
        if (!(e.getSource().getDirectEntity() instanceof Player p) || e.getSource().getDirectEntity() != e.getSource().getEntity()) return;
        ItemStack held = p.getMainHandItem();
        if (!(held.getItem() instanceof VerdureWeapons.BloomGun)) return;
        e.setAmount(GunEnchants.damage(held, e.getEntity(), e.getAmount()));
    }
}
