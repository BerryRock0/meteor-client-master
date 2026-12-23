/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.commands.commands;

import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

public class ModulesCommand extends Command {
    public ModulesCommand() {
        super("modules", "Displays a list of all modules.", "features");
    }


    @Override
    public void run(String label, java.util.List<String> args) throws Exception {
        ChatUtils.info("--- Modules (%d) ---", Modules.get().getCount());
        for (Module module : Modules.get().getAll()) {
            ChatUtils.info("(highlight)%s(default): (highlight)%s", module.title, module.isActive() ? "on" : "off");
        }
    }

    private MutableComponent getModuleText(Module module) {
        // Hover tooltip
        MutableComponent tooltip = Component.literal("");

        tooltip.append(Component.literal(module.title).withStyle(ChatFormatting.BLUE, ChatFormatting.BOLD)).append("\n");
        tooltip.append(Component.literal(module.name).withStyle(ChatFormatting.GRAY)).append("\n\n");
        tooltip.append(Component.literal(module.description).withStyle(ChatFormatting.WHITE));

        MutableComponent finalModule = Component.literal(module.title);
        if (!module.isActive()) finalModule.withStyle(ChatFormatting.GRAY);
        if (!module.equals(Modules.get().getGroup(module.category).getLast()))
            finalModule.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
        finalModule.setStyle(finalModule.getStyle().withHoverEvent(new HoverEvent.ShowText(tooltip)));

        return finalModule;
    }

}
