/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.render.blockesp;

import com.google.gson.JsonObject;
import meteordevelopment.meteorclient.mc.Nbt;

import meteordevelopment.meteorclient.mc.Vanilla;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.WidgetScreen;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.BlockDataSetting;
import meteordevelopment.meteorclient.settings.GenericSetting;
import meteordevelopment.meteorclient.settings.IBlockData;
import meteordevelopment.meteorclient.settings.IGeneric;
import meteordevelopment.meteorclient.utils.misc.IChangeable;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.minecraft.world.level.block.Block;

public class ESPBlockData implements IGeneric<ESPBlockData>, IChangeable, IBlockData<ESPBlockData> {
    public ShapeMode shapeMode;
    public SettingColor lineColor;
    public SettingColor sideColor;

    public boolean tracer;
    public SettingColor tracerColor;

    private boolean changed;

    public ESPBlockData(ShapeMode shapeMode, SettingColor lineColor, SettingColor sideColor, boolean tracer, SettingColor tracerColor) {
        this.shapeMode = shapeMode;
        this.lineColor = lineColor;
        this.sideColor = sideColor;

        this.tracer = tracer;
        this.tracerColor = tracerColor;
    }

    @Override
    public WidgetScreen createScreen(GuiTheme theme, Block block, BlockDataSetting<ESPBlockData> setting) {
        return new ESPBlockDataScreen(theme, this, block, setting);
    }

    @Override
    public WidgetScreen createScreen(GuiTheme theme, GenericSetting<ESPBlockData> setting) {
        return new ESPBlockDataScreen(theme, this, setting);
    }

    @Override
    public boolean isChanged() {
        return changed;
    }

    public void changed() {
        changed = true;
    }

    public void tickRainbow() {
        lineColor.update();
        sideColor.update();
        tracerColor.update();
    }

    @Override
    public ESPBlockData set(ESPBlockData value) {
        shapeMode = value.shapeMode;
        lineColor.set(value.lineColor);
        sideColor.set(value.sideColor);

        tracer = value.tracer;
        tracerColor.set(value.tracerColor);

        changed = value.changed;

        return this;
    }

    @Override
    public ESPBlockData copy() {
        return new ESPBlockData(shapeMode, new SettingColor(lineColor), new SettingColor(sideColor), tracer, new SettingColor(tracerColor));
    }

    @Override
    public net.minecraft.nbt.CompoundTag toTag() { return meteordevelopment.meteorclient.utils.misc.NbtUtils.jsonToNbt(toJson()); }

    @Override
    public ESPBlockData fromTag(net.minecraft.nbt.CompoundTag tag) { return fromJson(meteordevelopment.meteorclient.utils.misc.NbtUtils.nbtToJson(tag)); }

    @Override
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("shapeMode", shapeMode.name());
        JsonObject lc = lineColor.toJson(); if (lc != null) json.add("lineColor", lc);
        JsonObject sc = sideColor.toJson(); if (sc != null) json.add("sideColor", sc);
        json.addProperty("tracer", tracer);
        JsonObject tc = tracerColor.toJson(); if (tc != null) json.add("tracerColor", tc);
        json.addProperty("changed", changed);
        return json;
    }

    @Override
    public ESPBlockData fromJson(JsonObject json) {
        if (json == null) return this;
        try { if (json.has("shapeMode")) shapeMode = ShapeMode.valueOf(json.get("shapeMode").getAsString()); } catch (Exception ignored) {}
        if (json.has("lineColor") && json.get("lineColor").isJsonObject()) lineColor.fromJson(json.getAsJsonObject("lineColor"));
        if (json.has("sideColor") && json.get("sideColor").isJsonObject()) sideColor.fromJson(json.getAsJsonObject("sideColor"));
        if (json.has("tracer")) tracer = json.get("tracer").getAsBoolean();
        if (json.has("tracerColor") && json.get("tracerColor").isJsonObject()) tracerColor.fromJson(json.getAsJsonObject("tracerColor"));
        if (json.has("changed")) changed = json.get("changed").getAsBoolean();
        return this;
    }
}
