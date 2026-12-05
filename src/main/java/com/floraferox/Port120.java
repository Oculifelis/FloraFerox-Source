package com.floraferox;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.joml.Vector3f;

/** 1.20.1 stand-ins for calls the 26.1 game has and this one doesn't (docs/PORTING-1.20.1.md). */
public final class Port120 {
    private Port120() {}

    /** A dust colour from 0xRRGGBB, as 26.1's DustParticleOptions(int, float) reads it. */
    public static Vector3f dust(int rgb) {
        return new Vector3f((rgb >> 16 & 0xFF) / 255F, (rgb >> 8 & 0xFF) / 255F, (rgb & 0xFF) / 255F);
    }

    /** A fixed attribute modifier id: 1.20.1 keys modifiers by UUID where 26.1 uses a ResourceLocation. */
    public static UUID uuid(String path) {
        return UUID.nameUUIDFromBytes((FloraFerox.MODID + ":" + path).getBytes(StandardCharsets.UTF_8));
    }

    /** A list of positions saved as a long array. */
    public static void putPositions(CompoundTag out, String key, List<BlockPos> list) {
        long[] a = new long[list.size()];
        for (int i = 0; i < a.length; i++) a[i] = list.get(i).asLong();
        out.putLongArray(key, a);
    }

    public static List<BlockPos> positions(CompoundTag in, String key) {
        List<BlockPos> out = new ArrayList<>();
        for (long l : in.getLongArray(key)) out.add(BlockPos.of(l));
        return out;
    }

    /**
     * A test-arena position as 26.1 counts it. 1.20.1 places the template one block above the test's structure block
     * and counts relative positions from that block, so the template's floor row is y = 1 here, not y = 0.
     */
    public static BlockPos arena(int x, int y, int z) {
        return new BlockPos(x, y + 1, z);
    }

    private static final Field JUMPING = ObfuscationReflectionHelper.findField(LivingEntity.class, "f_20899_");

    /** Whether a rider holds jump (26.1's LivingEntity.isJumping). */
    public static boolean jumping(LivingEntity e) {
        try {
            return JUMPING.getBoolean(e);
        } catch (IllegalAccessException x) {
            return false;
        }
    }

    /** 26.1's LivingEntity.travelFlying: flies at these speeds in water, in lava and in air. */
    public static void travelFlying(LivingEntity e, Vec3 input, float inWater, float inLava, float speed) {
        if (e.isInWater()) {
            e.moveRelative(inWater, input);
            e.move(MoverType.SELF, e.getDeltaMovement());
            e.setDeltaMovement(e.getDeltaMovement().scale(0.8F));
        } else if (e.isInLava()) {
            e.moveRelative(inLava, input);
            e.move(MoverType.SELF, e.getDeltaMovement());
            e.setDeltaMovement(e.getDeltaMovement().scale(0.5));
        } else {
            e.moveRelative(speed, input);
            e.move(MoverType.SELF, e.getDeltaMovement());
            e.setDeltaMovement(e.getDeltaMovement().scale(0.91F));
        }
    }
}
