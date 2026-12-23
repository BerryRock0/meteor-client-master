/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.commands.commands;

import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.commands.Commands;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public class HelpCommand extends Command {
    public HelpCommand() {
        super("help", "Shows you what a command does.");
    }

    @Override
    public void run(String label, java.util.List<String> args) throws Exception {
        if (args.isEmpty()) { showHelp(this); return; }
        Command cmd = Commands.get(args.get(0));
        if (cmd == null) { error("Command (highlight)%s(default) not found.", args.get(0)); return; }
        showHelp(cmd);
    }

    private void showHelp(Command cmd) {
        MutableComponent msg = Component.literal("");
        msg.append(Component.literal("Help for ").withStyle(ChatFormatting.GRAY).append(Component.literal(cmd.getName()).withStyle(ChatFormatting.YELLOW)));
        msg.append(Component.literal("\n ")).append(Component.literal("Description: ").withStyle(ChatFormatting.GRAY).append(Component.literal(cmd.getDescription()).withStyle(ChatFormatting.WHITE)));

        if (!cmd.getAliases().isEmpty()) {
            msg.append(Component.literal("\n ")).append(Component.literal("Aliases: ").withStyle(ChatFormatting.GRAY));
            msg.append(Component.literal(String.join(", ", cmd.getAliases())).withStyle(ChatFormatting.AQUA));
        }

        msg.append(Component.literal("\n Usage: ").withStyle(ChatFormatting.GRAY).append(Component.literal(cmd.toString()).withStyle(ChatFormatting.GREEN)));
        ChatUtils.sendMsg(msg);
    }
}
