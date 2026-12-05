package com.floraferox;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** The 1.20.1 stand-in for 26.1's CompoundTag.getXOr(key, default): the value, or the default when the key is missing. */
public final class NbtOr {
    private NbtOr() { }

    public static int intOr(CompoundTag t, String k, int d) { return t.contains(k, Tag.TAG_ANY_NUMERIC) ? t.getInt(k) : d; }

    public static boolean boolOr(CompoundTag t, String k, boolean d) { return t.contains(k, Tag.TAG_ANY_NUMERIC) ? t.getBoolean(k) : d; }

    public static String stringOr(CompoundTag t, String k, String d) { return t.contains(k, Tag.TAG_STRING) ? t.getString(k) : d; }

    public static float floatOr(CompoundTag t, String k, float d) { return t.contains(k, Tag.TAG_ANY_NUMERIC) ? t.getFloat(k) : d; }

    public static double doubleOr(CompoundTag t, String k, double d) { return t.contains(k, Tag.TAG_ANY_NUMERIC) ? t.getDouble(k) : d; }

    public static long longOr(CompoundTag t, String k, long d) { return t.contains(k, Tag.TAG_ANY_NUMERIC) ? t.getLong(k) : d; }
}
