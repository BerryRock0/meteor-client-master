/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.commands.commands;

import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.mixininterface.IOptionInstance;

public class FovCommand extends Command {
    public FovCommand() {
        super("fov", "Changes your fov.");
    }

}
