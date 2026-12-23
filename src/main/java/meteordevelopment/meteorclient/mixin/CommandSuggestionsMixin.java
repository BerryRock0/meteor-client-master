/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.mixin;

import net.minecraft.client.gui.components.CommandSuggestions;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(CommandSuggestions.class)
public abstract class CommandSuggestionsMixin {
    // Brigadier-based meteor command suggestions removed; commands use simple parser.
}
