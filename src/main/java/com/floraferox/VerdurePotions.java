package com.floraferox;

import com.floraferox.VerdureRules.Kind;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.common.brewing.IBrewingRecipe;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

/**
 * The twelve brews (docs/DESIGN.md, section 7): an Awkward Potion and a herb give its family's drink at the herb's tier.
 * Terraria's buffs become each family's class effect (+10% of its class's damage a level, VerdureGear) with the vanilla
 * effects nearest the source's: Dusk Veil's mana regeneration is Night Vision; Pulse Fever's firing speed is Haste;
 * Moonsheen's extra minions are its owner's pets hitting harder; Mire Reek' defence and movement are Resistance and
 * Speed. The burning strains add Fire Resistance; the frozen ones a third perk each.
 */
@EventBusSubscriber(modid = FloraFerox.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class VerdurePotions {
    private VerdurePotions() { }

    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, FloraFerox.MODID);
    public static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION, FloraFerox.MODID);

    /** A class effect: no ticking of its own; VerdureGear reads its level when its holder (or its pets) deal damage. */
    public static final class ClassEffect extends MobEffect {
        public ClassEffect(MobEffectCategory category, int color) {
            super(category, color);
        }
    }

    public static final RegistryObject<MobEffect> DUSK_VEIL = EFFECTS.register("dusk_veil", () -> new ClassEffect(MobEffectCategory.BENEFICIAL, 0xE6D166));
    public static final RegistryObject<MobEffect> PULSE_FEVER = EFFECTS.register("pulse_fever", () -> new ClassEffect(MobEffectCategory.BENEFICIAL, 0xFF6298));
    public static final RegistryObject<MobEffect> MOONSHEEN = EFFECTS.register("moonsheen", () -> new ClassEffect(MobEffectCategory.BENEFICIAL, 0x60C6EA));
    public static final RegistryObject<MobEffect> MIRE_REEK = EFFECTS.register("mire_reek", () -> new ClassEffect(MobEffectCategory.BENEFICIAL, 0x88BB68));
    /** A lash's mark (Terraria's Moon's Spite): the next class blow is harder (VerdureRules.SCORN_MULTIPLIER). */
    public static final RegistryObject<MobEffect> MOONS_SPITE = EFFECTS.register("moons_spite", () -> new ClassEffect(MobEffectCategory.HARMFUL, 0x8273B9));

    public static MobEffect classEffect(Kind kind) {
        return switch (kind) {
            case DUSK_SPRIG -> DUSK_VEIL.get();
            case PULSE_GNAT -> PULSE_FEVER.get();
            case MOON_TICK -> MOONSHEEN.get();
            case MIRE_GHAST -> MIRE_REEK.get();
        };
    }

    private static final int MINUTES_3 = 3 * 60 * 20;

    public static final Map<Herb, RegistryObject<Potion>> BREWS = new EnumMap<>(Herb.class);

    /** 1.20.1: the effects are made when the potion is (our own effects exist only once registered). */
    @SafeVarargs
    private static void brew(Herb herb, String name, Supplier<MobEffectInstance>... extra) {
        BREWS.put(herb, POTIONS.register(name, () -> {
            MobEffectInstance[] all = new MobEffectInstance[extra.length + 1];
            all[0] = new MobEffectInstance(classEffect(herb.kind), MINUTES_3, herb.tier - 1);
            for (int i = 0; i < extra.length; i++) all[i + 1] = extra[i].get();
            return new Potion(name, all);
        }));
    }

    private static Supplier<MobEffectInstance> e(MobEffect effect, int amplifier) {
        return () -> new MobEffectInstance(effect, MINUTES_3, amplifier);
    }

    static {
        brew(Herb.DUSKPETAL, "duskpetal_draught", e(MobEffects.NIGHT_VISION, 0));
        brew(Herb.DUSKFLARE, "duskflare_draught", e(MobEffects.NIGHT_VISION, 0), e(MobEffects.FIRE_RESISTANCE, 0));
        brew(Herb.DUSKRIME, "duskrime_draught", e(MobEffects.NIGHT_VISION, 0), e(MobEffects.ABSORPTION, 0));
        brew(Herb.PULSEROOT, "pulseroot_punch", e(MobEffects.DIG_SPEED, 0));
        brew(Herb.PULSEFLARE, "pulseflare_punch", e(MobEffects.DIG_SPEED, 0), e(MobEffects.FIRE_RESISTANCE, 0));
        brew(Herb.PULSERIME, "pulserime_punch", e(MobEffects.DIG_SPEED, 0), () -> new MobEffectInstance(MobEffects.REGENERATION, 60 * 20, 0));
        brew(Herb.MOONWISP, "moonwisp_mead");
        brew(Herb.MOONFLARE, "moonflare_mead", e(MobEffects.FIRE_RESISTANCE, 0));
        brew(Herb.MOONRIME, "moonrime_mead", e(MobEffects.SLOW_FALLING, 0));
        brew(Herb.MIRECAP, "mirecap_grog", e(MobEffects.DAMAGE_RESISTANCE, 0));
        brew(Herb.MIREFLARE, "mireflare_grog", e(MobEffects.DAMAGE_RESISTANCE, 0), e(MobEffects.MOVEMENT_SPEED, 0), e(MobEffects.FIRE_RESISTANCE, 0));
        brew(Herb.MIRERIME, "mirerime_grog", e(MobEffects.DAMAGE_RESISTANCE, 0), e(MobEffects.MOVEMENT_SPEED, 0));
    }

    /** An Awkward Potion (any bottle) and a herb brew its family's drink, as vanilla's mixes do (1.20.1: Forge's brewing registry). */
    @SubscribeEvent
    public static void brewing(FMLCommonSetupEvent e) {
        e.enqueueWork(() -> {
            for (Herb h : Herb.values()) BrewingRecipeRegistry.addRecipe(new IBrewingRecipe() {
                @Override
                public boolean isInput(ItemStack input) {
                    return (input.is(Items.POTION) || input.is(Items.SPLASH_POTION) || input.is(Items.LINGERING_POTION))
                            && PotionUtils.getPotion(input) == Potions.AWKWARD;
                }

                @Override
                public boolean isIngredient(ItemStack ingredient) {
                    return ingredient.is(VerdureItems.HERBS.get(h).get());
                }

                @Override
                public ItemStack getOutput(ItemStack input, ItemStack ingredient) {
                    if (!isInput(input) || !isIngredient(ingredient)) return ItemStack.EMPTY;
                    return PotionUtils.setPotion(new ItemStack(input.getItem()), BREWS.get(h).get());
                }
            });
        });
    }
}
