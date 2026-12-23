/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.commands.commands;

import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.systems.templates.clones.CloneUnit;
import meteordevelopment.meteorclient.utils.entity.clone.CloneEntity;
import meteordevelopment.meteorclient.utils.entity.clone.CloneManager;
import meteordevelopment.meteorclient.utils.player.ChatUtils;

public class ClonesCommand extends Command {
    public ClonesCommand() {
        super("clones", "Manages character clones that you can use for testing.");
    }


    @Override
    public void run(String label, java.util.List<String> args) throws Exception {
        if (args.isEmpty()) { error("Usage: .clones <add|remove|clear|list> [name]"); return; }
        String sub = args.get(0).toLowerCase();
        switch (sub) {
            case "add" -> {
                if (args.size() == 1) { CloneManager.add(); }
                else {
                    CloneUnit unit = new CloneUnit.Builder().build();
                    unit.name.set(String.join(" ", args.subList(1, args.size())));
                    CloneManager.add(unit);
                }
            }
            case "remove" -> {
                if (args.size() < 2) { error("Usage: .clones remove <name>"); return; }
                String name = String.join(" ", args.subList(1, args.size()));
                CloneEntity found = null;
                for (CloneEntity fp : CloneManager.getClones()) {
                    if (fp.getName().getString().equalsIgnoreCase(name)) { found = fp; break; }
                }
                if (found == null || !CloneManager.contains(found)) { error("Couldn't find a clone with that name."); return; }
                CloneManager.remove(found);
                info("Removed clone %s.".formatted(found.getName().getString()));
            }
            case "clear" -> CloneManager.clear();
            case "list" -> {
                info("--- Clones ((highlight)%s(default)) ---", CloneManager.count());
                CloneManager.forEach(fp -> ChatUtils.info("(highlight)%s".formatted(fp.getName().getString())));
            }
            default -> error("Unknown subcommand (highlight)%s(default).", sub);
        }
    }
}
