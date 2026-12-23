/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.commands.commands;

import meteordevelopment.meteorclient.commands.Command;

public class ServerCommand extends Command {
    public ServerCommand() {
        super("server", "Prints server information.");
    }

    @Override
    public void run(String label, java.util.List<String> args) {
        error("This command is not available in this build.");
    }
}
