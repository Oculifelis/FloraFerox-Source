package com.floraferox;

import com.floraferox.VerdureRules.Wild;
import com.fundamentum.bossbag.BagDef;
import com.fundamentum.bossbag.BossBags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The deep grottoes (docs/DESIGN.md section 18): the three bosses spawn, an offering wakes each from its lair mound and a
 * cleared mound regrows only with another, each boss's bag reads its own loot, and bone meal grows a flower's tree.
 */
final class GrottoTests {
    private GrottoTests() { }

    static final List<Wild> BOSSES = List.of(Wild.TUBERHORN, Wild.BLOOMBACK, Wild.SNAREMAW);

    /** Each boss spawns as a grotto beetle with a bag entry. */
    static void bossesSpawn(GameTestHelper h) {
        for (Wild w : BOSSES) {
            WildMob m = VerdureGameTests.spawn(h, VerdureEntities.wild(w), Vec3.ZERO);
            h.assertTrue(m instanceof GrottoBeetle, w + " is a grotto beetle");
            h.assertTrue(m.isAlive() && m.getHealth() > 0, w + " is alive");
            h.assertTrue(GrottoData.lair(FloraFerox.id(w.id)) != null, w + " has a grotto_lairs entry");
            m.discard();
        }
        h.succeed();
    }

    /** The right offering wakes the boss and spends the mound; a cleared mound regrows only with another offering. */
    static void offeringWakesTheBoss(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        level.getServer().setDifficulty(Difficulty.NORMAL, true);
        for (int i = 0; i < BOSSES.size(); i++) {
            Wild w = BOSSES.get(i);
            BlockPos at = h.absolutePos(new BlockPos(6 + i * 10, 0, 16));
            LairMoundBlock mound = GrottoBlocks.LAIRS.get(w).get();
            level.setBlock(at, mound.defaultBlockState(), Block.UPDATE_ALL);
            clearLairSpace(level, at);
            Identifier right = GrottoItems.OFFERINGS.get(w).getId();
            Identifier wrong = GrottoItems.OFFERINGS.get(BOSSES.get((i + 1) % BOSSES.size())).getId();
            h.assertTrue(right.equals(LairMoundBlock.offeringOf(mound)), w + "'s mound takes " + right);
            h.assertTrue(LairMoundBlock.offer(level, at, wrong) == LairMoundBlock.Outcome.NONE, w + "'s mound ignores another boss's offering");
            h.assertTrue(LairMoundBlock.fits(level, at, w), w + " fits in the cleared space");
            BlockPos wall = at.offset(1, 1, 0);
            level.setBlock(wall, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            h.assertTrue(!LairMoundBlock.fits(level, at, w), w + " does not fit beside the wall");
            h.assertTrue(LairMoundBlock.offer(level, at, right) == LairMoundBlock.Outcome.NONE
                    && !level.getBlockState(at).getValue(LairMoundBlock.SPENT), w + " does not wake or spend the mound into rock");
            level.setBlock(wall, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            h.assertTrue(LairMoundBlock.offer(level, at, right) == LairMoundBlock.Outcome.WOKE, w + " wakes to its offering");
            h.assertTrue(level.getBlockState(at).getValue(LairMoundBlock.SPENT), w + "'s mound is spent");
            var woke = level.getEntitiesOfClass(GrottoBeetle.class, new AABB(at).inflate(4), b -> b.profile == w && at.equals(b.mound()));
            h.assertTrue(woke.size() == 1, w + " rose from its mound, found " + woke.size());
            h.assertTrue(LairMoundBlock.offer(level, at, right) == LairMoundBlock.Outcome.NONE, w + "'s mound takes nothing while it lives");
            woke.forEach(b -> b.kill(level));
            BlockState spent = level.getBlockState(at);
            spent.randomTick(level, at, level.getRandom());
            h.assertTrue(level.getBlockState(at).getValue(LairMoundBlock.SPENT), w + "'s cleared mound does not regrow by itself");
            h.assertTrue(LairMoundBlock.offer(level, at, right) == LairMoundBlock.Outcome.REGROWING, w + "'s cleared mound starts regrowing on an offering");
            h.assertTrue(level.getBlockState(at).getValue(LairMoundBlock.REGROWING), w + "'s mound is regrowing");
            h.assertTrue(level.getBlockTicks().hasScheduledTick(at, mound), w + "'s mound has its regrow scheduled");
            level.getBlockState(at).tick(level, at, level.getRandom());
            BlockState ready = level.getBlockState(at);
            h.assertTrue(!ready.getValue(LairMoundBlock.SPENT) && !ready.getValue(LairMoundBlock.REGROWING), w + "'s mound is ready again");
            level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        h.succeed();
    }

    // Leave room for the largest grotto boss in tests that expect a clear spawn.
    static void clearLairSpace(ServerLevel level, BlockPos mound) {
        for (BlockPos p : BlockPos.betweenClosed(mound.offset(-2, 1, -2), mound.offset(2, 3, 2))) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    /** Each boss's bag entry reads its own loot table, which gives its trophy material; a bag names its boss. */
    static void bagsHoldTheirSpoils(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        for (Wild w : BOSSES) {
            var type = VerdureEntities.wild(w);
            BagDef def = BossBags.def(type);
            h.assertTrue(def != null, w + " has a boss_bags entry");
            h.assertTrue(FloraFerox.id("entities/" + w.id).equals(def.lootTable()), w + "'s bag reads entities/" + w.id + ", not " + def.lootTable());
            ItemStack bag = BossBags.bag(type, 0);
            h.assertTrue(BossBags.boss(bag) == type, w + "'s bag names its boss");
            WildMob m = VerdureGameTests.spawn(h, type, Vec3.ZERO);
            Item material = GrottoItems.MATERIALS.get(w).get();
            LootTable table = level.getServer().reloadableRegistries().getLootTable(m.getLootTable().orElseThrow());
            for (int i = 0; i < 20; i++) {
                LootParams p = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, m).withParameter(LootContextParams.ORIGIN, m.position())
                        .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic()).create(LootContextParamSets.ENTITY);
                int n = table.getRandomItems(p).stream().filter(d -> d.is(material)).mapToInt(ItemStack::getCount).sum();
                h.assertTrue(n >= 1, w + "'s loot always gives " + BuiltInRegistries.ITEM.getKey(material) + ", got " + n);
            }
            m.discard();
        }
        h.succeed();
    }

    /** Bone meal on a flower with a flower_trees entry grows its tree; a flower with none takes no bone meal. */
    static void boneMealGrowsTheTree(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        List<Block> flowers = List.of(GrottoBlocks.BLOOMSTAR.get(), GrottoBlocks.LANTERNCUP.get(), GrottoBlocks.GROTTO_FOXGLOVE.get());
        for (int i = 0; i < flowers.size(); i++) {
            Block flower = flowers.get(i);
            Identifier id = BuiltInRegistries.BLOCK.getKey(flower);
            h.assertTrue(GrottoData.tree(id) != null, id + " has a flower_trees entry");
            BlockPos at = h.absolutePos(new BlockPos(6 + i * 10, 1, 6));
            for (int dy = 0; dy < 20; dy++) for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++)
                level.setBlock(at.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(at.below(), Blocks.MOSS_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
            BlockState state = flower.defaultBlockState();
            if (flower instanceof GrottoFlowerBlock.Tall) {
                level.setBlock(at, state.setValue(GrottoFlowerBlock.Tall.HALF, DoubleBlockHalf.LOWER), Block.UPDATE_ALL);
                level.setBlock(at.above(), state.setValue(GrottoFlowerBlock.Tall.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
                state = level.getBlockState(at);
            } else {
                level.setBlock(at, state, Block.UPDATE_ALL);
            }
            BonemealableBlock b = (BonemealableBlock) flower;
            h.assertTrue(b.isValidBonemealTarget(level, at, state, net.minecraft.world.level.block.BonemealSource.INTERACTION), id + " takes bone meal");
            b.performBonemeal(level, level.getRandom(), at, state, net.minecraft.world.level.block.BonemealSource.INTERACTION);
            h.assertTrue(level.getBlockState(at).is(GrottoBlocks.FLOWER_STALK.get()), id + " grew its tree's stalk, found " + level.getBlockState(at));
        }
        BlockPos lily = h.absolutePos(new BlockPos(16, 1, 26));
        level.setBlock(lily.below(), Blocks.MOSS_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(lily, GrottoBlocks.GROTTO_LILY.get().defaultBlockState(), Block.UPDATE_ALL);
        h.assertTrue(!(GrottoBlocks.GROTTO_LILY.get() instanceof BonemealableBlock bb) || !bb.isValidBonemealTarget(level, lily, level.getBlockState(lily), net.minecraft.world.level.block.BonemealSource.INTERACTION),
                "a flower with no flower_trees entry takes no bone meal");
        h.succeed();
    }
}
