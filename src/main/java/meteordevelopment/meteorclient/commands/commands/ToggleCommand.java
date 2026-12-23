/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.commands.commands;

import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;

public class ToggleCommand extends Command {
    public ToggleCommand() {
        super("toggle", "Toggles a module.", "t");
    }


    @Override
    public void run(String label, java.util.List<String> args) throws Exception {
        if (args.isEmpty()) { error("Usage: .toggle <module|all|hud> [on|off]"); return; }
        String a0 = args.get(0).toLowerCase();
        if (a0.equals("all")) {
            String mode = args.size() > 1 ? args.get(1).toLowerCase() : "toggle";
            if (mode.equals("on")) { Modules.get().getAll().forEach(Module::enable); Hud.get().active = true; }
            else { Modules.get().getActive().forEach(Module::toggle); Hud.get().active = false; }
            info("Toggled all modules (highlight)%s(default).", mode);
            return;
        }
        if (a0.equals("hud")) {
            String mode = args.size() > 1 ? args.get(1).toLowerCase() : "toggle";
            if (mode.equals("on")) Hud.get().active = true;
            else if (mode.equals("off")) Hud.get().active = false;
            else Hud.get().active = !Hud.get().active;
            info("HUD (highlight)%s(default).", Hud.get().active ? "on" : "off");
            return;
        }
        String name = String.join(" ", args);
        String mode = null;
        if (args.size() > 1) {
            String last = args.get(args.size()-1).toLowerCase();
            if (last.equals("on") || last.equals("off")) { mode = last; name = String.join(" ", args.subList(0,args.size()-1)); }
        }
        Module m = Modules.get().get(name);
        if (m == null) { error("Module (highlight)%s(default) not found.", name); return; }
        if (mode == null) { m.toggle(); m.sendToggledMsg(); }
        else if (mode.equals("on")) m.enable();
        else m.disable();
    }
}
