/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules;

import com.google.gson.JsonObject;
import meteordevelopment.meteorclient.mc.Nbt;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.settings.Settings;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.ISerializable;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.NonNull;

import java.util.Objects;

public abstract class Module implements ISerializable<Module>, Comparable<Module>
{
    protected final Minecraft mc;

    public final Category category;
    public final String name;
    public final String title;
    public final String description;
    public final String[] aliases;
    public final Color color;

    public final Settings settings = new Settings();

    private boolean active;

    public boolean serialize = true;
    public boolean runInMainMenu = false;
    public boolean autoSubscribe = true;

    public final Keybind keybind = Keybind.none();
    public boolean toggleOnBindRelease = false;
    public boolean chatFeedback = true;
    public boolean favorite = false;

    public Module(Category category, String name, String description, String... aliases)
    {
        if (name.contains(" "))
            MeteorClient.LOG.warn("Module '{}' contains invalid characters in its name making it incompatible with Meteor Client commands.", name);

        this.mc = Minecraft.getInstance();
        this.category = category;
        this.name = name;
        this.title = Utils.nameToTitle(name);
        this.description = description;
        this.aliases = aliases;
        this.color = Color.fromHsv(Utils.random(0.0, 360.0), 0.35, 1);


    }

    public Module(Category category, String name, String desc)
    {
        this(category, name, desc, new String[0]);
    }

    public WWidget getWidget(GuiTheme theme)
    {
        return null;
    }

    public void onActivate()
    {}

    public void onDeactivate()
    {}

    public void toggle()
    {
        if (!active)
        {
            active = true;
            Modules.get().addActive(this);

            settings.onActivated();

            if (runInMainMenu || Utils.canUpdate())
            {
                if (autoSubscribe)
                    MeteorClient.EVENT_BUS.subscribe(this);
                onActivate();
            }
        }
        else
        {
            if (runInMainMenu || Utils.canUpdate())
            {
                if (autoSubscribe)
                    MeteorClient.EVENT_BUS.unsubscribe(this);
                onDeactivate();
            }

            active = false;
            Modules.get().removeActive(this);
        }
    }

    public void enable()
    {
        if (!isActive())
            toggle();
    }

    public void disable()
    {
        if (isActive())
            toggle();
    }

    public void sendToggledMsg()
    {
        if (Config.get().chatFeedback.get() && chatFeedback)
        {
            ChatUtils.forceNextPrefixClass(getClass());
            ChatUtils.sendMsg(this.hashCode(), ChatFormatting.GRAY, "Toggled (highlight)%s(default) %s(default).", title, isActive() ? ChatFormatting.GREEN + "on" : ChatFormatting.RED + "off");
        }
    }

    public void info(Component message)
    {
        ChatUtils.forceNextPrefixClass(getClass());
        ChatUtils.sendMsg(title, message);
    }

    public void info(String message, Object... args)
    {
        ChatUtils.forceNextPrefixClass(getClass());
        ChatUtils.infoPrefix(title, message, args);
    }

    public void warning(String message, Object... args)
    {
        ChatUtils.forceNextPrefixClass(getClass());
        ChatUtils.warningPrefix(title, message, args);
    }

    public void error(String message, Object... args)
    {
        ChatUtils.forceNextPrefixClass(getClass());
        ChatUtils.errorPrefix(title, message, args);
    }

    public boolean isActive()
    {
        return active;
    }

    public String getInfoString()
    {
        return null;
    }

    @Override
    public net.minecraft.nbt.CompoundTag toTag() {
        if (!serialize) return null;
        return meteordevelopment.meteorclient.utils.misc.NbtUtils.jsonToNbt(toJson());
    }

    @Override
    public Module fromTag(net.minecraft.nbt.CompoundTag tag) { return fromJson(meteordevelopment.meteorclient.utils.misc.NbtUtils.nbtToJson(tag)); }

    @Override
    public JsonObject toJson() {
        if (!serialize) return null;
        JsonObject json = new JsonObject();

        json.addProperty("name", name);
        JsonObject kb = keybind.toJson();
        if (kb != null) json.add("keybind", kb);
        json.addProperty("toggleOnKeyRelease", toggleOnBindRelease);
        json.addProperty("chatFeedback", chatFeedback);
        json.addProperty("favorite", favorite);
        JsonObject s = settings.toJson();
        if (s != null) json.add("settings", s);
        json.addProperty("active", active);

        return json;
    }

    @Override
    public Module fromJson(JsonObject json) {
        if (json == null) return this;
        if (json.has("keybind") && json.get("keybind").isJsonObject()) keybind.fromJson(json.getAsJsonObject("keybind"));
        toggleOnBindRelease = json.has("toggleOnKeyRelease") && json.get("toggleOnKeyRelease").getAsBoolean();
        chatFeedback = !json.has("chatFeedback") || json.get("chatFeedback").getAsBoolean();
        favorite = json.has("favorite") && json.get("favorite").getAsBoolean();

        if (json.has("settings") && json.get("settings").isJsonObject()) settings.fromJson(json.getAsJsonObject("settings"));

        boolean active = json.has("active") && json.get("active").getAsBoolean();
        if (active != isActive()) toggle();

        return this;
    }

    @Override
    public boolean equals(Object o)
    {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        Module module = (Module) o;
        return Objects.equals(name, module.name);
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(name);
    }

    @Override
    public int compareTo(@NonNull Module o)
    {
        return name.compareTo(o.name);
    }
}
