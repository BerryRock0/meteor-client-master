/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient;

import meteordevelopment.meteorclient.mc.Vanilla;

import meteordevelopment.meteorclient.compat.Compat;
import meteordevelopment.meteorclient.compat.ScreenKind;
import meteordevelopment.meteorclient.events.game.OpenScreenEvent;
import meteordevelopment.meteorclient.events.meteor.KeyInputEvent;
import meteordevelopment.meteorclient.events.meteor.MouseClickEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.WidgetScreen;
import meteordevelopment.meteorclient.gui.tabs.Tabs;
import meteordevelopment.meteorclient.systems.Systems;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.hud.screens.AddHudElementScreen;
import meteordevelopment.meteorclient.systems.hud.screens.HudEditorScreen;
import meteordevelopment.meteorclient.systems.hud.screens.HudElementScreen;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.PostInit;
import meteordevelopment.meteorclient.utils.PreInit;
import meteordevelopment.meteorclient.utils.ReflectInit;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.Version;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import meteordevelopment.meteorclient.utils.misc.input.KeyBinds;
import meteordevelopment.meteorclient.utils.network.OnlinePlayers;
import meteordevelopment.orbit.EventBus;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;
import meteordevelopment.orbit.IEventBus;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.MixinEnvironment;

import java.io.File;
import java.lang.invoke.MethodHandles;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MeteorClient implements ClientModInitializer {
    public static final String MOD_ID = "meteor-client";
    public static final ModMetadata MOD_META;
    public static final String NAME;
    public static final Version VERSION;
    public static final String BUILD_NUMBER;

    public static MeteorClient INSTANCE;

    public static Minecraft mc;
    public static final IEventBus EVENT_BUS = new EventBus();
    public static final File FOLDER = FabricLoader.getInstance().getGameDir().resolve(MOD_ID).toFile();
    public static final Logger LOG;

    static {
        EVENT_BUS.registerLambdaFactory("meteordevelopment.meteorclient", (lookupInMethod, klass) -> {
            try {
                return (java.lang.invoke.MethodHandles.Lookup) lookupInMethod.invoke(null, klass, java.lang.invoke.MethodHandles.lookup());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        MOD_META = FabricLoader.getInstance().getModContainer(MOD_ID).orElseThrow().getMetadata();

        NAME = MOD_META.getName();
        LOG = LoggerFactory.getLogger(NAME);

        String versionString = MOD_META.getVersion().getFriendlyString();
        Matcher matcher = Pattern.compile("(\\d+)\\.(\\d+)\\.(\\d+)").matcher(versionString);
        // When building and running through IntelliJ and not Gradle it doesn't replace the version so just use a dummy
        versionString = !matcher.find() ? "0.0.0" : "%s.%s.%s".formatted(matcher.group(1), matcher.group(2), matcher.group(3));

        VERSION = new Version(versionString);
        BUILD_NUMBER = MOD_META.getCustomValue(MeteorClient.MOD_ID + ":build_number").getAsString();
    }

    @Override
    public void onInitializeClient() {
        if (INSTANCE == null) {
            INSTANCE = this;
            return;
        }

        // Global minecraft client accessor
        mc = Minecraft.getInstance();

        // Load the Minecraft version compatibility layer
        Compat.init();


        if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
            LOG.info("Force loading mixins");
            MixinEnvironment.getCurrentEnvironment().audit();
        }

        LOG.info("Initializing {}", NAME);

        // Pre-load
        if (!FOLDER.exists()) {
            FOLDER.getParentFile().mkdirs();
            FOLDER.mkdir();
        }

        // Register init classes
        ReflectInit.registerPackages();

        // Pre init
        ReflectInit.init(PreInit.class);

        // Register module categories
        Categories.init();

        // Load systems
        Systems.init();

        // Subscribe after systems are loaded
        EVENT_BUS.subscribe(this);

        // Sort modules after addons have added their own
        Modules.get().sortModules();

        // Load configs
        Systems.load();

        // Post init
        ReflectInit.init(PostInit.class);

        // Save on shutdown
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            OnlinePlayers.leave();
            Systems.save();
            GuiThemes.save();
        }));
    }

    private boolean rightShiftDown;
    private boolean escapeDown;
    private boolean loggedInWorldTick;
    private boolean loggedGuiReady;

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (!loggedInWorldTick && Utils.canUpdate()) {
            loggedInWorldTick = true;
            LOG.info("[Meteor Debug] In-world tick running, screenKind={}, canOpenGui={}, overlay={}, screen={}",
                Compat.get().currentScreenKind(), Utils.canOpenGui(), Vanilla.overlay(), Vanilla.screen());
        }

        if (!loggedGuiReady && Utils.canOpenGui()) {
            loggedGuiReady = true;
            LOG.info("[Meteor Debug] GUI ready, screenKind={}, canOpenGui={}, overlay={}, screen={}",
                Compat.get().currentScreenKind(), Utils.canOpenGui(), Vanilla.overlay(), Vanilla.screen());
        }

        // Fallback: close Meteor GUI on Escape in 26.4 if screen key dispatch is inconsistent.
        if (Vanilla.screen() instanceof WidgetScreen ws) {
            boolean esc = Vanilla.isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE);
            if (esc && !escapeDown) ws.onClose();
            escapeDown = esc;
        } else {
            escapeDown = false;
        }

        try {
            Class.forName("meteordevelopment.meteorclient.mc.KeyboardInputPoll").getMethod("poll").invoke(null);
        } catch (Throwable ignored) {}


        if (Compat.get().currentScreenKind() == ScreenKind.NONE && Vanilla.overlay() == null) {
            if (KeyBinds.OPEN_COMMANDS.consumeClick()) {
                Vanilla.setScreen(Vanilla.chatScreen(Config.get().prefix.get(), true));
                return;
            }

            // Fallback for 26.4 key event/mapping mismatches.
            if (KeyBinds.OPEN_GUI.consumeClick()) {
                toggleGui();
                return;
            }
        } else {
            rightShiftDown = false;
        }

        boolean down = Vanilla.isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_RSHIFT);
        if (down && !rightShiftDown) {
            LOG.info("[Meteor Debug] Raw RSHIFT press detected, canOpenGui={}, screenKind={}, screen={}, overlay={}",
                Utils.canOpenGui(), Compat.get().currentScreenKind(), Vanilla.screen(), Vanilla.overlay());
            if (Utils.canOpenGui()) {
                try {
                    Tabs.get().getFirst().openScreen(GuiThemes.get());
                } catch (Throwable t) {
                    LOG.error("[Meteor Debug] Failed to open GUI", t);
                }
            }
        }
        rightShiftDown = down;
    }

    @EventHandler
    private void onKey(KeyInputEvent event) {
        if (event.action == KeyAction.Press && Vanilla.matchesKey(KeyBinds.OPEN_GUI, event.input)) {
            toggleGui();
        }
    }

    @EventHandler
    private void onMouseClick(MouseClickEvent event) {
        if (event.action == KeyAction.Press && Vanilla.matchesMouse(KeyBinds.OPEN_GUI, event.click)) {
            toggleGui();
        }
    }

    private void toggleGui() {
        if (Utils.canCloseGui()) Compat.get().closeCurrentScreen();
        else if (Utils.canOpenGui()) Tabs.get().getFirst().openScreen(GuiThemes.get());
    }

    // Hide HUD

    private boolean wasWidgetScreen, wasHudHiddenRoot;

    @EventHandler(priority = EventPriority.LOWEST)
    private void onOpenScreen(OpenScreenEvent event) {
        if (event.screen instanceof WidgetScreen) {
            if (!wasWidgetScreen) wasHudHiddenRoot = Compat.get().isHudHidden();
            if (GuiThemes.get().hideHUD() || wasHudHiddenRoot) {
                // Always show the MC HUD in the HUD editor screen since people like
                // to align some items with the hotbar or chat
                Compat.get().setHudHidden(!(event.screen instanceof HudEditorScreen)
                    && !(event.screen instanceof AddHudElementScreen)
                    && !(event.screen instanceof HudElementScreen));
            }
        } else {
            if (wasWidgetScreen) Compat.get().setHudHidden(wasHudHiddenRoot);
            wasHudHiddenRoot = Compat.get().isHudHidden();
        }

        wasWidgetScreen = event.screen instanceof WidgetScreen;
    }

    public static Identifier identifier(String path) {
        return Identifier.fromNamespaceAndPath(MeteorClient.MOD_ID, path);
    }
}
