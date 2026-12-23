/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.utils.misc;

import com.google.gson.JsonObject;
import net.minecraft.nbt.CompoundTag;

public interface ISerializable<T> {
    CompoundTag toTag();

    T fromTag(CompoundTag tag);

    default JsonObject toJson() {
        CompoundTag tag = toTag();
        return tag == null ? null : NbtUtils.nbtToJson(tag);
    }

    @SuppressWarnings("unchecked")
    default T fromJson(JsonObject json) {
        if (json == null) return (T) this;
        return fromTag(NbtUtils.jsonToNbt(json));
    }
}
