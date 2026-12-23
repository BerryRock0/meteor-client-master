/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.templates.clones;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import meteordevelopment.meteorclient.mc.Nbt;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.Units;
import meteordevelopment.meteorclient.systems.Systems;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.NbtUtils;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.NotNull;

import java.io.File;

/**
 * Per-world storage of {@link CloneUnit}s - the clone equivalent of the worker units of
 * {@code WorkersModule}/{@code MinerPlacers}. Units are saved next to the other per-world data
 * and are loaded when a world is joined; the {@link meteordevelopment.meteorclient.systems.modules.player.Clones}
 * module turns them into live clones while it is enabled.
 */
public class CloneUnits extends Units<CloneUnit>
{
    public CloneUnits()
    {
        super();
    }

    public static CloneUnits get()
    {
        return Systems.get(CloneUnits.class);
    }

    @Override
    public File getFile()
    {
        if (!Utils.canUpdate())
        {
            return null;
        }

        return new File(new File(MeteorClient.FOLDER, "clones"), Utils.getFileWorldName() + ".json");
    }

    @Override
    public CompoundTag toTag() { return meteordevelopment.meteorclient.utils.misc.NbtUtils.jsonToNbt(toJson()); }

    @Override
    public CloneUnits fromTag(CompoundTag tag) { return fromJson(meteordevelopment.meteorclient.utils.misc.NbtUtils.nbtToJson(tag)); }

    @Override
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        JsonArray arr = new JsonArray();
        for (CloneUnit unit : units) { JsonObject o = unit.toJson(); if (o != null) arr.add(o); }
        json.add("units", arr);
        return json;
    }

    @Override
    public CloneUnits fromJson(JsonObject json) {
        units.clear();
        if (json != null && json.has("units") && json.get("units").isJsonArray()) {
            for (JsonElement el : json.getAsJsonArray("units")) if (el.isJsonObject()) units.add(new CloneUnit(el.getAsJsonObject()));
        }
        return this;
    }
}
