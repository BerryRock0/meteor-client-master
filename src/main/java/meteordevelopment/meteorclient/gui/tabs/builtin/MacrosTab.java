/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.tabs.builtin;

import meteordevelopment.meteorclient.mc.Vanilla;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.WindowScreen;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.screens.EditSystemScreen;
import meteordevelopment.meteorclient.gui.tabs.Tab;
import meteordevelopment.meteorclient.gui.tabs.TabScreen;
import meteordevelopment.meteorclient.gui.tabs.WindowTabScreen;
import meteordevelopment.meteorclient.gui.utils.CharFilter;
import meteordevelopment.meteorclient.gui.utils.StarscriptTextBoxRenderer;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.input.WTextBox;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.gui.widgets.pressable.WConfirmedMinus;
import meteordevelopment.meteorclient.settings.Settings;
import meteordevelopment.meteorclient.systems.macros.Macro;
import meteordevelopment.meteorclient.systems.macros.Macros;
import meteordevelopment.meteorclient.utils.misc.NbtUtils;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class MacrosTab extends Tab {
    public MacrosTab() {
        super("Macros");
    }

    @Override
    public TabScreen createScreen(GuiTheme theme) {
        return new MacrosScreen(theme, this);
    }

    @Override
    public boolean isScreen(Screen screen) {
        return screen instanceof MacrosScreen;
    }

    private static class MacrosScreen extends WindowTabScreen {
        public MacrosScreen(GuiTheme theme, Tab tab) {
            super(theme, tab);
        }

        @Override
        public void initWidgets() {
            WTable table = add(theme.table()).expandX().minWidth(400).widget();
            initTable(table);

            add(theme.horizontalSeparator()).expandX();
           
            WTable buttons = add(theme.table()).expandX().widget();
            WButton create = buttons.add(theme.button("Create")).expandX().widget();
            create.action = () -> Vanilla.setScreen(new EditMacroScreen(theme, null, this::reload));
            WButton help = buttons.add(theme.button("Help")).expandX().widget();
            help.action = () -> {
                ChatUtils.infoPrefix("Macros", "Actions: action.info(s), action.say(s), action.command(s), action.slot(n), action.look(yaw,pitch), action.press/release(name), action.attack/use/swing/jump(), action.wait(ticks), action.break_block(x,y,z). Syntax: if (cond) { } else { }, while (cond) { }, break/continue, name = expr; (also supports end-style).");
            };
        }

        private void initTable(WTable table) {
            table.clear();
            if (Macros.get().isEmpty()) return;

            for (Macro macro : Macros.get()) {
                table.add(theme.label(macro.name.get() + " (" + macro.keybind.get() + ")"));

                WButton exec = table.add(theme.button("Execute")).widget(); exec.action = () -> {macro.onAction();};
                WButton edit = table.add(theme.button(GuiRenderer.EDIT)).expandCellX().right().widget();
                edit.action = () -> Vanilla.setScreen(new EditMacroScreen(theme, macro, this::reload));

                WConfirmedMinus remove = table.add(theme.confirmedMinus()).widget();
                remove.action = () -> {
                    Macros.get().remove(macro);
                    reload();
                };

                table.row();
            }
        }

        @Override
        public boolean toClipboard() {
            return NbtUtils.toClipboard(Macros.get());
        }

        @Override
        public boolean fromClipboard() {
            return NbtUtils.fromClipboard(Macros.get());
        }
    }

    private static class EditMacroScreen extends EditSystemScreen<Macro> {
        public EditMacroScreen(GuiTheme theme, Macro value, Runnable reload) {
            super(theme, value, reload);
        }

        @Override
        public void initWidgets() {
            super.initWidgets();
            // Add quick access button to script editor
            WButton editScript = add(theme.button("Edit Script")).expandX().widget();
            editScript.action = () -> Vanilla.setScreen(new MacroScriptScreen(theme, value));
        }

        @Override
        public Macro create() {
            return new Macro();
        }

        @Override
        public boolean save() {
            if (value.name.get().isBlank()
                || value.messages.get().isEmpty()
            ) return false;

            if (isNew) {
                for (Macro m : Macros.get()) {
                    if (value.equals(m)) return false;
                }
            }

            if (isNew) Macros.get().add(value);
            else Macros.get().save();

            return true;
        }

        @Override
        public Settings getSettings() {
            return value.settings;
        }
    }

    private static class WMultilineTextBox extends meteordevelopment.meteorclient.gui.widgets.WWidget {
        private final List<StringBuilder> lines = new ArrayList<>();
        private int cursorLine = 0;
        private int cursorCol = 0;
        private final Consumer<String> onChanged;
        private double anim = 0;
        private final List<String> completions = new ArrayList<>();
        private int completionI = 0;

        public WMultilineTextBox(String text, Consumer<String> onChanged) {
            this.onChanged = onChanged;
            setText(text == null ? "" : text);
            focused = true;
        }

        public void setText(String text) {
            lines.clear();
            String[] parts = text.replace("\r", "").split("\n", -1);
            for (String p : parts) lines.add(new StringBuilder(p));
            if (lines.isEmpty()) lines.add(new StringBuilder());
            cursorLine = Math.min(cursorLine, lines.size() - 1);
            cursorCol = Math.min(cursorCol, lines.get(cursorLine).length());
        }

        public String getText() {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < lines.size(); i++) {
                if (i > 0) sb.append('\n');
                sb.append(lines.get(i));
            }
            return sb.toString();
        }

        private void changed() { if (onChanged != null) onChanged.accept(getText()); updateCompletions(); }

        private void updateCompletions() {
            completions.clear();
            completionI = 0;
            String line = lines.get(cursorLine).toString();
            int pos = Math.min(cursorCol, line.length());
            // reuse same completion source as StarscriptTextBoxRenderer
            new meteordevelopment.meteorclient.gui.utils.StarscriptTextBoxRenderer().getCompletions(line, pos).forEach(c -> {
                if (!completions.contains(c)) completions.add(c);
            });
            if (completions.isEmpty()) return;
            // keep only small list
            if (completions.size() > 8) {
                List<String> trimmed = new ArrayList<>(completions.subList(0, 8));
                completions.clear();
                completions.addAll(trimmed);
            }
        }

        private String currentToken() {
            String line = lines.get(cursorLine).toString();
            int p = Math.min(cursorCol, line.length());
            int s = p;
            while (s > 0) {
                char c = line.charAt(s - 1);
                if (Character.isLetterOrDigit(c) || c == '_' || c == '.') s--;
                else break;
            }
            return line.substring(s, p);
        }

        private void acceptCompletion() {
            if (completions.isEmpty()) return;
            String comp = completions.get(completionI);
            String line = lines.get(cursorLine).toString();
            int p = Math.min(cursorCol, line.length());
            int s = p;
            while (s > 0) {
                char c = line.charAt(s - 1);
                if (Character.isLetterOrDigit(c) || c == '_' || c == '.') s--;
                else break;
            }
            StringBuilder sb = lines.get(cursorLine);
            sb.replace(s, p, comp);
            cursorCol = s + comp.length();
            changed();
        }

        private String signatureHint() {
            String line = lines.get(cursorLine).toString();
            int p = Math.min(cursorCol, line.length());
            // find function name before '('
            int paren = line.lastIndexOf('(', Math.max(0, p - 1));
            if (paren < 0) return "";
            int end = paren;
            int start = end;
            while (start > 0) {
                char c = line.charAt(start - 1);
                if (Character.isLetterOrDigit(c) || c == '_' || c == '.') start--;
                else break;
            }
            String fn = line.substring(start, end).toLowerCase();
            return switch (fn) {
                case "action.say", "action.info", "action.print", "action.command" -> fn + "(text: string)";
                case "action.slot", "action.set_slot", "action.swap_slot", "action.select_slot", "action.hotbar", "slot", "setslot" -> fn + "(slot: 0-8 | 1-9 | \"item_id\")";
                case "action.look" -> "action.look(yaw: number, pitch: number)";
                case "action.press", "action.release" -> fn + "(key: forward/back/left/right/jump/sneak/sprint/attack/use)";
                case "action.wait" -> "action.wait(ticks: number)";
                case "action.sneak", "action.sprint" -> fn + "(enabled: bool)";
                case "action.break_block", "action.interact_block", "breakblock", "interactblock" -> fn + "(x: int, y: int, z: int)";
                case "action.stop", "action.exit" -> fn + "() - остановить макрос";
                case "action.jump", "action.swing", "action.attack", "action.use" -> fn + "()";
                case "player.get_item" -> "player.get_item(slot: number)";
                case "player.count_items" -> "player.count_items(\"minecraft:item_id\")";
                case "player.has_item" -> "player.has_item(\"minecraft:item_id\")";
                case "player.item_in_hand" -> "player.item_in_hand(hand: \"main\"/\"off\")";
                case "meteor.is_module_active" -> "meteor.is_module_active(\"ModuleName\") -> bool";
                case "meteor.get_module_info" -> "meteor.get_module_info(\"ModuleName\")";
                case "meteor.get_module_setting" -> "meteor.get_module_setting(\"ModuleName\", \"SettingName\")";
                case "meteor.list_modules" -> "meteor.list_modules() / meteor.list_modules(\"filter\")";
                case "tostring", "str" -> "toString(value) -> string";
                case "tonumber", "num" -> "toNumber(value) -> number";
                case "toint" -> "toInt(value) -> int";
                case "tobool" -> "toBool(value) -> bool";
                default -> "";
            };
        }

        @Override
        protected void onCalculateSize() {
            double w = 900 * theme.scale(1);
            double lineH = theme.textHeight() + 2;
            double h = Math.max(300 * theme.scale(1), lines.size() * lineH + pad() * 2);
            width = Math.max(minWidth, w);
            height = h;
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            anim += delta;
            double lineH = theme.textHeight() + 2;
            double ty = y + pad();
            double tx = x + pad();
            for (int i = 0; i < lines.size(); i++) {
                renderer.text(lines.get(i).toString(), tx, ty + i * lineH, theme.textColor(), false);
            }
            if (focused) {
                String line = lines.get(cursorLine).toString();
                String before = line.substring(0, Math.min(cursorCol, line.length()));
                double cx = tx + theme.textWidth(before);
                double cy = ty + cursorLine * lineH;
                renderer.quad(cx, cy, 1, theme.textHeight(), theme.textColor());

                String hint = signatureHint();
                if (!hint.isEmpty()) {
                    renderer.text(hint, x + pad(), y + height - pad() - theme.textHeight(), theme.textSecondaryColor(), false);
                }

                if (!completions.isEmpty()) {
                    double cw = 0;
                    for (String c : completions) cw = Math.max(cw, theme.textWidth(c));
                    cw += pad() * 2;
                    double ch = completions.size() * lineH + pad();
                    double px = cx;
                    double py = cy + lineH + 2;
                    meteordevelopment.meteorclient.utils.render.color.Color bg = new meteordevelopment.meteorclient.utils.render.color.Color(20, 20, 20, 225);
                    renderer.quad(px, py, cw, ch, bg);
                    for (int i = 0; i < completions.size(); i++) {
                        boolean sel = i == completionI;
                        if (sel) renderer.quad(px, py + pad() / 2 + i * lineH, cw, lineH, theme.textColor());
                        renderer.text(completions.get(i), px + pad(), py + pad() / 2 + i * lineH, sel ? bg : theme.textColor(), false);
                    }
                }
            }
        }

        @Override
        public boolean onMouseClicked(MouseButtonEvent click, boolean doubled) {
            if (!mouseOver) { focused = false; return false; }
            focused = true;
            double lineH = theme.textHeight() + 2;
            double localY = click.y() - (y + pad());
            int line = (int) (localY / lineH);
            if (line < 0) line = 0;
            if (line >= lines.size()) line = lines.size() - 1;
            cursorLine = line;
            String s = lines.get(cursorLine).toString();
            double localX = click.x() - (x + pad());
            int col = 0;
            double best = Double.MAX_VALUE;
            for (int i = 0; i <= s.length(); i++) {
                double w = theme.textWidth(s.substring(0, i));
                double d = Math.abs(w - localX);
                if (d < best) { best = d; col = i; }
            }
            cursorCol = col;
            updateCompletions();
            return true;
        }

        @Override
        public boolean onCharTyped(CharacterEvent input) {
            if (!focused) return false;
            String chars = input.codepointAsString();
            if (chars == null || chars.isEmpty()) return false;
            for (int i = 0; i < chars.length(); i++) {
                char c = chars.charAt(i);
                if (c < 32 || c == 127) continue;
                lines.get(cursorLine).insert(cursorCol, c);
                cursorCol++;
            }
            changed();
            return true;
        }

        @Override
        public boolean onKeyPressed(KeyEvent input) {
            if (!focused) return false;
            int key = input.key();
            boolean ctrl = (input.modifiers() & (meteordevelopment.meteorclient.utils.Utils.IS_MAC ? com.mojang.blaze3d.platform.InputConstants.MOD_SUPER : com.mojang.blaze3d.platform.InputConstants.MOD_CONTROL)) != 0;
            if (key == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN || key == com.mojang.blaze3d.platform.InputConstants.KEY_NUMPADENTER) {
                StringBuilder line = lines.get(cursorLine);
                String rest = line.substring(cursorCol);
                line.delete(cursorCol, line.length());
                lines.add(cursorLine + 1, new StringBuilder(rest));
                cursorLine++;
                cursorCol = 0;
                changed();
                return true;
            }
            if (key == com.mojang.blaze3d.platform.InputConstants.KEY_BACKSPACE) {
                if (cursorCol > 0) {
                    lines.get(cursorLine).deleteCharAt(cursorCol - 1);
                    cursorCol--;
                    changed();
                } else if (cursorLine > 0) {
                    String cur = lines.remove(cursorLine).toString();
                    cursorLine--;
                    cursorCol = lines.get(cursorLine).length();
                    lines.get(cursorLine).append(cur);
                    changed();
                }
                return true;
            }
            if (key == com.mojang.blaze3d.platform.InputConstants.KEY_DELETE) {
                StringBuilder line = lines.get(cursorLine);
                if (cursorCol < line.length()) {
                    line.deleteCharAt(cursorCol);
                    changed();
                } else if (cursorLine + 1 < lines.size()) {
                    line.append(lines.remove(cursorLine + 1));
                    changed();
                }
                return true;
            }
            if (key == com.mojang.blaze3d.platform.InputConstants.KEY_LEFT) {
                if (cursorCol > 0) cursorCol--;
                else if (cursorLine > 0) { cursorLine--; cursorCol = lines.get(cursorLine).length(); }
                updateCompletions();
                return true;
            }
            if (key == com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT) {
                if (cursorCol < lines.get(cursorLine).length()) cursorCol++;
                else if (cursorLine + 1 < lines.size()) { cursorLine++; cursorCol = 0; }
                updateCompletions();
                return true;
            }
            if (key == com.mojang.blaze3d.platform.InputConstants.KEY_UP) {
                if (!completions.isEmpty()) { completionI = (completionI - 1 + completions.size()) % completions.size(); return true; }
                if (cursorLine > 0) { cursorLine--; cursorCol = Math.min(cursorCol, lines.get(cursorLine).length()); updateCompletions(); }
                return true;
            }
            if (key == com.mojang.blaze3d.platform.InputConstants.KEY_DOWN) {
                if (!completions.isEmpty()) { completionI = (completionI + 1) % completions.size(); return true; }
                if (cursorLine + 1 < lines.size()) { cursorLine++; cursorCol = Math.min(cursorCol, lines.get(cursorLine).length()); updateCompletions(); }
                return true;
            }
            if (key == com.mojang.blaze3d.platform.InputConstants.KEY_HOME) { cursorCol = 0; updateCompletions(); return true; }
            if (key == com.mojang.blaze3d.platform.InputConstants.KEY_END) { cursorCol = lines.get(cursorLine).length(); updateCompletions(); return true; }
            if (key == com.mojang.blaze3d.platform.InputConstants.KEY_TAB) {
                if (!completions.isEmpty()) { acceptCompletion(); return true; }
                lines.get(cursorLine).insert(cursorCol, "  ");
                cursorCol += 2;
                changed();
                return true;
            }
            if (ctrl && key == com.mojang.blaze3d.platform.InputConstants.KEY_A) {
                // select-all not implemented; move to start
                cursorLine = 0; cursorCol = 0; return true;
            }
            return false;
        }

        @Override
        public boolean onKeyRepeated(KeyEvent input) {
            return onKeyPressed(input);
        }
    }

    private static class MacroScriptScreen extends WindowScreen {
        private final Macro macro;
        private WMultilineTextBox editor;

        public MacroScriptScreen(GuiTheme theme, Macro macro) {
            super(theme, "Script - " + macro.name.get());
            this.macro = macro;
        }

        @Override
        public void initWidgets() {
            String text = String.join("\n", macro.messages.get());
            editor = new WMultilineTextBox(text, t -> {});
            editor.minWidth = 900;
            add(editor).expandX().minWidth(900);

            add(theme.horizontalSeparator()).expandX();
            WTable controls = add(theme.table()).expandX().widget();
            WButton save = controls.add(theme.button("Done")).expandX().widget();
            save.action = () -> {
                apply();
                onClose();
            };
        }

        private void apply() {
            String[] parts = editor.getText().replace("\r", "").split("\n", -1);
            List<String> msgs = macro.messages.get();
            msgs.clear();
            for (String p : parts) msgs.add(p);
            // trim trailing empty lines
            for (int i = msgs.size() - 1; i >= 0; i--) {
                if (msgs.get(i) == null || msgs.get(i).trim().isEmpty()) msgs.remove(i);
                else break;
            }
            Macros.get().save();
        }

        @Override
        protected void onClosed() {
            if (editor != null) apply();
        }
    }
}
