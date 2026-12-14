package dev.tenacity.utils.stats;

import net.minecraft.event.ClickEvent;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.IChatComponent;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class StatsKey {

    private static final Pattern TOKEN = Pattern.compile(
            "(?i)(?:[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"
                    + "|(?:try|key|api)[-_][A-Za-z0-9]{16,})");
    private static final Pattern HINT = Pattern.compile("(?i)(api[ _-]?key|apikey|\\bkey\\b|密钥|令牌)");
    private static final Pattern COLOR = Pattern.compile("\u00a7[0-9a-fk-orA-FK-OR]");
    private static final long CAPTURE_COOLDOWN = 1_000L;
    private static final int MAX_DEPTH = 8;

    private static long lastCaptureAt;

    private StatsKey() {
    }

    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        String text = COLOR.matcher(raw).replaceAll("");
        StringBuilder builder = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char character = text.charAt(i);
            boolean keep = character >= '0' && character <= '9'
                    || character >= 'a' && character <= 'z'
                    || character >= 'A' && character <= 'Z'
                    || character == '-';
            if (keep) {
                builder.append(character);
            }
        }
        return builder.toString();
    }

    public static boolean isKeyShape(String text) {
        return text != null && TOKEN.matcher(text).matches();
    }

    public static String extract(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        String line = COLOR.matcher(text).replaceAll("").trim();
        if (isKeyShape(line)) {
            return normalize(line);
        }
        if (!HINT.matcher(line).find()) {
            return "";
        }
        Matcher matcher = TOKEN.matcher(line);
        String found = "";
        while (matcher.find()) {
            found = matcher.group();
        }
        return found;
    }

    public static String capture(IChatComponent message) {
        if (message == null) {
            return null;
        }
        List<String> values = new ArrayList<>();
        values.add(message.getUnformattedText());
        collectValues(message, values, 0);
        for (String value : values) {
            String key = extract(value);
            if (key.isEmpty()) {
                continue;
            }
            long now = System.currentTimeMillis();
            if (now - lastCaptureAt < CAPTURE_COOLDOWN) {
                return null;
            }
            lastCaptureAt = now;
            return key;
        }
        return null;
    }

    public static String mask(String key) {
        if (key == null || key.length() <= 12) {
            return "****";
        }
        return key.substring(0, 8) + "\u2026" + key.substring(key.length() - 4);
    }

    private static void collectValues(IChatComponent component, List<String> values, int depth) {
        if (component == null || depth > MAX_DEPTH) {
            return;
        }
        try {
            ChatStyle style = component.getChatStyle();
            if (style != null) {
                ClickEvent clickEvent = style.getChatClickEvent();
                String value = clickEvent == null ? null : clickEvent.getValue();
                if (value != null && !value.isEmpty()) {
                    values.add(value);
                }
            }
            for (IChatComponent sibling : component.getSiblings()) {
                collectValues(sibling, values, depth + 1);
            }
        } catch (RuntimeException ignored) {
        }
    }
}
