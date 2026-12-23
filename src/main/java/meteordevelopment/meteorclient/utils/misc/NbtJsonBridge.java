/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.utils.misc;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import meteordevelopment.meteorclient.mc.Nbt;
import net.minecraft.nbt.*;

import java.util.Map;

/** Bridge between legacy NBT and JSON representations. */
public final class NbtJsonBridge {
    private NbtJsonBridge() {}

    public static JsonObject nbtToJson(CompoundTag tag) {
        JsonObject json = new JsonObject();
        if (tag == null) return json;
        for (String key : Nbt.keys(tag)) {
            Tag value = tag.get(key);
            if (value != null) json.add(key, nbtToJsonElement(value));
        }
        return json;
    }

    public static CompoundTag jsonToNbt(JsonObject json) {
        CompoundTag tag = new CompoundTag();
        if (json == null) return tag;
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            Tag nbt = jsonElementToNbt(entry.getValue());
            if (nbt != null) tag.put(entry.getKey(), nbt);
        }
        return tag;
    }

    private static JsonElement nbtToJsonElement(Tag tag) {
        if (tag instanceof CompoundTag c) return nbtToJson(c);
        if (tag instanceof ListTag list) {
            JsonArray arr = new JsonArray();
            for (Tag t : list) arr.add(nbtToJsonElement(t));
            return arr;
        }
        if (tag instanceof StringTag s) return new JsonPrimitive(s.value());
        if (tag instanceof IntTag v) return new JsonPrimitive(v.intValue());
        if (tag instanceof LongTag v) return new JsonPrimitive(v.longValue());
        if (tag instanceof DoubleTag v) return new JsonPrimitive(v.doubleValue());
        if (tag instanceof FloatTag v) return new JsonPrimitive(v.floatValue());
        if (tag instanceof ShortTag v) return new JsonPrimitive(v.shortValue());
        if (tag instanceof ByteTag v) return new JsonPrimitive(v.byteValue());
        if (tag instanceof IntArrayTag v) {
            JsonArray arr = new JsonArray();
            for (int i : v.getAsIntArray()) arr.add(i);
            return arr;
        }
        if (tag instanceof LongArrayTag v) {
            JsonArray arr = new JsonArray();
            for (long i : v.getAsLongArray()) arr.add(i);
            return arr;
        }
        if (tag instanceof ByteArrayTag v) {
            JsonArray arr = new JsonArray();
            for (byte b : v.getAsByteArray()) arr.add(b);
            return arr;
        }
        if (tag instanceof EndTag) return JsonNull.INSTANCE;
        return new JsonPrimitive(tag.toString());
    }

    private static Tag jsonElementToNbt(JsonElement el) {
        if (el == null || el.isJsonNull()) return null;
        if (el.isJsonObject()) return jsonToNbt(el.getAsJsonObject());
        if (el.isJsonArray()) {
            ListTag list = new ListTag();
            for (JsonElement e : el.getAsJsonArray()) {
                Tag t = jsonElementToNbt(e);
                if (t != null) list.add(t);
            }
            return list;
        }
        if (el.isJsonPrimitive()) {
            JsonPrimitive p = el.getAsJsonPrimitive();
            if (p.isBoolean()) return ByteTag.valueOf(p.getAsBoolean());
            if (p.isString()) return StringTag.valueOf(p.getAsString());
            if (p.isNumber()) {
                Number n = p.getAsNumber();
                double d = n.doubleValue();
                if (Double.isFinite(d) && d == Math.rint(d)) {
                    long l = n.longValue();
                    if (l >= Integer.MIN_VALUE && l <= Integer.MAX_VALUE) return IntTag.valueOf((int) l);
                    return LongTag.valueOf(l);
                }
                return DoubleTag.valueOf(d);
            }
        }
        return StringTag.valueOf(el.toString());
    }
}
