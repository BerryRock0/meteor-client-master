/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.mixin;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.meteor.CharTypedEvent;
import meteordevelopment.meteorclient.events.meteor.KeyInputEvent;
import meteordevelopment.meteorclient.gui.GuiKeyEvents;
import meteordevelopment.meteorclient.gui.WidgetScreen;
import meteordevelopment.meteorclient.mc.Vanilla;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.input.Input;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
    @Shadow
    @Final
    private Minecraft minecraft;


    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    public void onKey(long handle, int action, KeyEvent event, CallbackInfo ci) {
        MeteorClient.LOG.info("[Meteor Debug] raw keyPress action={}, key={}, screen={}", action, event.key(), Vanilla.screen() == null ? "null" : Vanilla.screen().getClass().getName());
        int modifiers = event.modifiers();
        if (event.key() != InputConstants.UNKNOWN.getValue()) {
            // on Linux/X11 the modifier is not active when the key is pressed and still active when the key is released
            // https://github.com/glfw/glfw/issues/1630
            if (action == InputConstants.PRESS) {
                modifiers |= Input.getModifier(event.key());
            } else if (action == InputConstants.RELEASE) {
                modifiers &= ~Input.getModifier(event.key());
            }

            if (Vanilla.screen() instanceof WidgetScreen widgetScreen) {
                KeyEvent fixed = new KeyEvent(event.key(), Vanilla.scancode(event), modifiers, event.repeat());
                Input.setKeyState(event.key(), action != InputConstants.RELEASE);
                if (action == InputConstants.PRESS) {
                    MeteorClient.LOG.info("[Meteor Debug] GUI key press key={}, modifiers={}, screen={}", event.key(), modifiers, Vanilla.screen().getClass().getName());
                }
                MeteorClient.EVENT_BUS.post(KeyInputEvent.get(fixed, KeyAction.get(action)));

                if (action == InputConstants.REPEAT) widgetScreen.keyRepeated(fixed);
                else if (action == InputConstants.PRESS) widgetScreen.keyPressed(fixed);
                else if (action == InputConstants.RELEASE) widgetScreen.keyReleased(fixed);

                ci.cancel();
                return;
            }

            if (GuiKeyEvents.canUseKeys) {
                Input.setKeyState(event.key(), action != InputConstants.RELEASE);
                boolean cancelled = MeteorClient.EVENT_BUS.post(KeyInputEvent.get(new KeyEvent(event.key(), Vanilla.scancode(event), modifiers, event.repeat()), KeyAction.get(action))).isCancelled();
                if (cancelled) ci.cancel();
            }
        }
    }

    @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
    private void onChar(long handle, CharacterEvent event, CallbackInfo ci) {
        if (Utils.canUpdate() && !minecraft.isPaused() && (Vanilla.screen() == null || Vanilla.screen() instanceof WidgetScreen)) {
            if (MeteorClient.EVENT_BUS.post(CharTypedEvent.get((char) event.codepoint())).isCancelled()) ci.cancel();
        }
    }

}
