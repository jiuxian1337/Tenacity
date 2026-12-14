package dev.tenacity.utils.stats;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PresenceParser {

    public enum Kind {
        JOIN,
        LEAVE
    }

    public static final class Event {
        public final Kind kind;
        public final String name;

        Event(Kind kind, String name) {
            this.kind = kind;
            this.name = name;
        }
    }

    private static final Pattern COLOR = Pattern.compile("[\u00a7&][0-9a-fk-orA-FK-OR]");
    private static final Pattern LEAD_TAG = Pattern.compile("^\\s*(?:\\[[^\\]\\n]{1,24}\\]|【[^】\\n]{1,24}】)\\s*");
    private static final Pattern LEAD_WORD =
            Pattern.compile("^\\s*(?:玩家|欢迎|Welcome)\\s*[:：,]?\\s*", Pattern.CASE_INSENSITIVE);
    private static final Pattern EDGE_HEAD = Pattern.compile("^\\s*[>\u00bb\u25b6\u2192=*|\u00b7\\-\u2013\u2014]+\\s*");
    private static final Pattern EDGE_TAIL = Pattern.compile("\\s*[<\u00ab\u25c0\u2190=*|\u00b7\\-\u2013\u2014]+\\s*$");

    private static final String NAME = "([A-Za-z0-9_]{1,16})";
    private static final String PLACE =
            "(?!(?:我们|你们|他们|她们|它们|咱们|大家|了|已|已经))"
                    + "[\\u4e00-\\u9fa5A-Za-z0-9_#\\-]{1,10}"
                    + "(?<![吧吗呢啊哦呀啦嘛么])";
    private static final String PLACE_OPT = "(?:" + PLACE + ")?";
    private static final String VERB_JOIN =
            "(?:joined(?: the (?:game|server|lobby))?|has joined(?: the (?:game|server|lobby))?"
                    + "|join|entered(?: the (?:game|server|lobby))?|logged (?:in|into)|connected"
                    + "|加入了?" + PLACE_OPT + "|进入了?" + PLACE_OPT + "|上线了?" + PLACE_OPT
                    + "|登录了?" + PLACE_OPT + ")";
    private static final String VERB_LEAVE =
            "(?:left(?: the (?:game|server|lobby))?|quit|disconnected|logged out|connection lost"
                    + "|离开了?" + PLACE_OPT + "|退出了?" + PLACE_OPT + "|下线了?" + PLACE_OPT + ")";
    private static final String ADVERB = "(?:已|已经|第一次|首次|第1次|刚刚|刚|也|又)?";

    private static final Pattern JOIN = Pattern.compile(
            "^" + NAME + "\\s*" + ADVERB + "\\s*" + VERB_JOIN + "\\s*[.!！。~～]*$", Pattern.CASE_INSENSITIVE);
    private static final Pattern LEAVE = Pattern.compile(
            "^" + NAME + "\\s*" + ADVERB + "\\s*" + VERB_LEAVE + "\\s*[.!！。~～]*$", Pattern.CASE_INSENSITIVE);

    private PresenceParser() {
    }

    public static Event parse(String plainLine) {
        if (plainLine == null) {
            return null;
        }
        String line = COLOR.matcher(plainLine).replaceAll("").trim();
        if (line.isEmpty()) {
            return null;
        }
        String bare = stripLead(line);
        Matcher join = JOIN.matcher(bare);
        if (join.matches()) {
            return new Event(Kind.JOIN, join.group(1));
        }
        Matcher leave = LEAVE.matcher(bare);
        if (leave.matches()) {
            return new Event(Kind.LEAVE, leave.group(1));
        }
        return null;
    }

    private static String stripLead(String line) {
        String out = line;
        for (int i = 0; i < 4; i++) {
            String next = EDGE_HEAD.matcher(out).replaceFirst("");
            next = LEAD_TAG.matcher(next).replaceFirst("");
            next = LEAD_WORD.matcher(next).replaceFirst("");
            next = EDGE_TAIL.matcher(next).replaceFirst("");
            if (next.equals(out)) {
                return out;
            }
            out = next;
        }
        return out;
    }
}
