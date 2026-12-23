package meteordevelopment.meteorclient.commands;

import java.util.ArrayList;
import java.util.List;

public final class CommandParser {
    private CommandParser() {}

    public static Parsed parse(String input) {
        List<String> tokens = tokenize(input == null ? "" : input.trim());
        if (tokens.isEmpty()) return new Parsed("", List.of());
        return new Parsed(tokens.get(0), tokens.subList(1, tokens.size()));
    }

    public static List<String> tokenize(String input) {
        List<String> out = new ArrayList<>();
        if (input == null) return out;
        StringBuilder cur = new StringBuilder();
        boolean inQuote = false;
        char quote = 0;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (inQuote) {
                if (c == '\\' && i + 1 < input.length()) {
                    cur.append(input.charAt(++i));
                    continue;
                }
                if (c == quote) {
                    inQuote = false;
                    continue;
                }
                cur.append(c);
                continue;
            }
            if (c == '"' || c == '\'') {
                inQuote = true;
                quote = c;
                continue;
            }
            if (Character.isWhitespace(c)) {
                if (cur.length() > 0) {
                    out.add(cur.toString());
                    cur.setLength(0);
                }
                continue;
            }
            cur.append(c);
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out;
    }

    public record Parsed(String name, List<String> args) {}
}
