package de.nike.extramodules2.utils;

import net.minecraft.nbt.CompoundTag;

public class NBTUtil {

    public static boolean getBooleanOrDefault(CompoundTag nbt, String tag, boolean def) {
        if(!nbt.contains(tag)) return def;
        return nbt.getBoolean(tag);
    }

}
