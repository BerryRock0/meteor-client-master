package meteordevelopment.meteorclient.systems.templates.minerplacers;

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

public class MinerPlacers extends Units<MinerPlacer>
{
    public MinerPlacers()
    {
        super();
    }

    public static MinerPlacers get()
    {
        return Systems.get(MinerPlacers.class);
    }

    @Override
    public File getFile()
    {
        if (!Utils.canUpdate())
            return null;

        return new File(new File(MeteorClient.FOLDER, "minerplacers"), Utils.getFileWorldName() + ".json");
    }

    @Override
    public CompoundTag toTag() { return meteordevelopment.meteorclient.utils.misc.NbtUtils.jsonToNbt(toJson()); }

    @Override
    public MinerPlacers fromTag(CompoundTag tag) { return fromJson(meteordevelopment.meteorclient.utils.misc.NbtUtils.nbtToJson(tag)); }

    @Override
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        JsonArray arr = new JsonArray();
        for (MinerPlacer unit : units) { JsonObject o = unit.toJson(); if (o != null) arr.add(o); }
        json.add("minerplacers", arr);
        return json;
    }

    @Override
    public MinerPlacers fromJson(JsonObject json) {
        units.clear();
        if (json != null && json.has("minerplacers") && json.get("minerplacers").isJsonArray()) {
            for (JsonElement el : json.getAsJsonArray("minerplacers")) if (el.isJsonObject()) units.add(new MinerPlacer(el.getAsJsonObject()));
        }
        return this;
    }
}
