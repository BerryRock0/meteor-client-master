/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.commands.commands;

import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.WidgetScreen;
import meteordevelopment.meteorclient.gui.tabs.TabScreen;
import meteordevelopment.meteorclient.gui.tabs.Tabs;
import meteordevelopment.meteorclient.gui.tabs.builtin.ConfigTab;
import meteordevelopment.meteorclient.gui.tabs.builtin.HudTab;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.player.ChatUtils;

public class SettingCommand extends Command {
    public SettingCommand() {
        super("settings", "Allows you to view and change module settings.", "s");
    }


    @Override
    public void run(String label, java.util.List<String> args) throws Exception {
        if (args.isEmpty()) { error("Usage: .settings <hud|config|module> [setting] [value]"); return; }
        String a0 = args.get(0);

        if (a0.equalsIgnoreCase("hud")) {
            TabScreen screen = Tabs.get(HudTab.class).createScreen(GuiThemes.get());
            screen.parent = null;
            Utils.screenToOpen = screen;
            return;
        }

        // config settings
        if (a0.equalsIgnoreCase("config")) {
            if (args.size() == 1) {
                TabScreen screen = Tabs.get(ConfigTab.class).createScreen(GuiThemes.get());
                screen.parent = null;
                Utils.screenToOpen = screen;
                return;
            }
            String settingName = args.get(1);
            Setting<?> setting = null;
            for (SettingGroup sg : Config.get().settings.groups) {
                setting = sg.get(settingName);
                if (setting != null) break;
            }
            if (setting == null) { error("Config setting (highlight)%s(default) not found.", settingName); return; }
            if (args.size() == 2) {
                ChatUtils.infoPrefix("Config", "Setting (highlight)%s(default) is (highlight)%s(default).", setting.title, setting.get());
                return;
            }
            String value = String.join(" ", args.subList(2, args.size()));
            if (setting.parse(value)) ChatUtils.infoPrefix("Config", "Setting (highlight)%s(default) changed to (highlight)%s(default).", setting.title, value);
            else error("Invalid value for (highlight)%s(default).", setting.title);
            return;
        }

        // module settings
        // find module by longest prefix match
        Module module = null;
        int moduleWords = 0;
        for (int i = args.size(); i >= 1; i--) {
            String tryName = String.join(" ", args.subList(0, i));
            Module m = Modules.get().get(tryName);
            if (m != null) { module = m; moduleWords = i; break; }
        }
        if (module == null) { error("Module (highlight)%s(default) not found.", a0); return; }

        if (args.size() == moduleWords) {
            WidgetScreen screen = GuiThemes.get().moduleScreen(module);
            screen.parent = null;
            Utils.screenToOpen = screen;
            return;
        }

        String settingName = args.get(moduleWords);
        Setting<?> setting = module.settings.get(settingName);
        if (setting == null) {
            // try case-insensitive by title
            for (SettingGroup sg : module.settings.groups) {
                for (Setting<?> s : sg) {
                    if (s.name.equalsIgnoreCase(settingName) || s.title.equalsIgnoreCase(settingName)) { setting = s; break; }
                }
                if (setting != null) break;
            }
        }
        if (setting == null) { error("Setting (highlight)%s(default) not found in module (highlight)%s(default).", settingName, module.title); return; }

        if (args.size() == moduleWords + 1) {
            module.info("Setting (highlight)%s(default) is (highlight)%s(default).", setting.title, setting.get());
            return;
        }

        String value = String.join(" ", args.subList(moduleWords + 1, args.size()));
        if (setting.parse(value)) module.info("Setting (highlight)%s(default) changed to (highlight)%s(default).", setting.title, value);
        else error("Invalid value for (highlight)%s(default).", setting.title);
    }
}
