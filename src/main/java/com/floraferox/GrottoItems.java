package com.floraferox;

import com.floraferox.VerdureRules.Wild;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * The deep grottoes' items (docs/DESIGN.md section 18): block items for GrottoBlocks, the bog water bucket, each boss's
 * offering, tracker and trophy material. Registered on VerdureItems' register, so the creative tab lists them.
 */
public final class GrottoItems {
    private GrottoItems() { }

    static final DeferredRegister<Item> ITEMS = VerdureItems.ITEMS;

    public static final RegistryObject<BucketItem> BOG_WATER_BUCKET = VerdureItems.registerItem("bog_water_bucket",
            p -> new BucketItem(GrottoBlocks.BOG_WATER, p.craftRemainder(Items.BUCKET).stacksTo(1)));

    static {
        for (RegistryObject<? extends Block> b : java.util.List.<RegistryObject<? extends Block>>of(GrottoBlocks.YAM_LOG, GrottoBlocks.YAM_WOOD_BLOCK,
                GrottoBlocks.STRIPPED_YAM_LOG, GrottoBlocks.STRIPPED_YAM_WOOD, GrottoBlocks.YAM_PLANKS, GrottoBlocks.YAM_STAIRS, GrottoBlocks.YAM_SLAB,
                GrottoBlocks.YAM_FENCE, GrottoBlocks.YAM_FENCE_GATE, GrottoBlocks.YAM_TRAPDOOR, GrottoBlocks.YAM_BUTTON, GrottoBlocks.YAM_PRESSURE_PLATE,
                GrottoBlocks.YAM_SAPLING, GrottoBlocks.YAM_LEAVES,
                GrottoBlocks.BLOOMSTAR, GrottoBlocks.LANTERNCUP, GrottoBlocks.GROTTO_LILY, GrottoBlocks.POLLEN_TUFT, GrottoBlocks.FLOWER_STALK,
                GrottoBlocks.BLOOMSTAR_PETALS, GrottoBlocks.LANTERNCUP_PETALS, GrottoBlocks.FOXGLOVE_PETALS, GrottoBlocks.POLLEN_BLOCK,
                GrottoBlocks.BLOOMSTAR_PETAL_SHINGLES, GrottoBlocks.LANTERNCUP_PETAL_SHINGLES, GrottoBlocks.FOXGLOVE_PETAL_SHINGLES,
                GrottoBlocks.BOG_SUNDEW, GrottoBlocks.BOG_REED, GrottoBlocks.PITCHER_SPROUT))
            VerdureItems.registerSimpleBlockItem(b);
        for (RegistryObject<LairMoundBlock> b : GrottoBlocks.LAIRS.values()) VerdureItems.registerSimpleBlockItem(b);
    }

    public static final RegistryObject<DoubleHighBlockItem> YAM_DOOR = VerdureItems.registerItem("yam_door",
            p -> new DoubleHighBlockItem(GrottoBlocks.YAM_DOOR.get(), p));
    public static final RegistryObject<DoubleHighBlockItem> GROTTO_FOXGLOVE = VerdureItems.registerItem("grotto_foxglove",
            p -> new DoubleHighBlockItem(GrottoBlocks.GROTTO_FOXGLOVE.get(), p));

    /** Each boss's offering (laid on its lair mound), tracker (points to its grotto) and trophy material (in its bag). */
    public static final Map<Wild, RegistryObject<OfferingItem>> OFFERINGS = new EnumMap<>(Wild.class);
    public static final Map<Wild, RegistryObject<TrackerItem>> TRACKERS = new EnumMap<>(Wild.class);
    public static final Map<Wild, RegistryObject<Item>> MATERIALS = new EnumMap<>(Wild.class);
    static {
        String[][] names = {{"rooted_offering", "tuberhorn_horn"}, {"blossom_offering", "bloomback_petal"}, {"bog_offering", "snaremaw_fang"}};
        Wild[] bosses = {Wild.TUBERHORN, Wild.BLOOMBACK, Wild.SNAREMAW};
        for (int i = 0; i < 3; i++) {
            Wild w = bosses[i];
            OFFERINGS.put(w, VerdureItems.registerItem(names[i][0], OfferingItem::new, () -> new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
            TRACKERS.put(w, VerdureItems.registerItem(w.id + "_tracker", p -> new TrackerItem(p, w), () -> new Item.Properties().stacksTo(1)));
            MATERIALS.put(w, VerdureItems.registerItem(names[i][1], Item::new, () -> new Item.Properties().rarity(Rarity.RARE)));
        }
    }

    /** Runs the static registration (FloraFerox's constructor, before the registers are handed to the bus). */
    static void init() { }

    /**
     * A boss's offering. Laid on a lair mound whose grotto_lairs entry names this item, it wakes that boss (on a ready
     * mound) or starts the mound regrowing (on a cleared one), and is spent. Anywhere else it does nothing.
     */
    public static class OfferingItem extends Item {
        public OfferingItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult useOn(UseOnContext ctx) {
            if (!(ctx.getLevel().getBlockState(ctx.getClickedPos()).getBlock() instanceof LairMoundBlock)) return InteractionResult.PASS;
            if (!(ctx.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
            LairMoundBlock.Outcome o = LairMoundBlock.offer(level, ctx.getClickedPos(), BuiltInRegistries.ITEM.getKey(this));
            if (o == LairMoundBlock.Outcome.NONE) return InteractionResult.FAIL;
            if (ctx.getPlayer() != null) ctx.getPlayer().displayClientMessage(Component.translatable(o == LairMoundBlock.Outcome.WOKE
                    ? "message.floraferox.lair_woke" : "message.floraferox.lair_regrowing"), true);
            if (ctx.getPlayer() == null || !ctx.getPlayer().getAbilities().instabuild) ctx.getItemInHand().shrink(1);
            return InteractionResult.CONSUME;
        }
    }

    /**
     * A boss's tracker: used, it names how far and which way the nearest grotto of its boss's lair biome lies (from the
     * grotto_lairs entry), then rests for a few seconds.
     */
    public static class TrackerItem extends Item {
        /** How far it searches, in blocks, and how long it rests after a use, in ticks. */
        public static final int RADIUS = 3200, REST = 100;
        private final Wild boss;

        public TrackerItem(Properties properties, Wild boss) {
            super(properties);
            this.boss = boss;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!(level instanceof ServerLevel server)) return InteractionResultHolder.success(stack);
            player.getCooldowns().addCooldown(this, REST);
            GrottoData.Lair lair = GrottoData.lair(FloraFerox.id(boss.id));
            BlockPos at = player.blockPosition();
            var found = lair == null ? null : server.findClosestBiome3d(b -> b.is(lair.biome()), at, RADIUS, 32, 64);
            if (found == null) {
                player.displayClientMessage(Component.translatable("message.floraferox.tracker_none"), true);
                return InteractionResultHolder.consume(stack);
            }
            BlockPos to = found.getFirst();
            int dx = to.getX() - at.getX(), dz = to.getZ() - at.getZ();
            int dist = (int) Math.sqrt((double) dx * dx + (double) dz * dz);
            player.displayClientMessage(Component.translatable("message.floraferox.tracker_found", dist,
                    Component.translatable("direction.floraferox." + direction(dx, dz)), to.getY()), true);
            return InteractionResultHolder.consume(stack);
        }

        /** One of eight compass points for a horizontal offset (north is -z). */
        static String direction(int dx, int dz) {
            if (dx == 0 && dz == 0) return "here";
            double a = Math.toDegrees(Math.atan2(dx, -dz));
            String[] points = {"north", "northeast", "east", "southeast", "south", "southwest", "west", "northwest"};
            return points[(int) Math.floorMod(Math.round(a / 45.0), 8L)];
        }
    }
}
