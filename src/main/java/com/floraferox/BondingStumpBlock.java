package com.floraferox;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 1.24: the Bonding Stump. Used with a mount saddle while a tamed mount stands near, it turns the mount into its bond (MountRules). */
public class BondingStumpBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 12, 15);

    public BondingStumpBlock(Properties properties) {
        super(properties);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    /** A saddle in hand bonds with it; anything else asks the stump what it needs. */
    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            if (VerdureConfig.on("mobs.mounts")) MountRules.bondAt(server, pos, player, held.is(MountRules.SADDLES) ? held : ItemStack.EMPTY);
            else player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.floraferox.switched_off"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Bonds a mount here, unless the mounts are switched off in the common config. */
    private static void bond(ServerLevel server, BlockPos pos, Player player, ItemStack stack) {
        if (VerdureConfig.on("mobs.mounts")) MountRules.bondAt(server, pos, player, stack);
        else player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.floraferox.switched_off"), true);
    }
}
