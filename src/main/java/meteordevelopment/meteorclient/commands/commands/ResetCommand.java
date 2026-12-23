/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.commands.commands;

import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.player.ChatUtils;

public class ResetCommand extends Command {

    public ResetCommand() {
        super("reset", "Resets specified settings.");
    }


    @Override
    public void run(String label, java.util.List<String> args) throws Exception {
        if (args.isEmpty()) { error("Usage: .reset <settings|bind|gui|hud|all|module> [name]"); return; }
        String a0 = args.get(0).toLowerCase();
        switch (a0) {
            case "settings" -> {
                if (args.size() < 2) { error("Usage: .reset settings <module>"); return; }
                Module m = Modules.get().get(String.join(" ", args.subList(1,args.size())));
                if (m == null) { error("Module not found."); return; }
                m.settings.forEach(sg -> sg.forEach(meteordevelopment.meteorclient.settings.Setting::reset));
                info("Reset settings for (highlight)%s(default).", m.title);
            }
            case "bind" -> {
                if (args.size() < 2) { error("Usage: .reset bind <module|all>"); return; }
                if (args.get(1).equalsIgnoreCase("all")) {
                    Modules.get().getAll().forEach(m -> m.keybind.reset());
                    info("Reset all binds.");
                } else {
                    Module m = Modules.get().get(String.join(" ", args.subList(1,args.size())));
                    if (m == null) { error("Module not found."); return; }
                    m.keybind.reset();
                    info("Reset bind for (highlight)%s(default).", m.title);
                }
            }
            case "gui" -> { GuiThemes.get().clearWindowConfigs(); GuiThemes.get().settings.reset(); info("Reset GUI."); }
            case "hud" -> { Hud.get().resetToDefaultElements(); info("Reset HUD."); }
            case "all" -> {
                Modules.get().getAll().forEach(m -> { m.settings.forEach(sg -> sg.forEach(meteordevelopment.meteorclient.settings.Setting::reset)); m.keybind.reset(); });
                GuiThemes.get().clearWindowConfigs(); GuiThemes.get().settings.reset();
                Hud.get().resetToDefaultElements();
                info("Reset all.");
            }
            default -> {
                Module m = Modules.get().get(String.join(" ", args));
                if (m == null) { error("Unknown target (highlight)%s(default).", a0); return; }
                m.settings.forEach(sg -> sg.forEach(meteordevelopment.meteorclient.settings.Setting::reset));
                info("Reset settings for (highlight)%s(default).", m.title);
            }
        }
    }
}
