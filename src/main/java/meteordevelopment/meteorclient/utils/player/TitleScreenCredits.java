/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.utils.player;

import meteordevelopment.meteorclient.mc.Vanilla;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.ChatFormatting;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class TitleScreenCredits {
    private static final MutableComponent TEXT = Component.empty()
        .append(Component.literal("Meteor Client").withStyle(ChatFormatting.WHITE))
        .append(Component.literal(" by ").withStyle(ChatFormatting.GRAY))
        .append(Component.literal("MineGame159").withStyle(ChatFormatting.WHITE))
        .append(Component.literal(" & ").withStyle(ChatFormatting.GRAY))
        .append(Component.literal("seasnail").withStyle(ChatFormatting.WHITE));

    private TitleScreenCredits() {
    }

    public static void render(GuiGraphicsExtractor graphics) {
        int y = 3;
        int x = Vanilla.screen().width - 3 - mc.font.width(TEXT);
        graphics.text(mc.font, TEXT, x, y, -1);
    }

    public static boolean onClicked(double mouseX, double mouseY) {
        return false;
    }
}
