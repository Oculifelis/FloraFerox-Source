package com.floraferox;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Briar King's brambles (docs/DESIGN.md section 15.2): the wall round his court and the thorn walls he raises in it.
 * Like a berry bush, but thicker: what pushes through is slowed hard and pricked; the King and his court walk it freely.
 */
public class BriarBrambleBlock extends Block {

    public BriarBrambleBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!(entity instanceof LivingEntity) || entity instanceof BriarKing || entity instanceof WildMob w && w.profile == VerdureRules.Wild.ROOT_GRUB) return;
        entity.makeStuckInBlock(state, new Vec3(0.5, 0.6, 0.5));
        if (level instanceof ServerLevel server) {
            Vec3 moved = new Vec3(entity.getX() - entity.xOld, entity.getY() - entity.yOld, entity.getZ() - entity.zOld);
            if (moved.horizontalDistanceSqr() > 0 && server.getGameTime() % 10 == 0) entity.hurt(level.damageSources().sweetBerryBush(), 2.0F);
        }
    }
}
