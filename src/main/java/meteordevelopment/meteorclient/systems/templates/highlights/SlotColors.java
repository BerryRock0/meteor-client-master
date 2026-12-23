package meteordevelopment.meteorclient.systems.templates.highlights;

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

public class SlotColors extends Units<SlotColor>
{
    public SlotColors()
    {
        super();
    }

    public static SlotColors get()
    {
        return Systems.get(SlotColors.class);
    }

    @Override
    public File getFile()
    {
        if (!Utils.canUpdate())
            return null;

        return new File(new File(MeteorClient.FOLDER, "slotcolors"), Utils.getFileWorldName() + ".json");
    }

    @Override
    public CompoundTag toTag() { return meteordevelopment.meteorclient.utils.misc.NbtUtils.jsonToNbt(toJson()); }

    @Override
    public SlotColors fromTag(CompoundTag tag) { return fromJson(meteordevelopment.meteorclient.utils.misc.NbtUtils.nbtToJson(tag)); }

    @Override
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        JsonArray arr = new JsonArray();
        for (SlotColor unit : units) { JsonObject o = unit.toJson(); if (o != null) arr.add(o); }
        json.add("slotcolors", arr);
        return json;
    }

    @Override
    public SlotColors fromJson(JsonObject json) {
        units.clear();
        if (json != null && json.has("slotcolors") && json.get("slotcolors").isJsonArray()) {
            for (JsonElement el : json.getAsJsonArray("slotcolors")) if (el.isJsonObject()) units.add(new SlotColor(el.getAsJsonObject()));
        }
        return this;
    }
}
