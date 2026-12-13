package com.floraferox;

import com.fundamentum.mount.Mounts;
import com.fundamentum.slots.Slots;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 1.24's mounts (FeroxMount, MountRules): taming, the Bonding Stump, the bond's health, gore types and the abilities. */
final class MountTests {
    private MountTests() { }

    private static Item item(String name) {
        return BuiltInRegistries.ITEM.getValue(FloraFerox.id(name));
    }

    private static TagKey<DamageType> tag(String ns, String path) {
        return TagKey.create(Registries.DAMAGE_TYPE, net.minecraft.resources.Identifier.fromNamespaceAndPath(ns, path));
    }

    /**
     * A player of its own for each test, outside the player list: a mock player joining the server trips Curios' client
     * sync, and a fake player will not ride. It borrows a fake player's connection, which sends nothing, and lays out its
     * Curios slots as joining would.
     */
    static ServerPlayer player(GameTestHelper h) {
        java.util.UUID id = java.util.UUID.randomUUID();
        ServerPlayer p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(),
                new com.mojang.authlib.GameProfile(id, "ff_test_" + id.toString().substring(0, 8)),
                net.minecraft.server.level.ClientInformation.createDefault());
        p.connection = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel()).connection;
        top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(p).ifPresent(inv -> {
            if (inv.getCurios().isEmpty()) inv.reset();
        });
        Vec3 at = h.absoluteVec(new Vec3(16.5, 1, 16.5));
        p.snapTo(at.x, at.y, at.z, 0F, 0F);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        return p;
    }

    static void drop(GameTestHelper h, ServerPlayer p) {
        if (p.isPassenger()) p.stopRiding();
        Mounts.dismiss(p, "key");
    }

    private static FeroxMount mount(GameTestHelper h, FeroxMount.Kind k, Vec3 rel) {
        return VerdureGameTests.spawn(h, VerdureEntities.mount(k), rel);
    }

    /** Offered its food, then ridden until it calms, a wild Mire Skater is tamed to its rider. */
    static void offeringThenRidingTames(GameTestHelper h) {
        ServerPlayer p = player(h);
        FeroxMount m = mount(h, FeroxMount.Kind.MIRE_SKATER, new Vec3(2, 0, 0));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("mirecap"), 4));
        m.mobInteract(p, InteractionHand.MAIN_HAND);
        h.assertTrue(m.fed(), "the offering was taken");
        h.assertTrue(p.getMainHandItem().getCount() == 3, "one mirecap eaten");
        m.mobInteract(p, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getVehicle() == m, "the rider got on");
        h.onEachTick(() -> {
            if (!m.isTamed() && p.getVehicle() != m) p.startRiding(m);    // bucked off: climb back on
        });
        h.succeedWhen(() -> {
            h.assertTrue(m.isTamed(), "tamed after " + m.temper() + " ticks, " + m.bucks + " bucks");
            h.assertTrue(p.getUUID().equals(m.owner()), "to its rider");
            p.stopRiding();
            drop(h, p);
        });
    }

    /** The Bonding Stump takes the saddle, the grown and third items and the mount, and gives its bond; short items, nothing. */
    static void stumpMakesTheBond(GameTestHelper h) {
        ServerPlayer p = player(h);
        var rules = h.getLevel().getGameRules();
        var drops = net.minecraft.world.level.gamerules.GameRules.BLOCK_DROPS;
        boolean before = rules.get(drops);
        rules.set(drops, false, h.getLevel().getServer());
        try {
            BlockPos stump = new BlockPos(14, 1, 16);
            h.setBlock(stump, VerdureBlocks.BONDING_STUMP.get());
            BlockPos at = h.absolutePos(stump);
            FeroxMount m = mount(h, FeroxMount.Kind.MIRE_SKATER, new Vec3(3, 0, 0));
            m.tame(p);
            ItemStack saddle = new ItemStack(VerdureItems.LEAFGUARD_SADDLE.get());
            p.getInventory().setItem(1, new ItemStack(item("mirecap"), 8));
            p.getInventory().setItem(2, new ItemStack(VerdureItems.SEED_PELLET.get(), 20));
            h.assertFalse(MountRules.bondAt(h.getLevel(), at, p, saddle), "20 pellets of 24 is short");
            h.assertTrue(m.isAlive() && saddle.getCount() == 1, "nothing was taken");
            p.getInventory().setItem(2, new ItemStack(VerdureItems.SEED_PELLET.get(), 24));
            h.assertFalse(MountRules.bondAt(h.getLevel(), at, p, new ItemStack(VerdureItems.EMBERBARK_SADDLE.get())), "the wrong saddle");
            h.assertTrue(MountRules.bondAt(h.getLevel(), at, p, saddle), "the bond was made");
            h.assertTrue(m.isRemoved(), "the mount was drawn in");
            h.assertTrue(saddle.isEmpty(), "the saddle was used");
            h.assertTrue(p.getInventory().getItem(1).isEmpty() && p.getInventory().getItem(2).isEmpty(), "the items were used");
            Item bond = VerdureItems.BONDS.get(FeroxMount.Kind.MIRE_SKATER).get();
            h.assertTrue(p.getInventory().countItem(bond) == 1, "the player received the bond");
            for (int slot = 0; slot < 36; slot++) {
                p.getInventory().setItem(slot, new ItemStack(net.minecraft.world.item.Items.STONE, 64));
            }
            p.getInventory().setItem(1, new ItemStack(item("mirecap"), 16));
            p.getInventory().setItem(2, new ItemStack(VerdureItems.SEED_PELLET.get(), 48));
            FeroxMount second = mount(h, FeroxMount.Kind.MIRE_SKATER, new Vec3(3, 0, 0));
            second.tame(p);
            h.assertTrue(MountRules.bondAt(h.getLevel(), at, p, new ItemStack(VerdureItems.LEAFGUARD_SADDLE.get())), "full inventory ritual");
            h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(2),
                    e -> e.getItem().is(bond)).size() == 1, "one bond delivered with a full inventory");
            h.succeed();
        } finally {
            rules.set(drops, before, h.getLevel().getServer());
            drop(h, p);
        }
    }

    static void woundedMountReloads(GameTestHelper h) {
        FeroxMount original = mount(h, FeroxMount.Kind.THORN_BOAR, new Vec3(2, 0, 0));
        original.tick();
        original.setHealth(7F);
        var reporter = net.minecraft.util.ProblemReporter.DISCARDING;
        var registries = h.getLevel().registryAccess();
        var out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(reporter, registries);
        original.saveWithoutId(out);
        var saved = net.minecraft.world.level.storage.TagValueInput.create(reporter, registries, out.buildResult());
        var restored = new FeroxMount(VerdureEntities.mount(FeroxMount.Kind.THORN_BOAR), h.getLevel(), FeroxMount.Kind.THORN_BOAR);
        restored.load(saved);
        restored.tick();
        h.assertTrue(restored.getHealth() == 7F, "saved health survived the first tick");
        h.succeed();
    }

    /** Called from its bond, a mount keeps the health it was put away with, and the bond keeps what it had when sent back. */
    static void bondKeepsHealth(GameTestHelper h) {
        ServerPlayer p = player(h);
        try {
            ItemStack bond = new ItemStack(VerdureItems.BONDS.get(FeroxMount.Kind.THORN_BOAR).get());
            MountRules.store(bond, "", 10F, h.getLevel().getGameTime());
            h.assertTrue(Mounts.def(bond) != null, "the bond is a mount item");
            h.assertTrue(Slots.equip(p, Slots.MOUNT, 0, bond), "it goes in the mount slot");
            Mounts.summon(p);
            Entity e = Mounts.active(p);
            h.assertTrue(e instanceof FeroxMount, "the boar came: " + e);
            FeroxMount m = (FeroxMount) e;
            h.assertTrue(m.getHealth() >= 10F && m.getHealth() < 10.5F, "it came hurt: " + m.getHealth());
            h.assertTrue(m.getMaxHealth() >= 30F, "with the bond's health: " + m.getMaxHealth());
            m.setHealth(7F);
            Mounts.dismiss(p, "key");
            float kept = MountRules.bond(Slots.equipped(p, Slots.MOUNT)).health();
            h.assertTrue(Math.abs(kept - 7F) < 0.01F, "the bond kept 7 health: " + kept);
            h.succeed();
        } finally {
            drop(h, p);
        }
    }

    /** The gore counts as summon and melee damage; a Leshy in its ember crown burns, one in its frost crown chills. */
    static void goreTypesFollowTheLook(GameTestHelper h) {
        ServerPlayer p = player(h);
        try {
            FeroxMount m = mount(h, FeroxMount.Kind.LESHY, new Vec3(2, 0, 0));
            DamageSource plain = m.goreSource(h.getLevel(), p);
            h.assertTrue(plain.is(tag(FloraFerox.MODID, "summon")) && plain.is(tag(FloraFerox.MODID, "melee")), "summon + melee");
            h.assertFalse(plain.is(tag("fundamentum", "element/fire")), "the plain crown does not burn");
            Looks.set(m, "c8_emberlily");
            h.assertTrue(m.goreSource(h.getLevel(), p).is(tag("fundamentum", "element/fire")), "the ember crown burns");
            h.assertTrue(m.goreSource(h.getLevel(), p).is(tag(FloraFerox.MODID, "summon")), "and is still a summon's hit");
            Looks.set(m, "c8_frostblossom");
            h.assertTrue(m.goreSource(h.getLevel(), p).is(tag("fundamentum", "element/ice")), "the frost crown chills");
            h.succeed();
        } finally {
            drop(h, p);
        }
    }

    /** The Thorn Boar's charge runs down what is ahead and gores it. */
    static void boarChargeGores(GameTestHelper h) {
        ServerPlayer p = player(h);
        FeroxMount m = mount(h, FeroxMount.Kind.THORN_BOAR, Vec3.ZERO);
        Pig pig = VerdureGameTests.prey(h, new Vec3(0, 0, 1.05));     // touching its tusks: the server does not move a ridden mount
        h.runAfterDelay(10, () -> {                                    // landed first (a ridden mount's ground state comes from its rider)
            m.tame(p);
            p.startRiding(m);
            m.setYRot(0F);
            m.riderAbility(p, 0);
        });
        h.succeedWhen(() -> {
            h.assertTrue(m.abilities >= 1, "it charged");
            h.assertTrue(m.gores >= 1 && pig.getHealth() < pig.getMaxHealth(), "the pig was gored");
            h.assertTrue(Math.abs(pig.getMaxHealth() - pig.getHealth() - 4F) < 0.01F, "contact at rest deals base damage");
            p.stopRiding();
            drop(h, p);
        });
    }

    /** A ridden Vinewyrm in water bursts forward where its rider looks. */
    static void vinewyrmBurstsInWater(GameTestHelper h) {
        for (int x = 13; x <= 19; x++) for (int z = 13; z <= 19; z++) for (int y = 1; y <= 3; y++)
            h.setBlock(new BlockPos(x, y, z), net.minecraft.world.level.block.Blocks.WATER);
        ServerPlayer p = player(h);
        FeroxMount m = mount(h, FeroxMount.Kind.VINEWYRM, Vec3.ZERO);
        h.runAfterDelay(10, () -> {
            m.tame(p);
            p.startRiding(m);
            p.setYRot(0F);
            p.setXRot(0F);
            h.assertTrue(m.isInWater(), "the vinewyrm is in water");
            m.riderAbility(p, 0);
            h.assertTrue(m.abilities >= 1, "it burst");
            h.assertTrue(m.getDeltaMovement().z > 1.0, "forward where the rider looks: " + m.getDeltaMovement());
            drop(h, p);
            h.succeed();
        });
    }

    /** The Leshy rears and stomps: what stands near is hurt and slowed. */
    static void leshyStompSlows(GameTestHelper h) {
        ServerPlayer p = player(h);
        FeroxMount m = mount(h, FeroxMount.Kind.LESHY, Vec3.ZERO);
        Pig pig = VerdureGameTests.prey(h, new Vec3(2, 0, 0));
        h.runAfterDelay(10, () -> {
            m.tame(p);
            p.startRiding(m);
            m.riderAbility(p, 0);
        });
        h.succeedWhen(() -> {
            h.assertTrue(pig.getHealth() < pig.getMaxHealth(), "the pig was hurt");
            h.assertTrue(pig.hasEffect(MobEffects.SLOWNESS), "and slowed");
            p.stopRiding();
            drop(h, p);
        });
    }

    /** The Acorn Beetle shuts its shell and takes a quarter of a hit. */
    static void beetleShellBlocks(GameTestHelper h) {
        ServerPlayer p = player(h);
        try {
            FeroxMount m = mount(h, FeroxMount.Kind.ACORN_BEETLE, Vec3.ZERO);
            m.tame(p);
            m.riderAbility(p, 0);
            h.assertTrue(m.shelled(), "the shell is shut");
            float before = m.getHealth();
            m.hurtServer(h.getLevel(), h.getLevel().damageSources().magic(), 8F);
            float lost = before - m.getHealth();
            h.assertTrue(Math.abs(lost - 2F) < 0.01F, "8 magic damage did 2: " + lost);
            h.succeed();
        } finally {
            drop(h, p);
        }
    }

    /** The tiers spread the family stats: a tier 1 clinger is slower and frailer than a tier 2 one, a tier 3 one faster and tougher. */
    static void tierStatsSpread(GameTestHelper h) {
        MountRules.Mount t1 = MountRules.MOUNTS.get(FloraFerox.id("vinewyrm")), t2 = MountRules.MOUNTS.get(FloraFerox.id("seed_spider")),
                t3 = MountRules.MOUNTS.get(FloraFerox.id("mossback"));
        h.assertTrue(t1 != null && t2 != null && t3 != null, "the three clingers have entries");
        h.assertTrue(t1.wildSpeed() < t2.wildSpeed() && t2.wildSpeed() < t3.wildSpeed(), "speed climbs by tier");
        h.assertTrue(t1.wildHealth() < t2.wildHealth() && t2.wildHealth() < t3.wildHealth(), "health climbs by tier");
        var d1 = Mounts.def(new ItemStack(VerdureItems.BONDS.get(FeroxMount.Kind.VINEWYRM).get()));
        var d3 = Mounts.def(new ItemStack(VerdureItems.BONDS.get(FeroxMount.Kind.MOSSBACK).get()));
        h.assertTrue(d1 != null && d3 != null && d1.health() < d3.health() && d1.speed() < d3.speed(), "the bonds' entries too");
        h.assertTrue(MountRules.MOUNTS.get(FloraFerox.id("leshy")).ability().damage() == 7.0, "the Leshy stomps for 7");
        h.assertTrue(t3.ability().power() == 1.3, "the Mossback leaps at 1.3");
        h.succeed();
    }

    /** A barding used on a tamed mount goes on and adds its armour; sneak-using an empty hand takes it back off. */
    static void bardingAddsArmor(GameTestHelper h) {
        ServerPlayer p = player(h);
        try {
            FeroxMount m = mount(h, FeroxMount.Kind.THORN_BOAR, new Vec3(2, 0, 0));
            m.tame(p);
            m.tick();
            double armor = m.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
            ItemStack rime = new ItemStack(VerdureItems.RIMEBARK_BARDING.get());
            p.setItemInHand(InteractionHand.MAIN_HAND, rime);
            rime.getItem().interactLivingEntity(rime, p, m, InteractionHand.MAIN_HAND);
            h.assertTrue(m.getBodyArmorItem().is(VerdureItems.RIMEBARK_BARDING.get()) && rime.isEmpty(), "it went on");
            double worn = m.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
            h.assertTrue(Math.abs(worn - armor - 8.0) < 0.01, "rimebark adds 8 armor: " + armor + " -> " + worn);
            h.assertTrue(m.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS) >= 2.0, "and 2 toughness");
            ItemStack leaf = new ItemStack(VerdureItems.LEAFGUARD_BARDING.get());
            p.setItemInHand(InteractionHand.MAIN_HAND, leaf);
            leaf.getItem().interactLivingEntity(leaf, p, m, InteractionHand.MAIN_HAND);
            h.assertTrue(m.getBodyArmorItem().is(VerdureItems.LEAFGUARD_BARDING.get()), "a second one swaps in");
            h.assertTrue(p.getInventory().countItem(VerdureItems.RIMEBARK_BARDING.get()) == 1, "and hands the first back");
            h.assertTrue(Math.abs(m.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR) - armor - 3.0) < 0.01, "leafguard adds 3");
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            p.setShiftKeyDown(true);
            m.mobInteract(p, InteractionHand.MAIN_HAND);
            p.setShiftKeyDown(false);
            h.assertTrue(m.getBodyArmorItem().isEmpty(), "sneak-use took it off");
            h.assertTrue(p.getInventory().countItem(VerdureItems.LEAFGUARD_BARDING.get()) == 1, "into the player's hands");
            h.assertTrue(Math.abs(m.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR) - armor) < 0.01, "the armor is gone");
            h.succeed();
        } finally {
            drop(h, p);
        }
    }

    /** A payable ritual preserves both names even when another mount uses the same saddle. */
    static void bondKeepsBarding(GameTestHelper h) {
        ServerPlayer p = player(h);
        try {
            var mountName = net.minecraft.network.chat.Component.literal("Bramble").withStyle(net.minecraft.ChatFormatting.GOLD);
            var bardingName = net.minecraft.network.chat.Component.literal("Thorn velvet");
            ItemStack named = new ItemStack(VerdureItems.EMBERBARK_BARDING.get());
            named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, bardingName);
            BlockPos stump = new BlockPos(14, 1, 16);
            h.setBlock(stump, VerdureBlocks.BONDING_STUMP.get());
            for (boolean beetleFirst : new boolean[] {true, false}) {
                FeroxMount beetle = beetleFirst ? mount(h, FeroxMount.Kind.ACORN_BEETLE, new Vec3(2, 0, 0)) : null;
                FeroxMount boar = mount(h, FeroxMount.Kind.THORN_BOAR, new Vec3(3, 0, 0));
                if (beetle == null) beetle = mount(h, FeroxMount.Kind.ACORN_BEETLE, new Vec3(2, 0, 0));
                beetle.tame(p);
                boar.tame(p);
                boar.setCustomName(mountName);
                boar.wearBarding(named.copy());
                p.getInventory().setItem(1, new ItemStack(item("pulseflare"), 8));
                p.getInventory().setItem(2, new ItemStack(item("hookburr"), 3));
                h.assertTrue(MountRules.bondAt(h.getLevel(), h.absolutePos(stump), p,
                        new ItemStack(VerdureItems.EMBERBARK_SADDLE.get())), "the payable ritual wins in either spawn order");
                h.assertTrue(boar.isRemoved() && beetle.isAlive(), "the boar bonded and the beetle stayed");
                beetle.discard();
                Item bondItem = VerdureItems.BONDS.get(FeroxMount.Kind.THORN_BOAR).get();
                int slot = 0;
                while (slot < p.getInventory().getContainerSize() && !p.getInventory().getItem(slot).is(bondItem)) slot++;
                h.assertTrue(slot < p.getInventory().getContainerSize(), "the boar bond reached the inventory");
                ItemStack bond = p.getInventory().removeItemNoUpdate(slot);
                h.assertTrue(Slots.equip(p, Slots.MOUNT, 0, bond), "the bond goes in the mount slot");
                h.assertTrue(Mounts.summon(p), "the boar came from the stump's bond");
                FeroxMount summoned = (FeroxMount) Mounts.active(p);
                h.assertTrue(mountName.equals(summoned.getCustomName()), "the name tag survived bonding");
                h.assertTrue(bardingName.equals(summoned.getBodyArmorItem().getHoverName()), "the barding kept its own name");
                Mounts.dismiss(p, "key");
                h.assertTrue(Mounts.summon(p), "the boar came back after dismissal");
                FeroxMount recalled = (FeroxMount) Mounts.active(p);
                h.assertTrue(mountName.equals(recalled.getCustomName()), "the mount name survived dismissal");
                h.assertTrue(bardingName.equals(recalled.getBodyArmorItem().getHoverName()), "the barding name survived dismissal");
                Mounts.dismiss(p, "key");
            }
            h.succeed();
        } finally {
            drop(h, p);
        }
    }

    /** The Bonding Stump takes Bonding Twine, not tokens; each barding takes its tier's plate and leather. */
    static void stumpAndBardingRecipes(GameTestHelper h) {
        var recipes = h.getLevel().recipeAccess();
        var stump = recipes.byKey(net.minecraft.resources.ResourceKey.create(Registries.RECIPE, FloraFerox.id("bonding_stump"))).orElse(null);
        h.assertTrue(stump != null, "a stump recipe");
        var in = stump.value().placementInfo().ingredients();
        h.assertTrue(in.stream().anyMatch(i -> i.test(new ItemStack(item("bonding_twine")))), "it takes twine");
        h.assertFalse(in.stream().anyMatch(i -> i.test(new ItemStack(item("moonwisp_token")))), "and no tokens");
        for (String t : new String[]{"leafguard", "emberbark", "rimebark"}) {
            var r = recipes.byKey(net.minecraft.resources.ResourceKey.create(Registries.RECIPE, FloraFerox.id(t + "_barding"))).orElse(null);
            h.assertTrue(r != null, "a recipe for the " + t + " barding");
            var ri = r.value().placementInfo().ingredients();
            h.assertTrue(ri.stream().anyMatch(i -> i.test(new ItemStack(item(t + "_plate")))), t + " barding takes its plate");
            h.assertTrue(ri.stream().anyMatch(i -> i.test(new ItemStack(net.minecraft.world.item.Items.LEATHER))), t + " barding takes leather");
        }
        h.succeed();
    }
}
