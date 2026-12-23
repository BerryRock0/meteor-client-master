/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.commands.commands;

import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.systems.profiles.Profile;
import meteordevelopment.meteorclient.systems.profiles.Profiles;

public class ProfilesCommand extends Command {

    public ProfilesCommand() {
        super("profiles", "Loads and saves profiles.");
    }


    @Override
    public void run(String label, java.util.List<String> args) throws Exception {
        if (args.isEmpty()) { error("Usage: .profiles <load|save|delete> <name>"); return; }
        String action = args.get(0).toLowerCase();
        String name = args.size() > 1 ? String.join(" ", args.subList(1,args.size())) : "";
        if (action.equals("load")) {
            Profile p = Profiles.get().get(name);
            if (p == null) { error("Profile (highlight)%s(default) not found.", name); return; }
            p.load();
            info("Loaded profile (highlight)%s(default).", p.name.get());
        } else if (action.equals("save")) {
            Profile p = Profiles.get().get(name);
            if (p == null) { p = new Profile(); p.name.set(name); Profiles.get().add(p); }
            p.save();
            Profiles.get().save();
            info("Saved profile (highlight)%s(default).", p.name.get());
        } else if (action.equals("delete")) {
            Profile p = Profiles.get().get(name);
            if (p == null) { error("Profile (highlight)%s(default) not found.", name); return; }
            Profiles.get().remove(p);
            info("Deleted profile (highlight)%s(default).", p.name.get());
        } else {
            error("Usage: .profiles <load|save|delete> <name>");
        }
    }
}
