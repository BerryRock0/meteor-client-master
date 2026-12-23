/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.profiles;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import meteordevelopment.meteorclient.mc.Nbt;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.game.GameJoinedEvent;
import meteordevelopment.meteorclient.systems.System;
import meteordevelopment.meteorclient.systems.Systems;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.NbtUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.nbt.CompoundTag;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class Profiles extends System<Profiles> implements Iterable<Profile> {
    public static final File FOLDER = new File(MeteorClient.FOLDER, "profiles");

    private List<Profile> profiles = new ArrayList<>();

    public Profiles() {
        super("profiles");
    }

    public static Profiles get() {
        return Systems.get(Profiles.class);
    }

    public void add(Profile profile) {
        if (!profiles.contains(profile)) profiles.add(profile);
        profile.save();
        save();
    }

    public void remove(Profile profile) {
        if (profiles.remove(profile)) profile.delete();
        save();
    }

    public Profile get(String name) {
        for (Profile profile : this) {
            if (profile.name.get().equalsIgnoreCase(name)) {
                return profile;
            }
        }

        return null;
    }

    public List<Profile> getAll() {
        return profiles;
    }

    @Override
    public File getFile() {
        return new File(FOLDER, "profiles.json");
    }

    @EventHandler
    private void onGameJoined(GameJoinedEvent event) {
        for (Profile profile : this) {
            if (profile.loadOnJoin.get().contains(Utils.getWorldName())) {
                profile.load();
            }
        }
    }

    public boolean isEmpty() {
        return profiles.isEmpty();
    }

    @Override
    public @NonNull Iterator<Profile> iterator() {
        return profiles.iterator();
    }

    @Override
    public CompoundTag toTag() { return meteordevelopment.meteorclient.utils.misc.NbtUtils.jsonToNbt(toJson()); }

    @Override
    public Profiles fromTag(CompoundTag tag) { return fromJson(meteordevelopment.meteorclient.utils.misc.NbtUtils.nbtToJson(tag)); }

    @Override
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        JsonArray arr = new JsonArray();
        for (Profile profile : profiles) {
            JsonObject p = profile.toJson();
            if (p != null) arr.add(p);
        }
        json.add("profiles", arr);
        return json;
    }

    @Override
    public Profiles fromJson(JsonObject json) {
        profiles = new ArrayList<>();
        if (json != null && json.has("profiles") && json.get("profiles").isJsonArray()) {
            for (JsonElement el : json.getAsJsonArray("profiles")) {
                if (el.isJsonObject()) profiles.add(new Profile(el.getAsJsonObject()));
            }
        }
        scanProfileFolders();
        return this;
    }

    private void scanProfileFolders() {
        File[] files = FOLDER.listFiles();
        if (files == null) return;
        for (File file : files) {
            if (file.isDirectory() && get(file.getName()) == null) {
                Profile p = new Profile();
                p.name.set(file.getName());

                boolean add = false;
                File[] children = file.listFiles();
                if (children == null) continue;
                for (File f : children) {
                    String n = f.getName();
                    if (n.equals("hud.nbt") || n.equals("hud.json")) p.hud.set(add = true);
                    else if (n.equals("macros.nbt") || n.equals("macros.json")) p.macros.set(add = true);
                    else if (n.equals("modules.nbt") || n.equals("modules.json")) p.modules.set(add = true);
                    else if (n.endsWith(".nbt") || n.endsWith(".json")) p.waypoints.set(add = true);
                }

                if (add) add(p);
            }
        }
    }
}
