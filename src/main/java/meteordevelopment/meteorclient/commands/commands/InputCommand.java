/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.commands.commands;

import com.mojang.datafixers.util.Pair;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.mixin.KeyMappingAccessor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.resources.language.I18n;

import java.util.ArrayList;
import java.util.List;

public class InputCommand extends Command {
    private static final List<KeypressHandler> activeHandlers = new ArrayList<>();

    private static final List<Pair<KeyMapping, String>> holdKeys = List.of(
        Pair.of(mc.options.keyUp, "forwards"),
        Pair.of(mc.options.keyDown, "backwards"),
        Pair.of(mc.options.keyLeft, "left"),
        Pair.of(mc.options.keyRight, "right"),
        Pair.of(mc.options.keyJump, "jump"),
        Pair.of(mc.options.keyShift, "sneak"),
        Pair.of(mc.options.keySprint, "sprint"),
        Pair.of(mc.options.keyUse, "use"),
        Pair.of(mc.options.keyAttack, "attack")
    );

    private static final List<Pair<KeyMapping, String>> pressKeys = List.of(
        Pair.of(mc.options.keySwapOffhand, "swap"),
        Pair.of(mc.options.keyDrop, "drop")
    );

    public InputCommand() {
        super("input", "Keyboard input simulation.");
    }


    private static void press(KeyMapping keyBinding) {
        KeyMappingAccessor accessor = (KeyMappingAccessor) keyBinding;
        accessor.meteor$setClickCount(accessor.meteor$getClickCount() + 1);
    }

    private static class KeypressHandler {
        private final KeyMapping key;
        private final int totalTicks;
        private int ticks;

        public KeypressHandler(KeyMapping key, int ticks) {
            this.key = key;
            this.totalTicks = ticks;
            this.ticks = ticks;

            MeteorClient.EVENT_BUS.subscribe(this);
        }

        @EventHandler
        private void onTick(TickEvent.Post event) {
            if (ticks == totalTicks) press(key);

            if (ticks-- > 0) {
                key.setDown(true);
            } else {
                key.setDown(false);
                MeteorClient.EVENT_BUS.unsubscribe(this);
                activeHandlers.remove(this);
            }
        }
    }
}
