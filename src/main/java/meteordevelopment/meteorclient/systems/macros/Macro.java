/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.macros;

import com.google.gson.JsonObject;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.gui.utils.StarscriptTextBoxRenderer;
import meteordevelopment.meteorclient.mc.Nbt;
import meteordevelopment.meteorclient.mc.Vanilla;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.utils.misc.ISerializable;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.misc.MeteorStarscript;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.meteordev.starscript.Script;
import org.meteordev.starscript.value.Value;

import java.util.*;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class Macro implements ISerializable<Macro> {
    public final Settings settings = new Settings();
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    public Setting<String> name = sgGeneral.add(new StringSetting.Builder()
        .name("name")
        .description("The name of the macro.")
        .build()
    );

    public Setting<List<String>> messages = sgGeneral.add(new StringListSetting.Builder()
        .name("messages")
        .description("Starscript lines to execute.")
        .renderer(StarscriptTextBoxRenderer.class)
        .build()
    );

    public Setting<Keybind> keybind = sgGeneral.add(new KeybindSetting.Builder()
        .name("keybind")
        .description("The bind to run the macro.")
        .build()
    );

    public final Setting<Boolean> loop = sgGeneral.add(new BoolSetting.Builder()
        .name("loop")
        .description("Run continuously.")
        .defaultValue(false)
        .build()
    );

    public boolean active;
    private int pc;
    private int waitTicks;
    private final Deque<Integer> loopStack = new ArrayDeque<>();
    private List<String> program = Collections.emptyList();

    public Macro() {}
    public Macro(Tag tag) { fromTag((CompoundTag) tag); }
    public Macro(JsonObject json) { fromJson(json); }

    public boolean onAction(boolean isKey, int value, int modifiers) {
        if (!keybind.get().matches(isKey, value, modifiers) || Vanilla.screen() != null) return false;
        return toggle();
    }

    public boolean onAction() { return toggle(); }

    public boolean toggle() {
        active = !active;
        pc = 0;
        waitTicks = 0;
        loopStack.clear();
        program = normalize(messages.get());
        MeteorStarscript.requestedStop = false;
        try {
            if (mc.player != null) ChatUtils.infoPrefix("Macro", (active ? "Started" : "Stopped") + " (highlight)%s(default).", name.get());
        } catch (Throwable ignored) {}
        return true;
    }

    public void stop() { active = false; loopStack.clear(); }

    private List<String> normalize(List<String> src) {
        List<String> out = new ArrayList<>();
        if (src == null) return out;
        for (String raw : src) {
            if (raw == null) continue;
            splitStatements(raw, out);
        }
        // convert braces/keywords to internal form
        List<String> res = new ArrayList<>();
        for (int i = 0; i < out.size(); i++) {
            String line = out.get(i).trim();
            if (line.isEmpty()) continue;
            String lower = line.toLowerCase();

            // } else {  / } else if (...) {
            if (lower.startsWith("}")) {
                String rest = line.substring(1).trim();
                res.add("end");
                if (rest.isEmpty()) continue;
                line = rest;
                lower = line.toLowerCase();
            }

            // strip trailing { for blocks
            boolean openBlock = false;
            if (line.endsWith("{")) {
                openBlock = true;
                line = line.substring(0, line.length() - 1).trim();
                lower = line.toLowerCase();
            }

            // strip trailing ;
            if (line.endsWith(";")) line = line.substring(0, line.length() - 1).trim();
            if (line.isEmpty()) continue;
            lower = line.toLowerCase();

            if (lower.startsWith("if ") || lower.startsWith("if(")) {
                String rest = line.substring(2).trim();
                String[] parts = splitCondAndBody(rest);
                res.add("if " + normalizeCondition(parts[0]));
                if (parts[1] != null && !parts[1].isEmpty()) {
                    List<String> body = new ArrayList<>();
                    splitStatements(parts[1], body);
                    for (String b : body) {
                        String bb = b.trim();
                        if (bb.endsWith(";")) bb = bb.substring(0, bb.length()-1).trim();
                        if (!bb.isEmpty()) res.add(bb);
                    }
                    res.add("end");
                }
                continue;
            }
            if (lower.startsWith("while ") || lower.startsWith("while(")) {
                String rest = line.substring(5).trim();
                String[] parts = splitCondAndBody(rest);
                res.add("while " + normalizeCondition(parts[0]));
                if (parts[1] != null && !parts[1].isEmpty()) {
                    List<String> body = new ArrayList<>();
                    splitStatements(parts[1], body);
                    for (String b : body) {
                        String bb = b.trim();
                        if (bb.endsWith(";")) bb = bb.substring(0, bb.length()-1).trim();
                        if (!bb.isEmpty()) res.add(bb);
                    }
                    res.add("end");
                }
                continue;
            }
            if (lower.startsWith("else if") || lower.startsWith("elif ")) {
                String cond = lower.startsWith("elif ") ? line.substring(5).trim() : line.substring(7).trim();
                // desugar to nested form: else { if cond { ... } } -- user should add extra end; keep simple
                res.add("else");
                res.add("if " + normalizeCondition(cond));
                continue;
            }
            if (lower.equals("else")) { res.add("else"); continue; }
            if (lower.equals("end") || lower.equals("}")) { res.add("end"); continue; }
            if (lower.equals("break") || lower.equals("continue")) { res.add(lower); continue; }

            res.add(line);
            // if it was a block opener without recognized keyword, ignore the brace (treat as no-op)
            if (openBlock && !(lower.startsWith("if") || lower.startsWith("while") || lower.equals("else") || lower.startsWith("else if") || lower.startsWith("elif"))) {
                // plain statement had trailing { - uncommon; keep statement, block will need end
            }
        }
        return res;
    }

    private void splitStatements(String raw, List<String> out) {
        String s = raw.trim();
        if (s.isEmpty() || s.startsWith("#") || s.startsWith("//")) return;
        StringBuilder cur = new StringBuilder();
        boolean inStr = false;
        char strCh = 0;
        int paren = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (inStr) {
                cur.append(c);
                if (c == '\\' && i + 1 < s.length()) { cur.append(s.charAt(++i)); continue; }
                if (c == strCh) inStr = false;
                continue;
            }
            if (c == '"' || c == '\'') { inStr = true; strCh = c; cur.append(c); continue; }
            if (c == '(') { paren++; cur.append(c); continue; }
            if (c == ')') { paren = Math.max(0, paren - 1); cur.append(c); continue; }
            if ((c == ';') && paren == 0) {
                String part = cur.toString().trim();
                if (!part.isEmpty()) out.add(part);
                cur.setLength(0);
                continue;
            }
            if ((c == '{' || c == '}') && paren == 0) {
                String part = cur.toString().trim();
                if (!part.isEmpty()) out.add(part + (c == '{' ? " {" : ""));
                else out.add(String.valueOf(c));
                cur.setLength(0);
                continue;
            }
            cur.append(c);
        }
        String part = cur.toString().trim();
        if (!part.isEmpty()) out.add(part);
    }

    private String normalizeCondition(String cond) {
        cond = cond.trim();
        // strip surrounding parens: if (x) / while (x)
        if (cond.startsWith("(") && cond.endsWith(")")) {
            cond = cond.substring(1, cond.length() - 1).trim();
        }
        // strip trailing {
        if (cond.endsWith("{")) cond = cond.substring(0, cond.length() - 1).trim();
        return cond;
    }

    private String[] splitCondAndBody(String rest) {
        rest = rest.trim();
        if (rest.startsWith("(")) {
            int depth = 0;
            boolean inStr = false;
            char strCh = 0;
            for (int i = 0; i < rest.length(); i++) {
                char c = rest.charAt(i);
                if (inStr) {
                    if (c == '\\' && i + 1 < rest.length()) { i++; continue; }
                    if (c == strCh) inStr = false;
                    continue;
                }
                if (c == '"' || c == '\'') { inStr = true; strCh = c; continue; }
                if (c == '(') depth++;
                else if (c == ')') {
                    depth--;
                    if (depth == 0) {
                        String cond = rest.substring(1, i).trim();
                        String body = rest.substring(i + 1).trim();
                        if (body.startsWith("{")) body = body.substring(1).trim();
                        if (body.isEmpty()) return new String[] {cond, null};
                        return new String[] {cond, body};
                    }
                }
            }
        }
        return new String[] {rest, null};
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (!active || mc.player == null) return;
        if (waitTicks > 0) { waitTicks--; return; }

        List<String> lines = program;
        if (lines.isEmpty()) { stop(); return; }

        int steps = 0;
        while (active && waitTicks <= 0 && steps++ < 1000) {
            if (pc >= lines.size()) {
                if (loop.get()) { pc = 0; loopStack.clear(); continue; }
                stop(); return;
            }

            String raw = lines.get(pc);
            String line = raw == null ? "" : raw.trim();
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("//")) { pc++; continue; }

            String lower = line.toLowerCase();

            if (lower.startsWith("if ") || lower.startsWith("if(")) {
                boolean cond = evalBool(condition(line.substring(2).trim()));
                pc = handleIf(lines, pc, cond);
                continue;
            }
            if (lower.startsWith("while ") || lower.startsWith("while(")) {
                boolean cond = evalBool(condition(line.substring(5).trim()));
                if (!cond) {
                    if (!loopStack.isEmpty() && loopStack.peek() == pc) loopStack.pop();
                    pc = findMatchingEnd(lines, pc) + 1;
                    continue;
                }
                if (loopStack.isEmpty() || loopStack.peek() != pc) loopStack.push(pc);
                pc++;
                continue;
            }
            if (lower.equals("else")) {
                Integer start = loopStack.peek();
                if (start != null) {
                    String s = lines.get(start).trim().toLowerCase();
                    if (s.startsWith("if")) { loopStack.pop(); pc = findMatchingEnd(lines, start) + 1; continue; }
                }
                pc = findMatchingEnd(lines, findIfStart(lines, pc)) + 1;
                continue;
            }
            if (lower.equals("end") || lower.equals("}")) {
                Integer start = loopStack.peek();
                if (start != null) {
                    String s = lines.get(start).trim().toLowerCase();
                    if (s.startsWith("while")) { pc = start; continue; }
                    if (s.startsWith("if")) { loopStack.pop(); pc++; continue; }
                }
                pc++;
                continue;
            }
            if (lower.equals("break")) { pc = breakLoop(lines); continue; }
            if (lower.equals("continue")) { Integer start = loopStack.peek(); if (start != null) pc = start; else pc++; continue; }
            if (lower.equals("stop") || lower.equals("exit") || lower.equals("return")) { stop(); return; }

            // assignment: name = expr
            int eq = assignmentEq(line);
            if (eq > 0) {
                String name = line.substring(0, eq).trim();
                String expr = line.substring(eq + 1).trim();
                Value v = evalValue(expr);
                MeteorStarscript.ss.set(name, v);
                pc++;
                if (MeteorStarscript.requestedStop) { MeteorStarscript.requestedStop = false; stop(); return; }
                continue;
            }

            // normal starscript line
            evalValue(line);
            pc++;

            if (MeteorStarscript.requestedStop) {
                MeteorStarscript.requestedStop = false;
                stop();
                return;
            }
            if (MeteorStarscript.requestedWaitTicks > 0) {
                waitTicks = MeteorStarscript.requestedWaitTicks;
                MeteorStarscript.requestedWaitTicks = 0;
                return;
            }
        }
    }

    private int handleIf(List<String> lines, int ifPc, boolean cond) {
        if (cond) { loopStack.push(ifPc); return ifPc + 1; }
        // skip to else or end
        int depth = 0;
        for (int i = ifPc; i < lines.size(); i++) {
            String l = lines.get(i).trim().toLowerCase();
            if (l.startsWith("if ") || l.startsWith("if(") || l.startsWith("while ") || l.startsWith("while(")) depth++;
            else if (l.equals("end")) { depth--; if (depth == 0) return i + 1; }
            else if (l.equals("else") && depth == 1) { loopStack.push(ifPc); return i + 1; }
        }
        return lines.size();
    }

    private int findIfStart(List<String> lines, int elsePc) {
        int depth = 0;
        for (int i = elsePc; i >= 0; i--) {
            String l = lines.get(i).trim().toLowerCase();
            if (l.equals("end")) depth++;
            else if (l.startsWith("if ") || l.startsWith("if(")) { if (depth == 0) return i; depth--; }
        }
        return 0;
    }

    private int findMatchingEnd(List<String> lines, int start) {
        int depth = 0;
        for (int i = start; i < lines.size(); i++) {
            String l = lines.get(i).trim().toLowerCase();
            if (l.startsWith("if ") || l.startsWith("if(") || l.startsWith("while ") || l.startsWith("while(")) depth++;
            else if (l.equals("end")) { depth--; if (depth == 0) return i; }
        }
        return lines.size() - 1;
    }

    private int findElseOrEnd(List<String> lines, int start) { return findMatchingEnd(lines, start); }

    private int breakLoop(List<String> lines) {
        while (!loopStack.isEmpty()) {
            int start = loopStack.pop();
            String s = lines.get(start).trim().toLowerCase();
            if (s.startsWith("while")) return findMatchingEnd(lines, start) + 1;
        }
        return lines.size();
    }

    private String condition(String s) {
        s = s.trim();
        if (s.endsWith(")")) {
            // if(something) or while(something)
            int open = s.indexOf('(');
            if (open == 0) return s.substring(1, s.length() - 1).trim();
        }
        return s;
    }

    private boolean evalBool(String expr) {
        Value v = evalValue(expr);
        if (v == null || v.isNull()) return false;
        if (v.isBool()) return v.getBool();
        if (v.isNumber()) return v.getNumber() != 0;
        if (v.isString()) return !v.getString().isEmpty();
        return false;
    }

    private Value evalValue(String expr) {
        try {
            String src = expr == null ? "" : expr.trim();
            // Starscript is a template language; bare expressions must be wrapped in braces to execute.
            if (!src.isEmpty() && !(src.startsWith("{") && src.endsWith("}"))) {
                // If it's a plain template with embedded sections, keep as-is; otherwise wrap as expression.
                if (!src.contains("{")) src = "{" + src + "}";
            }
            Script script = MeteorStarscript.compile(src);
            if (script == null) {
                ChatUtils.errorPrefix("Macro", "Compile error: (highlight)%s", expr);
                return Value.null_();
            }
            String res = MeteorStarscript.run(script, new StringBuilder());
            if (res == null) return Value.null_();
            if (res.equalsIgnoreCase("true")) return Value.bool(true);
            if (res.equalsIgnoreCase("false")) return Value.bool(false);
            try { return Value.number(Double.parseDouble(res)); } catch (Exception ignored) {}
            return Value.string(res);
        } catch (Throwable t) {
            try { return evalSimple(expr); }
            catch (Throwable ignored) {
                ChatUtils.errorPrefix("Macro", "Error: (highlight)%s(default) -> %s", expr, t.getMessage());
            }
            return Value.null_();
        }
    }

    private Value evalSimple(String expr) {
        for (String op : new String[]{"==", "!=", ">=", "<=", ">", "<"}) {
            int i = expr.indexOf(op);
            if (i > 0) {
                double a = toNum(evalValue(expr.substring(0, i).trim()));
                double b = toNum(evalValue(expr.substring(i + op.length()).trim()));
                boolean r = switch (op) { case "==" -> a == b; case "!=" -> a != b; case ">=" -> a >= b; case "<=" -> a <= b; case ">" -> a > b; case "<" -> a < b; default -> false; };
                return Value.bool(r);
            }
        }
        throw new RuntimeException();
    }

    private double toNum(Value v) {
        if (v == null || v.isNull()) return 0;
        if (v.isNumber()) return v.getNumber();
        if (v.isBool()) return v.getBool() ? 1 : 0;
        try { return Double.parseDouble(v.toString()); } catch (Exception e) { return 0; }
    }

    private int assignmentEq(String line) {
        // ignore ==, >=, <=, !=
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '=' ) {
                if (i + 1 < line.length() && line.charAt(i + 1) == '=') continue;
                if (i > 0 && (line.charAt(i-1)=='!'||line.charAt(i-1)=='<'||line.charAt(i-1)=='>')) continue;
                String left = line.substring(0,i).trim();
                if (left.matches("[a-zA-Z_][a-zA-Z0-9_\\.]*")) return i;
            }
        }
        return -1;
    }

    @Override
    public CompoundTag toTag() { return meteordevelopment.meteorclient.utils.misc.NbtUtils.jsonToNbt(toJson()); }

    @Override
    public Macro fromTag(CompoundTag tag) { return fromJson(meteordevelopment.meteorclient.utils.misc.NbtUtils.nbtToJson(tag)); }

    @Override
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        JsonObject settingsJson = settings.toJson();
        if (settingsJson != null) json.add("settings", settingsJson);
        return json;
    }

    @Override
    public Macro fromJson(JsonObject json) {
        if (json != null && json.has("settings") && json.get("settings").isJsonObject()) {
            settings.fromJson(json.getAsJsonObject("settings"));
        } else if (json != null) {
            // fallback for bridge-produced format
            settings.fromJson(json);
        }
        return this;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Macro macro = (Macro) o;
        return Objects.equals(macro.name.get(), this.name.get());
    }
}
