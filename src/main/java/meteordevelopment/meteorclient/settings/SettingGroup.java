/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.settings;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import meteordevelopment.meteorclient.mc.Nbt;

import meteordevelopment.meteorclient.utils.misc.ISerializable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class SettingGroup implements ISerializable<SettingGroup>, Iterable<Setting<?>> {
    public final String name;
    public boolean sectionExpanded;

    final List<Setting<?>> settings = new ArrayList<>(1);

    SettingGroup(String name, boolean sectionExpanded) {
        this.name = name;
        this.sectionExpanded = sectionExpanded;
    }

    public Setting<?> get(String name) {
        for (Setting<?> setting : this) {
            if (setting.name.equals(name)) return setting;
        }

        return null;
    }

    public <T extends Setting<?>> T add(T setting) {
        settings.add(setting);

        return setting;
    }

    public Setting<?> getByIndex(int index) {
        return settings.get(index);
    }

    public boolean wasChanged() {
        for (Setting<?> setting : settings) {
            if (setting.wasChanged()) return true;
        }
        return false;
    }

    @Override
    public @NonNull Iterator<Setting<?>> iterator() {
        return settings.iterator();
    }

    @Override
    public CompoundTag toTag() { return meteordevelopment.meteorclient.utils.misc.NbtUtils.jsonToNbt(toJson()); }

    @Override
    public SettingGroup fromTag(CompoundTag tag) { return fromJson(meteordevelopment.meteorclient.utils.misc.NbtUtils.nbtToJson(tag)); }

    @Override
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("name", name);
        json.addProperty("sectionExpanded", sectionExpanded);

        JsonArray settingsJson = new JsonArray();
        for (Setting<?> setting : this) {
            if (setting.wasChanged()) {
                JsonObject s = setting.toJson();
                if (s != null) settingsJson.add(s);
            }
        }
        if (!settingsJson.isEmpty()) json.add("settings", settingsJson);
        return json;
    }

    @Override
    public SettingGroup fromJson(JsonObject json) {
        if (json == null) return this;
        sectionExpanded = json.has("sectionExpanded") && json.get("sectionExpanded").getAsBoolean();

        if (!json.has("settings") || !json.get("settings").isJsonArray()) return this;
        JsonArray settingsJson = json.getAsJsonArray("settings");
        for (JsonElement el : settingsJson) {
            if (!el.isJsonObject()) continue;
            JsonObject settingJson = el.getAsJsonObject();
            String settingName = settingJson.has("name") ? settingJson.get("name").getAsString() : "";
            Setting<?> setting = get(settingName);
            if (setting != null) setting.fromJson(settingJson);
        }

        return this;
    }
}
