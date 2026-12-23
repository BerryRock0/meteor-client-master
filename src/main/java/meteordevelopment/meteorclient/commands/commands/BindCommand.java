/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.commands.commands;

import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;

public class BindCommand extends Command {
    public BindCommand() {
        super("bind", "Binds a specified module to the next pressed key.");
    }


    @Override
    public void run(String label, java.util.List<String> args) throws Exception {
        if (args.isEmpty()) { error("Usage: .bind <module>"); return; }
        Module module = Modules.get().get(String.join(" ", args));
        if (module == null) { error("Module (highlight)%s(default) not found.", String.join(" ", args)); return; }
        Modules.get().setModuleToBind(module);
        Modules.get().awaitKeyRelease();
        module.info("Press a key to bind the module to.");
    }
}
