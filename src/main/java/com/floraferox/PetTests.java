package com.floraferox;

import com.fundamentum.armorset.ArmorSets;
import com.fundamentum.attribute.StatAttributes;
import com.fundamentum.slots.Slots;
import com.fundamentum.summon.Summons;
import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** 1.24's summons (Pets, Thornling): the Thornling's bite and leap, the rods, the Cowl sets and the whip's lash. */
final class PetTests {
    private PetTests() { }

    private static Item item(String name) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(FloraFerox.id(name));
    }

    /** Set on a pig a few blocks off, it leaps in and bites. */
    static void thornlingLeapsAndBites(GameTestHelper h) {
        Thornling t = VerdureGameTests.spawn(h, VerdureEntities.THORNLING.get(), Vec3.ZERO);
        Pig pig = VerdureGameTests.prey(h, new Vec3(3.5, 0, 0));
        t.setTarget(pig);
        h.succeedWhen(() -> {
            h.assertTrue(t.leaps >= 1, "it leapt: " + t.leaps);
            h.assertTrue(t.bites >= 1, "it bit: " + t.bites);
            h.assertTrue(pig.getHealth() < pig.getMaxHealth(), "the pig was hurt");
        });
    }

    /** It takes no fall damage. */
    static void thornlingTakesNoFallDamage(GameTestHelper h) {
        Thornling t = VerdureGameTests.spawn(h, VerdureEntities.THORNLING.get(), new Vec3(0, 8, 0));
        h.succeedWhen(() -> {
            h.assertTrue(t.onGround(), "it landed");
            h.assertTrue(t.getHealth() == t.getMaxHealth(), "unhurt by the fall: " + t.getHealth());
        });
    }

    /**
     * A rod in the summon slot calls a Thornling wearing the rod's look, owned by the player and counted as a summon; a
     * Moon whip's lash speeds it up; the full Leafguard Cowl set calls one more.
     */
    static void rodsCallThornlings(GameTestHelper h) {
        ServerPlayer player = MountTests.player(h);
        try {
            h.assertTrue(Summons.def(new ItemStack(VerdureItems.THORNLING_ROD.get())) != null, "the rod is a summon item");
            h.assertTrue(Slots.equip(player, Slots.SUMMON, 0, new ItemStack(VerdureItems.BURR_THORNLING_ROD.get())), "the rod goes in the summon slot");
            Summons.update(player);
            List<Mob> pets = Summons.minions(player);
            h.assertTrue(pets.size() == 1 && pets.get(0) instanceof Thornling, "one Thornling came: " + pets);
            Mob t = pets.get(0);
            h.assertTrue("e_burr".equals(Looks.id(t)), "it wears the rod's look: " + Looks.id(t));
            h.assertTrue(Pets.isPet(t) && VerdureDamage.isSummon(t), "it counts as a summon");
            h.assertTrue(Pets.ownedBy(t, player), "it is the player's");
            Pets.lash(player, 0);
            h.assertTrue(!t.hasEffect(MobEffects.MOVEMENT_SPEED), "a lash below its whip tier does nothing");
            Pets.lash(player, 1);
            h.assertTrue(t.hasEffect(MobEffects.MOVEMENT_SPEED), "a Moon whip lash speeds it up");

            Item[] cowl = {item("leafguard_cowl"), item("leafguard_plate"),
                    item("leafguard_leggings"), item("leafguard_boots")};
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int i = 0; i < 4; i++) player.setItemSlot(slots[i], new ItemStack(cowl[i]));
            ArmorSets.recompute(player);
            h.assertTrue(player.getAttributeValue(StatAttributes.SUMMON_COUNT.get()) == 1.0, "the Cowl set adds a summon: "
                    + player.getAttributeValue(StatAttributes.SUMMON_COUNT.get()));
            Summons.update(player);
            h.assertTrue(Summons.minions(player).size() == 2, "so two come: " + Summons.minions(player).size());
        } finally {
            Summons.dismiss(player);
        }
        h.succeed();
    }

    /** A 2x1 crafting grid holding these stacks (1.20.1 crafts from a container). */
    static net.minecraft.world.inventory.CraftingContainer grid(ItemStack... stacks) {
        var menu = new net.minecraft.world.inventory.AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player p, int i) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(net.minecraft.world.entity.player.Player p) { return true; }
        };
        var c = new net.minecraft.world.inventory.TransientCraftingContainer(menu, stacks.length, 1);
        for (int i = 0; i < stacks.length; i++) c.setItem(i, stacks[i]);
        return c;
    }

    /** The Crimson Behemoth always drops an Ember Hive; a hive crafted with a herb gives that herb's hive, which calls its look. */
    static void emberHivesDropAndCraft(GameTestHelper h) {
        var level = h.getLevel();
        Mob b = (Mob) VerdureGameTests.spawn(h, VerdureEntities.wild(VerdureRules.Wild.CRIMSON_BEHEMOTH), Vec3.ZERO);
        var table = level.getServer().getLootData().getLootTable(b.getLootTable());
        for (int i = 0; i < 20; i++) {
            var p = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, b)
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, b.position())
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.DAMAGE_SOURCE, level.damageSources().generic())
                    .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.ENTITY);
            h.assertTrue(table.getRandomItems(p).stream().anyMatch(d -> d.is(VerdureItems.EMBER_HIVE.get())), "the Behemoth drops an Ember Hive");
        }
        b.discard();
        String[][] crafts = {{"ember_hive", "duskpetal", "cinder_seed_hive"}, {"cinder_seed_hive", "moonflare", "flame_tail_hive"},
                {"flame_tail_hive", "pulseroot", "ember_hive"}};
        for (String[] c : crafts) {
            var input = grid(new ItemStack(item(c[0])), new ItemStack(item(c[1])));
            var out = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level)
                    .map(r -> r.assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
            h.assertTrue(out.is(item(c[2])), c[0] + " and " + c[1] + " craft " + c[2] + ", not " + out);
        }
        ServerPlayer player = MountTests.player(h);
        try {
            h.assertTrue(Slots.equip(player, Slots.SUMMON, 0, new ItemStack(VerdureItems.FLAME_TAIL_HIVE.get())), "a hive goes in the summon slot");
            Summons.update(player);
            List<Mob> gnats = Summons.minions(player);
            h.assertTrue(gnats.size() == 1 && gnats.get(0) instanceof EmberGnat, "one Ember Gnat swarm came: " + gnats);
            h.assertTrue(gnats.stream().allMatch(g -> "d2_flame_tails".equals(Looks.id(g))), "in the hive's look");
            h.assertTrue(gnats.get(0).fireImmune(), "they do not burn");
        } finally {
            Summons.dismiss(player);
        }
        h.succeed();
    }

    /** An Ember Gnat flies to its prey and stings it, setting it alight. */
    static void emberGnatStingsAndIgnites(GameTestHelper h) {
        EmberGnat g = (EmberGnat) VerdureGameTests.spawn(h, VerdureEntities.EMBER_GNAT.get(), new Vec3(1, 2, 1));
        Pig pig = VerdureGameTests.prey(h, new Vec3(3.5, 0, 1));
        g.setTarget(pig);
        h.succeedWhen(() -> {
            g.setTarget(pig);
            h.assertTrue(g.stings > 0, "it stung");
            h.assertTrue(pig.getRemainingFireTicks() > 0 || pig.isDeadOrDying(), "the pig is alight");
        });
    }

    /** Each Rime Cocoon crafted with a rime herb gives the next look's cocoon; one worn calls one Rime Moth in its look. */
    static void rimeCocoonsCraftAndCall(GameTestHelper h) {
        var level = h.getLevel();
        String[][] crafts = {{"rime_cocoon", "pulserime", "crystal_rime_cocoon"}, {"crystal_rime_cocoon", "duskrime", "long_tail_rime_cocoon"},
                {"long_tail_rime_cocoon", "moonrime", "rime_cocoon"}};
        for (String[] c : crafts) {
            var input = grid(new ItemStack(item(c[0])), new ItemStack(item(c[1])));
            var out = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level)
                    .map(r -> r.assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
            h.assertTrue(out.is(item(c[2])), c[0] + " and " + c[1] + " craft " + c[2] + ", not " + out);
        }
        ServerPlayer player = MountTests.player(h);
        try {
            h.assertTrue(Slots.equip(player, Slots.SUMMON, 0, new ItemStack(VerdureItems.CRYSTAL_RIME_COCOON.get())), "a cocoon goes in the summon slot");
            Summons.update(player);
            List<Mob> moths = Summons.minions(player);
            h.assertTrue(moths.size() == 1 && moths.get(0) instanceof RimeMoth, "one Rime Moth came: " + moths);
            h.assertTrue("b2_crystal".equals(Looks.id(moths.get(0))), "in the cocoon's look");
            h.assertTrue(moths.get(0).getMaxHealth() == 16.0F, "16 health, not " + moths.get(0).getMaxHealth());
        } finally {
            Summons.dismiss(player);
        }
        h.succeed();
    }

    /** A Rime Moth flies to its prey and stings it with ice, slowing it. */
    static void rimeMothStingsAndSlows(GameTestHelper h) {
        RimeMoth m = (RimeMoth) VerdureGameTests.spawn(h, VerdureEntities.RIME_MOTH.get(), new Vec3(1, 2, 1));
        Pig pig = VerdureGameTests.prey(h, new Vec3(3.5, 0, 1));
        m.setTarget(pig);
        h.succeedWhen(() -> {
            m.setTarget(pig);
            h.assertTrue(m.stings > 0, "it stung");
            h.assertTrue(pig.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN) || pig.isDeadOrDying(), "the pig is slowed");
        });
    }

    /** A summoned Rime Moth freezes the foe its owner's whip has marked, once its 12 seconds are up. */
    static void rimeMothFreezesTheMarked(GameTestHelper h) {
        ServerPlayer player = MountTests.player(h);
        Pig pig = VerdureGameTests.prey(h, new Vec3(3.5, 0, 1));
        // Put the owner on the arena floor before the summon chooses its spawn position.
        player.moveTo(pig.getX() - 3, pig.getY(), pig.getZ(), 0, 0);
        pig.setInvulnerable(true);  // keep the marked target alive for the full freeze interval
        h.assertTrue(Slots.equip(player, Slots.SUMMON, 0, new ItemStack(VerdureItems.RIME_COCOON.get())), "a cocoon goes in the summon slot");
        Summons.update(player);
        List<Mob> moths = Summons.minions(player);
        h.assertTrue(moths.size() == 1 && moths.get(0) instanceof RimeMoth, "one Rime Moth came: " + moths);
        RimeMoth m = (RimeMoth) moths.get(0);
        m.testOwner = player;                                  // the test player is not on the player list
        com.fundamentum.whip.WhipTags.apply(player, pig, FloraFerox.id("test_whip"),
                new com.fundamentum.whip.WhipDefinition.SummonTag(600, 0.0, 1.0, 0.0));
        h.assertTrue(com.fundamentum.whip.WhipTags.focus(player) == pig, "the whip marked the pig");
        h.succeedWhen(() -> {
            h.assertTrue(m.freezes > 0 && pig.getTicksFrozen() > 0, "freeze of marked target: moth age=" + m.tickCount
                    + ", alive=" + m.isAlive() + ", distance=" + m.distanceTo(pig)
                    + ", target marked=" + (com.fundamentum.whip.WhipTags.focus(player) == pig));
            Summons.dismiss(player);
        });
    }
}
