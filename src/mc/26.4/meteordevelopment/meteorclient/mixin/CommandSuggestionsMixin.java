/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.suggestion.Suggestions;
import meteordevelopment.meteorclient.commands.Commands;
import meteordevelopment.meteorclient.systems.config.Config;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.commands.suggestions.SuggestionContext;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.CompletableFuture;

import static meteordevelopment.meteorclient.MeteorClient.mc;

@Mixin(CommandSuggestions.class)
public abstract class CommandSuggestionsMixin {
    @Shadow @Final private EditBox input;
    @Shadow private CommandSuggestions.SuggestionsList suggestions;
    @Shadow private boolean keepSuggestions;
    @Shadow private @Nullable CompletableFuture<Suggestions> pendingSuggestions;

    @Shadow
    protected abstract void updateUsageInfo(ParseResults<? extends SuggestionContext> currentParse, Suggestions suggestions);

    @Unique
    private @Nullable ParseResults<Object> meteor$currentParse;

    @Inject(method = "updateCommandInfo",
        at = @At(value = "INVOKE", target = "Lcom/mojang/brigadier/StringReader;canRead()Z", remap = false),
        cancellable = true
    )
    public void onRefresh(CallbackInfo ci, @Local(name = "reader") StringReader reader) {
        String prefix = Config.get().prefix.get();
        int length = prefix.length();

        if (reader.canRead(length) && reader.getString().startsWith(prefix, reader.getCursor())) {
            reader.setCursor(reader.getCursor() + length);

            if (this.meteor$currentParse == null) {
                this.meteor$currentParse = Commands.DISPATCHER.parse(reader, mc.getConnection().getSuggestionsProvider());
            }

            int cursor = input.getCursorPosition();
            if (cursor >= length && (this.suggestions == null || !this.keepSuggestions)) {
                this.pendingSuggestions = Commands.DISPATCHER.getCompletionSuggestions(this.meteor$currentParse, cursor);
                this.pendingSuggestions.thenAccept(suggestionResult -> {
                    if (this.pendingSuggestions.isDone()) {
                        this.updateUsageInfo(castParse(this.meteor$currentParse), suggestionResult);
                    }
                });
            }

            ci.cancel();
        }
        else {
            this.meteor$currentParse = null;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ParseResults<? extends SuggestionContext> castParse(ParseResults<Object> parse) {
        return (ParseResults) parse;
    }
}
