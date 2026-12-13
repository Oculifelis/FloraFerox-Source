package com.floraferox;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** The Thawing Offering: used on a Frozen Cocoon, it wakes the Hoarfrost Bloom sleeping in it. */
public class ThawingOfferingItem extends Item {
    public ThawingOfferingItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!ctx.getLevel().getBlockState(ctx.getClickedPos()).is(VerdureBlocks.FROZEN_COCOON.get())) return InteractionResult.PASS;
        if (!(ctx.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        if (FrozenCocoonBlock.wake(level, ctx.getClickedPos()) == null) return InteractionResult.FAIL;
        if (ctx.getPlayer() == null || !ctx.getPlayer().getAbilities().instabuild) ctx.getItemInHand().shrink(1);
        return InteractionResult.SUCCESS_SERVER;
    }
}
