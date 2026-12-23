/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.utils.misc;

import meteordevelopment.meteorclient.mc.Nbt;

import meteordevelopment.meteorclient.mc.Vanilla;

import it.unimi.dsi.fastutil.io.FastByteArrayInputStream;
import it.unimi.dsi.fastutil.io.FastByteArrayOutputStream;
import meteordevelopment.meteorclient.MeteorClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import net.minecraft.nbt.*;

import java.util.*;
import org.jspecify.annotations.Nullable;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class NbtUtils {
    public static <T extends ISerializable<?>> ListTag listToTag(Iterable<T> list) {
        ListTag tag = new ListTag();
        for (T item : list) tag.add(item.toTag());
        return tag;
    }

    public static <T extends ISerializable<?>> JsonArray listToJson(Iterable<T> list) {
        JsonArray arr = new JsonArray();
        for (T item : list) {
            JsonObject json = item.toJson();
            if (json != null) arr.add(json);
        }
        return arr;
    }

    public static <T> List<T> listFromTag(ListTag tag, ToValue<T> toItem) {
        List<T> list = new ArrayList<>(tag.size());
        for (Tag itemTag : tag) {
            T value = toItem.toValue(itemTag);
            if (value != null) list.add(value);
        }
        return list;
    }

    public static <K, V extends ISerializable<?>> CompoundTag mapToTag(Map<K, V> map) {
        CompoundTag tag = new CompoundTag();
        for (var entry : map.entrySet()) tag.put(entry.getKey().toString(), entry.getValue().toTag());
        return tag;
    }

    public static <K, V> Map<K, V> mapFromTag(CompoundTag tag, ToKey<K> toKey, ToValue<V> toValue) {
        Map<K, V> map = HashMap.newHashMap(tag.size());
        for (String key : Nbt.keys(tag)) map.put(toKey.toKey(key), toValue.toValue(tag.get(key)));
        return map;
    }

    public static boolean toClipboard(ISerializable<?> serializable) {
        String preClipboard = mc.keyboardHandler.getClipboard();
        try {
            JsonObject json = serializable.toJson();
            if (json == null) json = nbtToJson(serializable.toTag());
            mc.keyboardHandler.setClipboard(json.toString());
            return true;
        } catch (Exception e) {
            MeteorClient.LOG.error("Error copying JSON to clipboard!", e);
            mc.keyboardHandler.setClipboard(preClipboard);
            return false;
        }
    }

    public static boolean toClipboard(CompoundTag tag) {
        String preClipboard = mc.keyboardHandler.getClipboard();
        try {
            mc.keyboardHandler.setClipboard(nbtToJson(tag).toString());
            return true;
        } catch (Exception e) {
            MeteorClient.LOG.error("Error copying NBT/JSON to clipboard!", e);
            mc.keyboardHandler.setClipboard(preClipboard);
            return false;
        }
    }

    public static boolean fromClipboard(ISerializable<?> serializable) {
        try {
            String clip = mc.keyboardHandler.getClipboard().trim();
            // JSON format (new)
            if (clip.startsWith("{")) {
                JsonObject json = JsonParser.parseString(clip).getAsJsonObject();
                JsonObject sourceJson = serializable.toJson();
                if (sourceJson == null) sourceJson = nbtToJson(serializable.toTag());
                for (String key : sourceJson.keySet()) {
                    if (!json.has(key)) return false;
                }
                serializable.fromJson(json);
                return true;
            }

            // Legacy base64 compressed NBT
            CompoundTag tag = fromClipboardLegacyNbt(clip);
            if (tag == null) return false;

            CompoundTag sourceTag = serializable.toTag();
            for (String key : Nbt.keys(sourceTag)) {
                if (!tag.contains(key)) return false;
            }

            serializable.fromTag(tag);
            return true;
        } catch (Exception e) {
            MeteorClient.LOG.error("Invalid clipboard data pasted!", e);
            return false;
        }
    }

    public static @Nullable CompoundTag fromClipboard() {
        try {
            String clip = mc.keyboardHandler.getClipboard().trim();
            if (clip.startsWith("{")) {
                return jsonToNbt(JsonParser.parseString(clip).getAsJsonObject());
            }
            return fromClipboardLegacyNbt(clip);
        } catch (Exception e) {
            MeteorClient.LOG.error("Invalid clipboard data pasted!", e);
            return null;
        }
    }

    private static @Nullable CompoundTag fromClipboardLegacyNbt(String clip) {
        try {
            byte[] data = Base64.getDecoder().decode(clip);
            var bis = new FastByteArrayInputStream(data);
            return NbtIo.readCompressed(bis, NbtAccounter.unlimitedHeap());
        } catch (Exception e) {
            return null;
        }
    }


    // JSON bridge (delegates to NbtJsonBridge)

    public static JsonObject nbtToJson(CompoundTag tag) {
        return NbtJsonBridge.nbtToJson(tag);
    }

    public static CompoundTag jsonToNbt(JsonObject json) {
        return NbtJsonBridge.jsonToNbt(json);
    }
    public interface ToKey<T> {
        T toKey(String string);
    }

    public interface ToValue<T> {
        T toValue(Tag tag);
    }
}
