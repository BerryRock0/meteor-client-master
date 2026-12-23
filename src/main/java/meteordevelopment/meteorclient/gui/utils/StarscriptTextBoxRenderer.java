/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.utils;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.widgets.input.WTextBox;
import meteordevelopment.meteorclient.systems.hud.elements.TextHud;
import meteordevelopment.meteorclient.utils.misc.MeteorStarscript;
import meteordevelopment.meteorclient.utils.render.color.Color;
import org.meteordev.starscript.utils.SemanticToken;
import org.meteordev.starscript.utils.SemanticTokenProvider;
import org.meteordev.starscript.utils.SemanticTokenType;

import java.util.ArrayList;
import java.util.List;

public class StarscriptTextBoxRenderer implements WTextBox.Renderer {
    private static final Color RED = new Color(225, 25, 25);

    private final List<SemanticToken> tokens = new ArrayList<>();
    private final List<Section> sections = new ArrayList<>();

    private String lastText;

    @Override
    public void render(GuiRenderer renderer, double x, double y, String text, Color color) {
        // Generate
        if (lastText == null || !lastText.equals(text)) {
            lastText = text;

            SemanticTokenProvider.get(text, tokens);
            convertTokensToSections(renderer.theme);
        }

        // Render
        for (Section section : sections) {
            renderer.text(section.text, x, y, section.color, false);
            x += renderer.theme.textWidth(section.text);
        }
    }

    @Override
    public List<String> getCompletions(String text, int position) {
        List<String> completions = new ArrayList<>();

        MeteorStarscript.ss.getCompletions(text, position, (completion, function) -> {
            completions.add(function ? completion + "(" : completion);
        });

        // Ensure macro/script helpers and keywords appear from first letter
        String prefix = currentToken(text, position).toLowerCase();
        if (!prefix.isEmpty()) {
            String[] extra = new String[] {
                "if", "else", "end", "while", "break", "continue", "stop", "exit", "return",
                // actions
                "action.say(", "action.info(", "action.print(", "action.command(", "action.jump()", "action.swing()",
                "action.attack()", "action.use()", "action.set_slot(", "action.slot(",
                "action.swap_slot(", "action.select_slot(", "action.hotbar(",
                "action.look(", "action.press(", "action.release(", "action.wait(",
                "action.sneak(", "action.sprint(", "action.break_block(", "action.interact_block(",
                "action.stop()", "action.exit()",
                "breakBlock(", "interactBlock(", "setSlot(", "slot(",
                // player
                "player", "player.health", "player.hunger", "player.air", "player.level", "player.xp_level",
                "player.pos", "player.pos.x", "player.pos.y", "player.pos.z",
                "player.yaw", "player.pitch", "player.name", "player.uuid", "player.gamemode",
                "player.speed", "player.dimension", "player.biome",
                "player.hand", "player.hand.name", "player.hand.count", "player.hand.durability",
                "player.offhand", "player.offhand.name", "player.offhand.count",
                "player.get_item(", "player.count_items(",
                // meteor
                "meteor", "meteor.is_module_active(", "meteor.get_module_info(", "meteor.get_module_setting(", "meteor.list_modules(", "meteor.prefix", "meteor.version",
                // camera
                "camera", "camera.pos", "camera.pos.x", "camera.pos.y", "camera.pos.z", "camera.yaw", "camera.pitch",
                "camera.dir", "camera.dir.x", "camera.dir.y", "camera.dir.z",
                "camera.left_dir", "camera.right_dir",
                // server
                "server", "server.name", "server.ip", "server.version", "server.tps", "server.time", "server.player_count", "server.difficulty",
                // crosshair target
                "crosshair_target", "crosshair_target.type", "crosshair_target.value",
                // top-level
                "mc_version", "fps", "ping", "time", "cps",
                "toString(", "str(", "toNumber(", "num(", "toInt(", "toBool(",
                "true", "false", "null"
            };
            for (String e : extra) {
                if (e.toLowerCase().startsWith(prefix) && !containsIgnoreCase(completions, e)) completions.add(e);
            }
        }

        completions.sort(String::compareToIgnoreCase);
        return completions;
    }

    private static String currentToken(String text, int position) {
        if (text == null || text.isEmpty()) return "";
        int p = Math.min(Math.max(position, 0), text.length());
        int s = p;
        while (s > 0) {
            char c = text.charAt(s - 1);
            if (Character.isLetterOrDigit(c) || c == '_' || c == '.' ) s--;
            else break;
        }
        return text.substring(s, p);
    }

    private static boolean containsIgnoreCase(List<String> list, String value) {
        for (String s : list) if (s.equalsIgnoreCase(value)) return true;
        return false;
    }

    private void convertTokensToSections(GuiTheme theme) {
        sections.clear();

        int start = 0;

        for (SemanticToken token : tokens) {
            if (start != token.start) {
                sections.add(new Section(
                    lastText.substring(start, token.start),
                    theme.starscriptTextColor()
                ));
            }

            String text = lastText.substring(token.start, token.end);

            sections.add(new Section(
                text,
                getColorForToken(theme, token.type, text)
            ));

            start = token.end;
        }

        if (start < lastText.length()) {
            sections.add(new Section(
                lastText.substring(start),
                theme.starscriptTextColor()
            ));
        }
    }

    private static Color getColorForToken(GuiTheme theme, SemanticTokenType type, String text) {
        return switch (type) {
            case Dot -> theme.starscriptDotColor();
            case Comma -> theme.starscriptCommaColor();
            case Operator -> theme.starscriptOperatorColor();
            case String -> theme.starscriptStringColor();
            case Number -> theme.starscriptNumberColor();
            case Keyword -> theme.starscriptKeywordColor();
            case Paren -> theme.starscriptParenthesisColor();
            case Brace -> theme.starscriptBraceColor();
            case Identifier -> theme.starscriptTextColor();
            case Map -> theme.starscriptAccessedObjectColor();
            case Section -> {
                if (text.startsWith("#")) {
                    text = text.substring(1);
                }

                try {
                    yield TextHud.getSectionColor(Integer.parseInt(text));
                } catch (NumberFormatException _) {}

                yield theme.starscriptTextColor();
            }
            case Error -> RED;
        };
    }

    private record Section(String text, Color color) {}
}
