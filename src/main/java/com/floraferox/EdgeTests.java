package com.floraferox;

import com.floraferox.VerdureRules.Wild;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * Odd cases: Peaceful, bosses taken away or their homes broken mid-fight, every block handled every way, every item used
 * with full and empty hands, every mob on odd ground and saved and loaded. Registered with the rest (VerdureGameTests.TESTS).
 * Each sweep collects every failure and reports them together.
 */
final class EdgeTests {
    private EdgeTests() { }

    private static boolean ours(Identifier id) { return id.getNamespace().equals(FloraFerox.MODID); }

    private interface Body { void run() throws Exception; }

    private static void guard(List<String> bad, String what, Body body) {
        try { body.run(); } catch (Throwable t) { bad.add(what + ": " + t); }
    }

    private static void report(GameTestHelper h, List<String> bad, String what) {
        h.assertTrue(bad.isEmpty(), what + " (" + bad.size() + "): " + String.join("; ", bad.subList(0, Math.min(bad.size(), 12))));
    }

    /** The test's own arena (33 x 24 x 33), so sweeps and checks never reach a neighbouring test. */
    private static AABB arena(GameTestHelper h) {
        BlockPos a = h.absolutePos(BlockPos.ZERO);
        return new AABB(a.getX(), a.getY(), a.getZ(), a.getX() + 33, a.getY() + 24, a.getZ() + 33);
    }

    private static void sweep(GameTestHelper h) {
        AABB all = arena(h);
        for (Entity e : h.getLevel().getEntitiesOfClass(Entity.class, all, e -> !(e instanceof Player))) e.discard();
    }

    // ---- Peaceful ---------------------------------------------------------------------------------------------------

    /** Every monster is sent away on Peaceful, as vanilla's are; the Lush Caves grazers stay. */
    static void peacefulSendsMonstersAway(GameTestHelper h) {
        List<String> bad = new ArrayList<>();
        for (EntityType<?> t : BuiltInRegistries.ENTITY_TYPE) {
            if (!ours(BuiltInRegistries.ENTITY_TYPE.getKey(t))) continue;
            boolean monster = t.getCategory() == MobCategory.MONSTER;
            if (monster == t.isAllowedInPeaceful()) bad.add(t.getDescriptionId() + (monster ? " stays on Peaceful" : " leaves on Peaceful"));
        }
        report(h, bad, "Peaceful flags");
        ServerLevel level = h.getLevel();
        WildMob gnat = VerdureGameTests.spawn(h, VerdureEntities.wild(Wild.values()[0]), new Vec3(-6, 0, 0));
        CaveGrazer grazer = VerdureGearTests.mob(h, VerdureEntities.BLOOMSPROUT.get(), new Vec3(6, 0, 0));
        BlockPos den = h.absolutePos(new BlockPos(16, 0, 16));
        level.setBlock(den, VerdureBlocks.HOPPER_DEN.get().defaultBlockState(), Block.UPDATE_ALL);
        ThornMatriarch m = (ThornMatriarch) VerdureGameTests.spawn(h, VerdureEntities.wild(Wild.THORN_MATRIARCH), Vec3.ZERO);
        HopperDenBlock.rest(level, den, true);
        m.wakeAt(level, den);
        List<BlockPos> ring = List.copyOf(m.ring());
        try {
            level.getServer().setDifficulty(Difficulty.PEACEFUL, true);
            gnat.checkDespawn();
            grazer.checkDespawn();
            m.checkDespawn();
            h.assertTrue(gnat.isRemoved(), "a wild monster leaves on Peaceful");
            h.assertTrue(!grazer.isRemoved(), "a grazer stays on Peaceful");
            h.assertTrue(m.isRemoved(), "a woken boss leaves on Peaceful");
            for (BlockPos p : ring) h.assertTrue(!m.ours(level.getBlockState(p)), "her ring falls as she leaves, at " + p);
            h.assertTrue(!level.getBlockState(den).getValue(HopperDenBlock.SPENT), "and her den is ready again");
        } finally {
            level.getServer().setDifficulty(Difficulty.NORMAL, true);
        }
        grazer.discard();
        h.succeed();
    }

    /** On Peaceful no home wakes its boss, and the item that would wake it is not used up. */
    static void summonsRefuseOnPeaceful(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        for (int x = 0; x <= 32; x++) for (int z = 0; z <= 32; z++) level.setBlock(h.absolutePos(new BlockPos(x, 7, z)), Blocks.STONE.defaultBlockState(), 2);
        BlockPos den = h.absolutePos(new BlockPos(4, 0, 4));
        BlockPos throne = h.absolutePos(new BlockPos(28, 0, 4));
        BlockPos bud = h.absolutePos(new BlockPos(16, 6, 16));
        BlockPos core = h.absolutePos(new BlockPos(4, 0, 28));
        BlockPos mound = h.absolutePos(new BlockPos(28, 0, 28));
        Wild beetle = GrottoTests.BOSSES.get(0);
        level.setBlock(den, VerdureBlocks.HOPPER_DEN.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(throne, VerdureBlocks.BRIAR_THRONE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(bud, VerdureBlocks.CARRION_BUD.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(core, VerdureBlocks.BEHEMOTH_CORE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(mound, GrottoBlocks.LAIRS.get(beetle).get().defaultBlockState(), Block.UPDATE_ALL);
        FakePlayer fp = VerdureGearTests.player(h, new Vec3(0, 0, 0), 0F, 0F);
        try {
            level.getServer().setDifficulty(Difficulty.PEACEFUL, true);
            h.assertTrue(HopperDenBlock.wake(level, den) == null, "no Matriarch on Peaceful");
            h.assertTrue(BriarThroneBlock.wake(level, throne) == null, "no King on Peaceful");
            h.assertTrue(CarrionBudBlock.wake(level, bud) == null, "no Bloom on Peaceful");
            h.assertTrue(BehemothCoreBlock.wake(level, core, null) == null, "no Behemoth on Peaceful");
            h.assertTrue(!level.getBlockState(core).getValue(BehemothCoreBlock.SPENT), "the core is not spent by a refused wake");
            h.assertTrue(LairMoundBlock.offer(level, mound, GrottoItems.OFFERINGS.get(beetle).getId()) == LairMoundBlock.Outcome.NONE, "no grotto boss on Peaceful");
            h.assertTrue(!level.getBlockState(mound).getValue(LairMoundBlock.SPENT), "the mound is not spent by a refused offering");
            useOnTop(h, fp, new ItemStack(GrottoItems.OFFERINGS.get(beetle).get()), mound, "the offering");
            useOnTop(h, fp, new ItemStack(VerdureItems.ROTTING_OFFERING.get()), core, "the rotting offering");
            useOnTop(h, fp, new ItemStack(VerdureItems.ROYAL_NECTAR.get()), den, "the royal nectar");
            h.assertTrue(level.getEntitiesOfClass(WildMob.class, arena(h)).isEmpty(), "nothing rose on Peaceful");
        } finally {
            level.getServer().setDifficulty(Difficulty.NORMAL, true);
        }
        h.succeed();
    }

    /** The Frozen Cocoon: refused on Peaceful without being spent, woken by the Thawing Offering, which is crafted from Behemoth Hide. */
    static void frozenCocoonWakesAndRests(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos cocoon = h.absolutePos(new BlockPos(4, 1, 4));
        level.setBlock(cocoon, VerdureBlocks.FROZEN_COCOON.get().defaultBlockState(), Block.UPDATE_ALL);
        FakePlayer fp = VerdureGearTests.player(h, new Vec3(0, 0, 0), 0F, 0F);
        try {
            level.getServer().setDifficulty(Difficulty.PEACEFUL, true);
            h.assertTrue(FrozenCocoonBlock.wake(level, cocoon) == null, "no Bloom on Peaceful");
            useOnTop(h, fp, new ItemStack(VerdureItems.THAWING_OFFERING.get()), cocoon, "the thawing offering");
            h.assertTrue(!level.getBlockState(cocoon).getValue(FrozenCocoonBlock.SPENT), "the cocoon is not spent by a refused wake");
        } finally {
            level.getServer().setDifficulty(Difficulty.NORMAL, true);
        }
        BlockPos wall = cocoon.offset(2, 1, 0);
        var previous = level.getBlockState(wall);
        level.setBlock(wall, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        try {
            ItemStack blocked = new ItemStack(VerdureItems.THAWING_OFFERING.get());
            fp.setItemInHand(InteractionHand.MAIN_HAND, blocked);
            blocked.useOn(new UseOnContext(fp, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(cocoon), Direction.UP, cocoon, false)));
            h.assertTrue(blocked.getCount() == 1 && !level.getBlockState(cocoon).getValue(FrozenCocoonBlock.SPENT), "a side wall preserves cocoon and offering");
        } finally {
            level.setBlock(wall, previous, Block.UPDATE_ALL);
        }
        ItemStack offering = new ItemStack(VerdureItems.THAWING_OFFERING.get(), 2);
        fp.setItemInHand(InteractionHand.MAIN_HAND, offering);
        offering.useOn(new UseOnContext(fp, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(cocoon).add(0, 0.5, 0), Direction.UP, cocoon, false)));
        h.assertTrue(offering.getCount() == 1, "one offering was used up");
        h.assertTrue(level.getBlockState(cocoon).getValue(FrozenCocoonBlock.SPENT), "the cocoon is spent");
        h.assertTrue(!level.getEntitiesOfClass(HoarfrostBloom.class, arena(h)).isEmpty(), "a Hoarfrost Bloom woke");
        h.assertTrue(FrozenCocoonBlock.wake(level, cocoon) == null, "a spent cocoon wakes nothing");
        BlockPos other = cocoon.offset(8, 0, 0);
        var spent = level.getBlockState(cocoon);
        level.setBlock(other, spent, Block.UPDATE_ALL);
        spent.tick(level, other, level.getRandom());
        h.assertTrue(!level.getBlockState(other).getValue(FrozenCocoonBlock.SPENT),
                "a neighboring Bloom does not stop this cocoon from resetting");
        spent.tick(level, cocoon, level.getRandom());
        h.assertTrue(level.getBlockState(cocoon).getValue(FrozenCocoonBlock.SPENT),
                "the originating cocoon waits for its own Bloom");
        level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        var input = net.minecraft.world.item.crafting.CraftingInput.of(3, 1, List.of(new ItemStack(VerdureItems.BEHEMOTH_HIDE.get()), new ItemStack(Items.BLUE_ICE), new ItemStack(Items.SNOWBALL)));
        var out = level.recipeAccess().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level)
                .map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
        h.assertTrue(out.is(VerdureItems.THAWING_OFFERING.get()), "hide, blue ice and a snowball craft the offering, not " + out);
        h.succeed();
    }

    private static void useOnTop(GameTestHelper h, FakePlayer fp, ItemStack stack, BlockPos on, String what) {
        fp.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.useOn(new UseOnContext(fp, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(on).add(0, 0.5, 0), Direction.UP, on, false)));
        h.assertTrue(fp.getMainHandItem().getCount() == 1, what + " is not used up on Peaceful");
    }

    // ---- bosses taken away, homes broken ----------------------------------------------------------------------------

    /** A woken boss taken away without dying (a command, Peaceful) drops its ring and leaves its home ready; one whose home
     *  was broken mid-fight goes home or falls without trouble. */
    static void discardedBossesFreeTheirHomes(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        level.getServer().setDifficulty(Difficulty.NORMAL, true);
        for (int x = 0; x <= 32; x++) for (int z = 0; z <= 32; z++) {
            level.setBlock(h.absolutePos(new BlockPos(x, -1, z)), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
        }
        // the three summoned bosses
        BlockPos mid = h.absolutePos(new BlockPos(16, 0, 16));
        for (BlockPos g : BlockPos.betweenClosed(mid.offset(-24, -1, -24), mid.offset(24, -1, 24))) if (level.getBlockState(g).isAir()) level.setBlock(g, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
        BlockPos den = h.absolutePos(new BlockPos(16, 0, 16));
        level.setBlock(den, VerdureBlocks.HOPPER_DEN.get().defaultBlockState(), Block.UPDATE_ALL);
        ThornMatriarch m = (ThornMatriarch) VerdureGameTests.spawn(h, VerdureEntities.wild(Wild.THORN_MATRIARCH), Vec3.ZERO);
        HopperDenBlock.rest(level, den, true);
        m.wakeAt(level, den);
        List<BlockPos> ring = List.copyOf(m.ring());
        h.assertTrue(!ring.isEmpty(), "her ring rises (at +14,+14: " + level.getBlockState(den.offset(14, 1, 14)) + " / " + level.getBlockState(den.offset(14, 0, 14))
                + " / " + level.getBlockState(den.offset(14, -1, 14)) + ")");
        m.discard();
        for (BlockPos p : ring) h.assertTrue(!m.ours(level.getBlockState(p)), "her ring falls when she is taken away, at " + p);
        h.assertTrue(!level.getBlockState(den).getValue(HopperDenBlock.SPENT), "her den is ready again");
        level.setBlock(den, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);

        BlockPos throne = h.absolutePos(new BlockPos(16, 0, 16));
        level.setBlock(throne, VerdureBlocks.BRIAR_THRONE.get().defaultBlockState(), Block.UPDATE_ALL);
        BriarKing k = (BriarKing) VerdureGameTests.spawn(h, VerdureEntities.wild(Wild.BRIAR_KING), Vec3.ZERO);
        BriarThroneBlock.rest(level, throne, true);
        k.wakeAt(level, throne);
        ring = List.copyOf(k.ring());
        k.discard();
        for (BlockPos p : ring) h.assertTrue(!k.ours(level.getBlockState(p)), "his wall falls when he is taken away, at " + p);
        h.assertTrue(!level.getBlockState(throne).getValue(BriarThroneBlock.SPENT), "his throne is ready again");
        level.setBlock(throne, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);

        // a roof for the bud only, so the rings below keep their daylight
        for (int x = 0; x <= 32; x++) for (int z = 0; z <= 32; z++) level.setBlock(h.absolutePos(new BlockPos(x, 7, z)), Blocks.STONE.defaultBlockState(), 2);
        BlockPos bud = h.absolutePos(new BlockPos(16, 6, 16));
        level.setBlock(bud, VerdureBlocks.CARRION_BUD.get().defaultBlockState(), Block.UPDATE_ALL);
        CarrionBloom b = CarrionBudBlock.wake(level, bud);
        h.assertTrue(b != null, "the bud drops its Bloom");
        ring = List.copyOf(b.ring());
        b.discard();
        for (BlockPos p : ring) h.assertTrue(!b.ours(level.getBlockState(p)), "its vines go when it is taken away, at " + p);
        h.assertTrue(!level.getBlockState(bud).getValue(CarrionBudBlock.SPENT), "its bud is ready again");
        level.setBlock(bud, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        for (int x = 0; x <= 32; x++) for (int z = 0; z <= 32; z++) level.setBlock(h.absolutePos(new BlockPos(x, 7, z)), Blocks.AIR.defaultBlockState(), 2);

        // the home broken mid-fight, then the boss goes home, or falls
        level.setBlock(den, VerdureBlocks.HOPPER_DEN.get().defaultBlockState(), Block.UPDATE_ALL);
        ThornMatriarch m2 = (ThornMatriarch) VerdureGameTests.spawn(h, VerdureEntities.wild(Wild.THORN_MATRIARCH), Vec3.ZERO);
        m2.wakeAt(level, den);
        ring = List.copyOf(m2.ring());
        level.setBlock(den, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        m2.goHome(level);
        h.assertTrue(m2.isRemoved(), "she still goes home with her den broken");
        for (BlockPos p : ring) h.assertTrue(!m2.ours(level.getBlockState(p)), "her ring still falls, at " + p);
        h.assertTrue(level.getBlockState(den).isAir(), "no den grows back where it was broken");
        level.setBlock(den, VerdureBlocks.BRIAR_THRONE.get().defaultBlockState(), Block.UPDATE_ALL);
        BriarKing k2 = (BriarKing) VerdureGameTests.spawn(h, VerdureEntities.wild(Wild.BRIAR_KING), Vec3.ZERO);
        k2.wakeAt(level, den);
        ring = List.copyOf(k2.ring());
        level.setBlock(den, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        k2.kill(level);
        for (BlockPos p : ring) h.assertTrue(!k2.ours(level.getBlockState(p)), "his wall still falls, at " + p);
        h.assertTrue(level.getBlockState(den).is(Blocks.STONE), "and what replaced his throne is left alone");
        level.setBlock(den, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);

        // the Behemoth
        BlockPos core = h.absolutePos(new BlockPos(16, 0, 16));
        level.setBlock(core, VerdureBlocks.BEHEMOTH_CORE.get().defaultBlockState(), Block.UPDATE_ALL);
        CrimsonBehemoth c = BehemothCoreBlock.wake(level, core, null);
        h.assertTrue(c != null, "the core wakes its Behemoth");
        List<BlockPos> roots = new ArrayList<>(c.ring());
        roots.addAll(c.pillars());
        c.discard();
        for (BlockPos p : roots) h.assertTrue(!level.getBlockState(p).is(VerdureBlocks.BEHEMOTH_ROOTS.get()) && !level.getBlockState(p).is(VerdureBlocks.BEHEMOTH_PILLAR.get()),
                "its roots and pillars go when it is taken away, at " + p);
        h.assertTrue(!level.getBlockState(core).getValue(BehemothCoreBlock.SPENT), "its core is ready again");
        CrimsonBehemoth c2 = BehemothCoreBlock.wake(level, core, null);
        h.assertTrue(c2 != null, "and wakes another");
        level.setBlock(core, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        c2.sink(level);
        h.assertTrue(c2.isRemoved() && level.getBlockState(core).isAir(), "it sinks without trouble with its core broken");

        // a grotto beetle
        Wild w = GrottoTests.BOSSES.get(0);
        BlockPos mound = h.absolutePos(new BlockPos(16, 0, 16));
        level.setBlock(mound, GrottoBlocks.LAIRS.get(w).get().defaultBlockState(), Block.UPDATE_ALL);
        GrottoTests.clearLairSpace(level, mound);
        var offering = GrottoItems.OFFERINGS.get(w).getId();
        h.assertTrue(LairMoundBlock.offer(level, mound, offering) == LairMoundBlock.Outcome.WOKE, w + " wakes");
        var woke = level.getEntitiesOfClass(GrottoBeetle.class, new AABB(mound).inflate(4), e -> mound.equals(e.mound()));
        h.assertTrue(woke.size() == 1, w + " rose once");
        woke.forEach(Entity::discard);
        h.assertTrue(!level.getBlockState(mound).getValue(LairMoundBlock.SPENT), w + "'s mound is ready again once it is taken away");
        h.assertTrue(LairMoundBlock.offer(level, mound, offering) == LairMoundBlock.Outcome.WOKE, w + " wakes again");
        level.setBlock(mound, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        level.getEntitiesOfClass(GrottoBeetle.class, new AABB(mound).inflate(4)).forEach(e -> e.kill(level));
        h.assertTrue(level.getBlockState(mound).isAir(), "a beetle whose mound was broken falls without growing it back");
        // the mound with something solid on it
        level.setBlock(mound, GrottoBlocks.LAIRS.get(w).get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(mound.above(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        h.assertTrue(LairMoundBlock.offer(level, mound, offering) == LairMoundBlock.Outcome.NONE, "a covered mound wakes nothing");
        h.assertTrue(!level.getBlockState(mound).getValue(LairMoundBlock.SPENT), "and stays ready");
        sweep(h);
        h.succeed();
    }

    // ---- every block ------------------------------------------------------------------------------------------------

    /** Every state of every block: placed, ticked, randomly ticked, its neighbours changed, broken with drops; every block
     *  that names a loot table has one. */
    static void everyBlockHandledEveryWay(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        level.getServer().setDifficulty(Difficulty.NORMAL, true);
        List<String> bad = new ArrayList<>();
        List<Block> blocks = BuiltInRegistries.BLOCK.stream().filter(b -> ours(BuiltInRegistries.BLOCK.getKey(b))).toList();
        h.assertTrue(blocks.size() > 30, "the blocks are there (" + blocks.size() + ")");
        int i = 0;
        for (Block block : blocks) {
            String id = BuiltInRegistries.BLOCK.getKey(block).getPath();
            var key = block.getLootTable();
            if (key.isPresent() && level.getServer().reloadableRegistries().getLootTable(key.get()) == LootTable.EMPTY
                    && !block.defaultBlockState().getFluidState().isSource())
                bad.add(id + " has no loot table " + key.get().identifier());
            List<BlockState> states = block.getStateDefinition().getPossibleStates();
            for (BlockState s : states.subList(0, Math.min(states.size(), 48))) {
                BlockPos at = h.absolutePos(new BlockPos(2 + (i % 14) * 2, 1, 2 + (i / 14 % 14) * 2));
                i++;
                level.setBlock(at.below(), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                level.setBlock(at.above(), Blocks.AIR.defaultBlockState(), 2);
                String what = id + " " + s;
                guard(bad, what + " placed", () -> level.setBlock(at, s, Block.UPDATE_ALL));
                guard(bad, what + " ticked", () -> { BlockState now = level.getBlockState(at); if (now.is(block)) now.tick(level, at, level.getRandom()); });
                guard(bad, what + " randomly ticked", () -> { BlockState now = level.getBlockState(at); if (now.is(block)) now.randomTick(level, at, level.getRandom()); });
                guard(bad, what + " neighbour changed", () -> { level.setBlock(at.below(), Blocks.DIRT.defaultBlockState(), Block.UPDATE_ALL); level.updateNeighborsAt(at.below(), Blocks.DIRT, null); });
                guard(bad, what + " broken", () -> level.destroyBlock(at, true, null, 512));
                guard(bad, what + " replaced", () -> { level.setBlock(at, s, 2); level.setBlock(at, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL); level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL); });
            }
        }
        sweep(h);
        report(h, bad, "blocks that broke");
        h.succeed();
    }

    // ---- every item -------------------------------------------------------------------------------------------------

    /** Every item used every way (on the air, on a block, on a mob, held, finished, let go), with a full and an empty
     *  pack, and saved and loaded after. Trackers are left out (they search far). */
    static void everyItemUsedEveryWay(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        level.getServer().setDifficulty(Difficulty.NORMAL, true);
        List<String> bad = new ArrayList<>();
        List<Item> items = BuiltInRegistries.ITEM.stream().filter(it -> ours(BuiltInRegistries.ITEM.getKey(it)))
                .filter(it -> !(it instanceof GrottoItems.TrackerItem)).toList();
        h.assertTrue(items.size() > 50, "the items are there (" + items.size() + ")");
        BlockPos floor = h.absolutePos(new BlockPos(16, 0, 16));
        var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        for (boolean full : new boolean[] {false, true}) {
            for (Item item : items) {
                String id = BuiltInRegistries.ITEM.getKey(item).getPath() + (full ? " (full pack)" : "");
                Pig pig = VerdureGameTests.prey(h, new Vec3(0, 0, 2));
                FakePlayer fp = VerdureGearTests.player(h, new Vec3(0, 0, -2), 0F, 90F);
                if (full) for (int s = 0; s < fp.getInventory().getContainerSize(); s++) fp.getInventory().setItem(s, new ItemStack(Items.DIRT, 64));
                ItemStack stack = new ItemStack(item, item.getDefaultMaxStackSize());
                fp.setItemInHand(InteractionHand.MAIN_HAND, stack);
                guard(bad, id + " used", () -> fp.getMainHandItem().use(level, fp, InteractionHand.MAIN_HAND));
                guard(bad, id + " held", () -> { for (int t = 0; t < 5; t++) fp.getMainHandItem().inventoryTick(level, fp, EquipmentSlot.MAINHAND); });
                guard(bad, id + " let go", () -> fp.getMainHandItem().releaseUsing(level, fp, 0));
                guard(bad, id + " finished", () -> fp.setItemInHand(InteractionHand.MAIN_HAND, fp.getMainHandItem().finishUsingItem(level, fp)));
                guard(bad, id + " used on a block", () -> {
                    ItemStack now = fp.getMainHandItem();
                    now.useOn(new UseOnContext(fp, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false)));
                });
                guard(bad, id + " used on a mob", () -> fp.getMainHandItem().interactLivingEntity(fp, pig, InteractionHand.MAIN_HAND));
                guard(bad, id + " saved and loaded", () -> {
                    ItemStack now = fp.getMainHandItem();
                    if (now.isEmpty()) return;
                    var tag = ItemStack.CODEC.encodeStart(ops, now).getOrThrow();
                    ItemStack back = ItemStack.CODEC.parse(ops, tag).getOrThrow();
                    if (!ItemStack.matches(now, back)) throw new IllegalStateException("came back as " + back);
                });
                fp.stopUsingItem();
                fp.getInventory().clearContent();
                for (Entity e : level.getEntities((Entity) null, arena(h).inflate(96), e -> e instanceof net.minecraft.world.entity.projectile.Projectile p && p.getOwner() == fp)) e.discard();
                sweep(h);
                level.setBlock(floor, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(floor.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        report(h, bad, "items that broke");
        h.succeed();
    }

    // ---- every mob on odd ground ------------------------------------------------------------------------------------

    enum Ground { WATER, LOW_CEILING, PILLAR, HOLE }

    /** Every mob, boss and grazer on the given ground for a while next to prey; none breaks, none ends up nowhere, and each
     *  saves and loads back as itself (as a chunk unloads and loads). */
    static void everyMobOnOddGround(GameTestHelper h, Ground ground) {
        ServerLevel level = h.getLevel();
        level.getServer().setDifficulty(Difficulty.NORMAL, true);
        List<EntityType<?>> types = BuiltInRegistries.ENTITY_TYPE.stream()
                .filter(t -> ours(BuiltInRegistries.ENTITY_TYPE.getKey(t)) && t.getCategory() != MobCategory.MISC).toList();
        for (int x = 0; x <= 32; x++) for (int z = 0; z <= 32; z++) {
            BlockPos col = h.absolutePos(new BlockPos(x, 0, z));
            switch (ground) {
                case WATER -> { for (int y = 1; y <= 3; y++) level.setBlock(col.above(y), Blocks.WATER.defaultBlockState(), 2); }
                case LOW_CEILING -> level.setBlock(col.above(3), Blocks.STONE.defaultBlockState(), 2);
                case PILLAR -> { level.setBlock(col, Blocks.AIR.defaultBlockState(), 2); }
                case HOLE -> { level.setBlock(col.above(1), Blocks.STONE.defaultBlockState(), 2); level.setBlock(col.above(2), Blocks.STONE.defaultBlockState(), 2); }
            }
        }
        List<Mob> mobs = new ArrayList<>();
        List<String> bad = new ArrayList<>();
        int i = 0;
        for (EntityType<?> t : types) {
            int cx = 3 + (i % 7) * 4, cz = 3 + (i / 7 % 7) * 4;
            i++;
            BlockPos cell = h.absolutePos(new BlockPos(cx, 0, cz));
            Vec3 at = Vec3.atBottomCenterOf(cell.above());
            switch (ground) {
                case PILLAR -> { level.setBlock(cell, Blocks.STONE.defaultBlockState(), 2); level.setBlock(cell.above(), Blocks.STONE.defaultBlockState(), 2); at = at.add(0, 1, 0); }
                case HOLE -> { level.setBlock(cell.above(1), Blocks.AIR.defaultBlockState(), 2); level.setBlock(cell.above(2), Blocks.AIR.defaultBlockState(), 2); }
                default -> { }
            }
            Entity e = t.create(level, EntitySpawnReason.COMMAND);
            if (!(e instanceof Mob m)) { if (e != null) e.discard(); continue; }
            m.snapTo(at.x, at.y, at.z, 0F, 0F);
            m.setPersistenceRequired();
            level.addFreshEntity(m);
            mobs.add(m);
        }
        Pig pig = VerdureGameTests.prey(h, new Vec3(0, 3, 0));
        pig.setInvulnerable(true);
        for (Mob m : mobs) if (!(m instanceof CaveGrazer)) m.setTarget(pig);
        h.runAfterDelay(100, () -> {
            for (Mob m : mobs) {
                String id = BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getPath() + " in " + ground;
                if (!Double.isFinite(m.getX()) || !Double.isFinite(m.getY()) || !Double.isFinite(m.getZ())) bad.add(id + " is nowhere: " + m.position());
                if (!Float.isFinite(m.getHealth())) bad.add(id + " has health " + m.getHealth());
                if (m.isRemoved() && m.getRemovalReason() != Entity.RemovalReason.KILLED) bad.add(id + " was taken away (" + m.getRemovalReason() + ")");
                if (m.isRemoved()) continue;
                guard(bad, id + " saved and loaded", () -> {
                    try (ProblemReporter.ScopedCollector r = new ProblemReporter.ScopedCollector(m.problemPath(), com.mojang.logging.LogUtils.getLogger())) {
                        TagValueOutput out = TagValueOutput.createWithContext(r, level.registryAccess());
                        m.save(out);
                        CompoundTag tag = out.buildResult();
                        Entity back = EntityType.create(TagValueInput.create(r, level.registryAccess(), tag), level, new net.minecraft.world.entity.EntitySpawnRequest(EntitySpawnReason.LOAD, false)).orElse(null);
                        if (back == null || back.getType() != m.getType()) throw new IllegalStateException("came back as " + back);
                        if (back instanceof WildBoss b && m instanceof WildBoss o && !b.ring().equals(o.ring())) throw new IllegalStateException("ring lost");
                        if (back instanceof Mob bm && Math.abs(bm.getHealth() - m.getHealth()) > 0.01F) throw new IllegalStateException("health " + m.getHealth() + " came back " + bm.getHealth());
                        back.discard();
                    }
                });
            }
            pig.setInvulnerable(false);
            sweep(h);
            report(h, bad, "mobs that broke on " + ground);
            h.succeed();
        });
    }
}
