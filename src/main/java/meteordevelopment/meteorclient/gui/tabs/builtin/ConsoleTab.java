/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.tabs.builtin;

import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.commands.Commands;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.tabs.Tab;
import meteordevelopment.meteorclient.gui.tabs.TabScreen;
import meteordevelopment.meteorclient.gui.tabs.WindowTabScreen;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.input.WTextBox;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.gui.screens.Screen;

import java.util.ArrayList;
import java.util.List;

public class ConsoleTab extends Tab {
    private static final List<String> LOG = new ArrayList<>();
    public static final meteordevelopment.meteorclient.settings.Settings settings = new meteordevelopment.meteorclient.settings.Settings();
    private static final meteordevelopment.meteorclient.settings.SettingGroup sg = settings.getDefaultGroup();
    public static final meteordevelopment.meteorclient.settings.Setting<Integer> consoleHeight = sg.add(new meteordevelopment.meteorclient.settings.IntSetting.Builder()
        .name("height")
        .description("Console log height (lines).")
        .defaultValue(18)
        .min(5)
        .sliderMax(60)
        .build()
    );
    public static final meteordevelopment.meteorclient.settings.Setting<Integer> consoleWidth = sg.add(new meteordevelopment.meteorclient.settings.IntSetting.Builder()
        .name("width")
        .description("Console width.")
        .defaultValue(900)
        .min(400)
        .sliderMax(1400)
        .build()
    );

    public ConsoleTab() {
        super("Console");
    }

    @Override
    public TabScreen createScreen(GuiTheme theme) {
        return new ConsoleScreen(theme, this);
    }

    @Override
    public boolean isScreen(Screen screen) {
        return screen instanceof ConsoleScreen;
    }

    public static class CommandRenderer implements WTextBox.Renderer {
        @Override
        public void render(GuiRenderer renderer, double x, double y, String text, Color color) {
            renderer.text(text, x, y, color, false);
        }

        @Override
        public List<String> getCompletions(String text, int position) {
            String raw = text == null ? "" : text;
            String p = raw.trim();
            String prefix = Config.get().prefix.get();
            if (prefix != null && !prefix.isEmpty() && p.startsWith(prefix)) p = p.substring(prefix.length());
            if (p.startsWith(".")) p = p.substring(1);

            String[] parts = p.split("\\s+", -1);
            List<String> out = new ArrayList<>();
            if (parts.length <= 1) {
                String lower = p.toLowerCase();
                for (Command cmd : Commands.COMMANDS) {
                    String name = cmd.getName();
                    if (lower.isEmpty() || name.toLowerCase().startsWith(lower)) out.add(name);
                    for (String alias : cmd.getAliases()) {
                        if (lower.isEmpty() || alias.toLowerCase().startsWith(lower)) out.add(alias);
                    }
                }
            } else {
                String cmdName = parts[0].toLowerCase();
                String last = parts[parts.length - 1].toLowerCase();
                // simple arg hints
                if (cmdName.equals("toggle") || cmdName.equals("t") || cmdName.equals("bind") || cmdName.equals("reset")) {
                    for (meteordevelopment.meteorclient.systems.modules.Module m : meteordevelopment.meteorclient.systems.modules.Modules.get().getAll()) {
                        if (m.title.toLowerCase().startsWith(last) || m.name.toLowerCase().startsWith(last)) out.add(m.title);
                    }
                }
                if (cmdName.equals("toggle")) { if ("on".startsWith(last)) out.add("on"); if ("off".startsWith(last)) out.add("off"); if ("all".startsWith(last)) out.add("all"); if ("hud".startsWith(last)) out.add("hud"); }
                if (cmdName.equals("gamemode") || cmdName.equals("gm")) { for (String s : new String[]{"survival","creative","adventure","spectator"}) if (s.startsWith(last)) out.add(s); }
                if (cmdName.equals("profiles")) { for (String s : new String[]{"load","save","delete"}) if (s.startsWith(last)) out.add(s); for (meteordevelopment.meteorclient.systems.profiles.Profile pr : meteordevelopment.meteorclient.systems.profiles.Profiles.get().getAll()) if (pr.name.get().toLowerCase().startsWith(last)) out.add(pr.name.get()); }
                if (cmdName.equals("reset")) { for (String s : new String[]{"settings","bind","gui","hud","all"}) if (s.startsWith(last)) out.add(s); }
            }
            out.sort(String::compareToIgnoreCase);
            List<String> dedup = new ArrayList<>();
            for (String s : out) if (!dedup.contains(s)) dedup.add(s);
            return dedup;
        }
    }

    private static class ConsoleScreen extends WindowTabScreen {
        private WTextBox input;

        public ConsoleScreen(GuiTheme theme, Tab tab) {
            super(theme, tab);
        }

        @Override
        public void initWidgets() {
            add(theme.settings(settings)).expandX();
            add(theme.horizontalSeparator()).expandX();

            WTable logTable = add(theme.table()).expandX().widget();
            logTable.minWidth = ConsoleTab.consoleWidth.get();

            for (int i = 0; i < LOG.size(); i++) {
                logTable.add(theme.label(LOG.get(i))).expandX();
                logTable.row();
            }
            if (LOG.isEmpty()) {
                for (int i = 0; i < ConsoleTab.consoleHeight.get(); i++) { logTable.add(theme.label(" ")).expandX(); logTable.row(); }
            }

            add(theme.horizontalSeparator()).expandX();

            input = add(theme.textBox("", (text, c) -> true, CommandRenderer.class)).minWidth(ConsoleTab.consoleWidth.get()).expandX().widget();

            enterAction = this::runCommand;
            input.setFocused(true);
        }

        private void runCommand() {
            String cmd = input.get().trim();
            if (cmd.isEmpty()) return;
            String prefix = Config.get().prefix.get();
            if (prefix != null && !prefix.isEmpty() && cmd.startsWith(prefix)) cmd = cmd.substring(prefix.length());
            if (cmd.startsWith(".")) cmd = cmd.substring(1);

            LOG.add("> " + cmd);
            while (LOG.size() > 2000) LOG.remove(0);
            try {
                Commands.dispatch(cmd);
                if (LOG.size() == 0 || !LOG.get(LOG.size() - 1).startsWith("error:")) {
                    // keep captured output; if none, still show ok
                    boolean hadOutput = LOG.size() > 1 && !LOG.get(LOG.size() - 1).equals("> " + cmd);
                    if (!hadOutput) LOG.add("ok");
                }
            } catch (Exception e) {
                LOG.add("error: " + e.getMessage());
            } catch (Throwable t) {
                LOG.add("error: " + String.valueOf(t.getMessage()));
            } finally {
            }

            clear();
            initWidgets();
        }
    }
}
