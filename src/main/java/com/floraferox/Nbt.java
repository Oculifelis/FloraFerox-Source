package com.floraferox;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

import java.util.Optional;

/** CompoundTag reads with defaults, the 1.21.1 stand-in for the newer ValueInput/ValueOutput calls. */
public final class Nbt {
    private Nbt() {}

    public static int getIntOr(CompoundTag t, String k, int d) { return t.contains(k) ? t.getInt(k) : d; }
    public static boolean getBooleanOr(CompoundTag t, String k, boolean d) { return t.contains(k) ? t.getBoolean(k) : d; }
    public static String getStringOr(CompoundTag t, String k, String d) { return t.contains(k) ? t.getString(k) : d; }
    public static double getDoubleOr(CompoundTag t, String k, double d) { return t.contains(k) ? t.getDouble(k) : d; }
    public static float getFloatOr(CompoundTag t, String k, float d) { return t.contains(k) ? t.getFloat(k) : d; }
    public static long getLongOr(CompoundTag t, String k, long d) { return t.contains(k) ? t.getLong(k) : d; }
    public static Optional<Long> getLong(CompoundTag t, String k) { return t.contains(k) ? Optional.of(t.getLong(k)) : Optional.empty(); }

    public static <T> void store(CompoundTag t, String k, Codec<T> codec, T value) {
        codec.encodeStart(NbtOps.INSTANCE, value).result().ifPresent(v -> t.put(k, v));
    }

    public static <T> Optional<T> read(CompoundTag t, String k, Codec<T> codec) {
        if (!t.contains(k)) return Optional.empty();
        return codec.parse(NbtOps.INSTANCE, t.get(k)).result();
    }
}
