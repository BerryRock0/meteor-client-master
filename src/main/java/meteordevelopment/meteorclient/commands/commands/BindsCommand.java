/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.commands.commands;

import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;

public class BindsCommand extends Command {
    public BindsCommand() {
        super("binds", "List of all bound modules.");
    }


    @Override
    public void run(String label, java.util.List<String> args) throws Exception {
        java.util.List<Module> bound = Modules.get().getAll().stream().filter(m -> m.keybind.isSet()).toList();
        ChatUtils.info("--- Bound Modules (%d) ---", bound.size());
        for (Module module : bound) {
            ChatUtils.info("(highlight)%s(default): (highlight)%s", module.title, module.keybind.toString());
        }
    }

    private MutableComponent getTooltip(Module module) {
        MutableComponent tooltip = Component.literal(Utils.nameToTitle(module.title)).withStyle(ChatFormatting.BLUE, ChatFormatting.BOLD).append("\n\n");
        tooltip.append(Component.literal(module.description).withStyle(ChatFormatting.WHITE));
        return tooltip;
    }
}
