/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.mc;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.meteor.KeyInputEvent;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import meteordevelopment.meteorclient.systems.config.Config;
import net.minecraft.client.input.KeyEvent;

/**
 * SDL/26.4 fallback: poll input state in-game when native key events are not delivered to Meteor.
 * GUI screens are not polled to avoid double-handling.
 */
public final class KeyboardInputPoll {
    private static final boolean[] KEY_DOWN = new boolean[512];
    private static final int[] KEYS;

    static {
        KEYS = new int[KEY_DOWN.length - 1];
        for (int i = 0; i < KEYS.length; i++) KEYS[i] = i + 1;
    }

    private KeyboardInputPoll() {}

    public static void poll()
    {
        var screen = Vanilla.screen();

        // Native GUI key handling works in 26.4; only poll in-game (no screen) for module keybinds.
        if (screen != null)
        {
            for (int key : KEYS)
				KEY_DOWN[key] = false;
            return;
        }

        for (int key : KEYS)
        {
            boolean down = Vanilla.isKeyDown(key);
            KEY_DOWN[key] = down;

            if (down == KEY_DOWN[key])
				continue;
            
            if (Modules.get().isBinding())
				continue;

            MeteorClient.LOG.info("[Meteor Debug] poll key action={}, key={}, screen=null", down ? "Press" : "Release", key);
            KeyEvent keyEvent = new KeyEvent(key, 0, 0, false);
            MeteorClient.EVENT_BUS.post(KeyInputEvent.get(keyEvent, down ? KeyAction.Press : KeyAction.Release));
        }
    }
}
