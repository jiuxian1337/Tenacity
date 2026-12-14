package dev.tenacity.utils.stats;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class WhoParser {

    private static final Pattern COLOR = Pattern.compile("\u00a7[0-9a-fk-orA-FK-OR]");
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
    private static final Pattern WORD = Pattern.compile("[A-Za-z0-9_]{3,16}");
    private static final Pattern LABEL = Pattern.compile(
            "^(?:在线玩家|当前在线玩家|当前在线|在线|Players online|Online players)\\s*[:：]?\\s*",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern TAG = Pattern.compile("^(?:\\[[^\\]\\n]{1,24}\\]|【[^】\\n]{1,24}】)$");
    private static final Pattern SEP = Pattern.compile("[,\\s]+");
    private static final Set<String> STOP = new HashSet<>(Arrays.asList(
            "is", "am", "are", "was", "were", "be", "been", "and", "or", "the", "of", "to", "in",
            "on", "at", "for", "you", "me", "my", "we", "they", "he", "she", "it", "us", "them",
            "his", "her", "your", "our", "says", "said", "say", "msg", "tell", "wait", "please",
            "hello", "hey", "hi", "gg", "lol", "ok", "okay", "online", "players", "player", "who",
            "list", "now", "here", "anyone", "anybody", "someone", "what", "why", "how"));

    private WhoParser() {
    }

    public static List<String> parse(String line) {
        return parse(line, false);
    }

    public static List<String> parse(String plainLine, boolean allowSingle) {
        if (plainLine == null) {
            return Collections.emptyList();
        }
        String line = COLOR.matcher(plainLine).replaceAll("").trim();
        line = LABEL.matcher(line).replaceFirst("").trim();
        if (line.isEmpty()) {
            return Collections.emptyList();
        }

        if (line.indexOf(',') >= 0) {
            List<String> parts = new ArrayList<>();
            boolean valid = true;
            for (String raw : line.split(",")) {
                String part = raw.trim();
                if (part.isEmpty()) {
                    continue;
                }
                if (!NAME.matcher(part).matches()) {
                    valid = false;
                    break;
                }
                parts.add(part);
            }
            if (valid && !parts.isEmpty() && !hasDuplicate(parts)) {
                return accept(parts, allowSingle);
            }
        }

        List<String> names = new ArrayList<>();
        for (String raw : SEP.split(line)) {
            String token = raw.trim();
            if (token.isEmpty()) {
                continue;
            }
            if (TAG.matcher(token).matches()) {
                continue;
            }
            if (!WORD.matcher(token).matches()) {
                return Collections.emptyList();
            }
            if (STOP.contains(token.toLowerCase(Locale.ROOT))) {
                return Collections.emptyList();
            }
            if (!names.contains(token)) {
                names.add(token);
            }
        }
        return accept(names, allowSingle);
    }

    private static List<String> accept(List<String> names, boolean allowSingle) {
        if (names.size() >= 2 || (allowSingle && names.size() == 1)) {
            return names;
        }
        return Collections.emptyList();
    }

    private static boolean hasDuplicate(List<String> names) {
        Set<String> seen = new HashSet<>();
        for (String name : names) {
            if (!seen.add(name)) {
                return true;
            }
        }
        return false;
    }
}
