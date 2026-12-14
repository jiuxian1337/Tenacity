package dev.tenacity.utils.stats;

import dev.tenacity.module.settings.impl.BooleanSetting;
import dev.tenacity.module.settings.impl.StringSetting;
import dev.tenacity.utils.Utils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class StatsSession implements Utils {

    public static final StringSetting apiKey = new StringSetting("API Key", "");
    public static final BooleanSetting autoWho = new BooleanSetting("Auto /who", true);

    private static final long ECHO_WINDOW = 3_000L;
    private static final int WHO_BUDGET = 3;

    private static volatile List<String> names = Collections.emptyList();
    private static boolean waitingWho;
    private static int whoBudget;
    private static long askedAt;

    private StatsSession() {
    }

    public static void reset() {
        names = Collections.emptyList();
        waitingWho = false;
        whoBudget = 0;
    }

    public static void askWho() {
        if (!autoWho.isEnabled() || mc.thePlayer == null || mc.theWorld == null) {
            return;
        }
        armWhoEcho();
        mc.thePlayer.sendChatMessage("/who");
    }

    public static void armWhoEcho() {
        askedAt = System.currentTimeMillis();
        waitingWho = true;
        whoBudget = WHO_BUDGET;
    }

    public static void ensureRoster() {
        if (names.isEmpty()) {
            askWho();
        } else {
            refreshAll();
        }
    }

    public static void onChatLine(String line) {
        if (line == null || line.isEmpty()) {
            return;
        }
        PresenceParser.Event presence = PresenceParser.parse(line);
        if (presence != null) {
            applyPresence(presence);
            return;
        }

        boolean waiting = waitingWho;
        if (waiting && System.currentTimeMillis() - askedAt > ECHO_WINDOW) {
            waitingWho = false;
            waiting = false;
        }
        List<String> parsed = WhoParser.parse(line, waiting);
        if (parsed.isEmpty()) {
            if (waiting && --whoBudget <= 0) {
                waitingWho = false;
            }
            return;
        }
        waitingWho = false;
        names = parsed;
        for (String name : parsed) {
            StatsCache.request(name);
        }
    }

    public static void refreshAll() {
        for (String name : names) {
            StatsCache.request(name, true);
        }
    }

    public static void onKeyChanged() {
        StatsCache.clear();
        refreshAll();
    }

    public static List<String> names() {
        return names;
    }

    public static boolean isListed(String name) {
        return name != null && names.contains(name);
    }

    private static void applyPresence(PresenceParser.Event presence) {
        if (presence.kind == PresenceParser.Kind.LEAVE) {
            return;
        }
        String name = presence.name;
        List<String> current = names;
        if (!current.contains(name)) {
            List<String> next = new ArrayList<>(current.size() + 1);
            next.addAll(current);
            next.add(name);
            names = next;
        }
        StatsCache.request(name);
    }
}
