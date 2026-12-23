/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.utils;

import com.google.gson.JsonObject;
import meteordevelopment.meteorclient.utils.misc.ISerializable;
import meteordevelopment.meteorclient.utils.misc.NbtUtils;
import net.minecraft.nbt.CompoundTag;

public class WindowConfig implements ISerializable<WindowConfig> {
    public boolean expanded = true;
    public double x = -1;
    public double y = -1;

    // Saving

    @Override
    public CompoundTag toTag() {
        return NbtUtils.jsonToNbt(toJson());
    }

    @Override
    public WindowConfig fromTag(CompoundTag tag) {
        return fromJson(NbtUtils.nbtToJson(tag));
    }

    @Override
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("expanded", expanded);
        json.addProperty("x", x);
        json.addProperty("y", y);
        return json;
    }

    @Override
    public WindowConfig fromJson(JsonObject json) {
        if (json == null) return this;
        if (json.has("expanded")) expanded = json.get("expanded").getAsBoolean();
        if (json.has("x")) x = json.get("x").getAsDouble();
        if (json.has("y")) y = json.get("y").getAsDouble();
        return this;
    }
}
