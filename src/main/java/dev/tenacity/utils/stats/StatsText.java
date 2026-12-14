package dev.tenacity.utils.stats;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class StatsText {

    public static final String[] MODES = {"Bedwars", "Duels", "Practice"};
    public static final String[] LEVEL_HEAD_MODES = {"Level", "FKDR", "Wins", "Games", "Duels KD", "Duels Wins", "Practice Kills"};

    public static final String MODE_BEDWARS = "Bedwars";
    public static final String MODE_DUELS = "Duels";
    public static final String MODE_PRACTICE = "Practice";

    private static final String GRAY = "\u00a77";
    private static final String WHITE = "\u00a7f";
    private static final String YELLOW = "\u00a7e";
    private static final String BLUE = "\u00a79";
    private static final String PURPLE = "\u00a75";
    private static final String RED = "\u00a7c";

    private static final double BOUND_GRAY = 0.7D;
    private static final double BOUND_WHITE = 2.0D;
    private static final double BOUND_YELLOW = 5.0D;
    private static final double BOUND_BLUE = 10.0D;
    private static final double BOUND_PURPLE = 40.0D;
    private static final int WINS_THRESHOLD = 1000;

    private static final String STAFF_MARK = "\u00a7c[\u00a79T\u00a7c]";
    private static final Map<String, String> COLORS = new HashMap<>();
    private static final Map<String, String> RANKS = new HashMap<>();

    private static final Comparator<Row> KNOWN_ORDER = (first, second) -> {
        int primary = Double.compare(second.sortKey, first.sortKey);
        if (primary != 0) {
            return primary;
        }
        int secondary = Double.compare(second.sortKey2, first.sortKey2);
        return secondary != 0 ? secondary : first.name.compareToIgnoreCase(second.name);
    };

    private static final Comparator<Row> PENDING_ORDER = (first, second) -> first.name.compareToIgnoreCase(second.name);

    static {
        String[] colorNames = {"BLACK", "DARK_BLUE", "DARK_GREEN", "DARK_AQUA", "DARK_RED", "DARK_PURPLE",
                "GOLD", "GRAY", "DARK_GRAY", "BLUE", "GREEN", "AQUA", "RED", "LIGHT_PURPLE", "YELLOW", "WHITE"};
        for (int i = 0; i < colorNames.length; i++) {
            COLORS.put(colorNames[i], "\u00a7" + "0123456789abcdef".charAt(i));
        }

        RANKS.put("DEFAULT", "");
        RANKS.put("V", "\u00a7a[VIP]");
        RANKS.put("VIP", "\u00a7a[VIP]");
        RANKS.put("VIP_PLUS", "\u00a7a[VIP\u00a76+\u00a7a]");
        RANKS.put("MVP", "\u00a7b[MVP]");
        RANKS.put("MVP_PLUS", "\u00a7b[MVP\u00a7c+\u00a7b]");
        RANKS.put("MVP_PLUS_PLUS", "\u00a76[MVP\u00a7c++\u00a76]");
        RANKS.put("YOUTUBE", "\u00a7c[\u00a7fYOUTUBE\u00a7c]");
        RANKS.put("BILIBILI", "\u00a7d[Bilibili]");
        RANKS.put("OWNER", STAFF_MARK);
        RANKS.put("ADMIN", STAFF_MARK);
        RANKS.put("GM", STAFF_MARK);
        RANKS.put("GAME_MASTER", STAFF_MARK);
        RANKS.put("BUILD", STAFF_MARK);
        RANKS.put("BUILD_PLUS", STAFF_MARK);
        RANKS.put("BUILDER", STAFF_MARK);
        RANKS.put("HELPER", "");
        RANKS.put("STAFFALT", "");
    }

    private StatsText() {
    }

    public static final class Row {
        public final String name;
        public final String text;
        public final String tierColor;
        public final double sortKey;
        public final double sortKey2;
        public final boolean known;

        private Row(String name, String text, String tierColor, double sortKey, double sortKey2, boolean known) {
            this.name = name;
            this.text = text;
            this.tierColor = tierColor;
            this.sortKey = sortKey;
            this.sortKey2 = sortKey2;
            this.known = known;
        }
    }

    public static String mode(String mode) {
        for (String candidate : MODES) {
            if (candidate.equalsIgnoreCase(mode)) {
                return candidate;
            }
        }
        return MODE_BEDWARS;
    }

    public static List<Row> rows(List<String> names, String mode, int maxRows) {
        Set<String> unique = new LinkedHashSet<>();
        if (names != null) {
            for (String name : names) {
                if (name != null && !name.isEmpty()) {
                    unique.add(name);
                }
            }
        }

        String selected = mode(mode);
        List<Row> known = new ArrayList<>(unique.size());
        List<Row> pending = new ArrayList<>(unique.size());
        for (String name : unique) {
            StatsResult result = StatsCache.peek(name);
            if (result != null && result.isOk() && result.stats != null) {
                known.add(ofStats(result.stats, name, selected));
            } else {
                pending.add(ofPending(name, result));
            }
        }
        known.sort(KNOWN_ORDER);
        pending.sort(PENDING_ORDER);

        List<Row> rows = new ArrayList<>(known.size() + pending.size());
        rows.addAll(known);
        rows.addAll(pending);
        if (maxRows > 0 && rows.size() > maxRows) {
            return new ArrayList<>(rows.subList(0, maxRows));
        }
        return rows;
    }

    private static Row ofStats(PlayerStats stats, String lookupName, String mode) {
        String name = stats.name == null || stats.name.isEmpty() ? lookupName : stats.name;
        String text = nameWithPrefix(stats, name) + " \u00a78| " + line(stats, mode);
        return new Row(name, text, tierColor(stats, mode), sortKey(stats, mode), sortKey2(stats, mode), true);
    }

    private static String line(PlayerStats stats, String mode) {
        if (MODE_DUELS.equals(mode)) {
            return "\u00a77KD " + bucket(stats.duelsKd()) + fmt2(stats.duelsKd())
                    + " \u00a78| \u00a77WLR " + bucket(stats.duelsWlr()) + fmt2(stats.duelsWlr())
                    + " \u00a78| \u00a77ELO \u00a7f" + stats.duelsElo;
        }
        if (MODE_PRACTICE.equals(mode)) {
            return "\u00a77K/D " + bucket(stats.practiceKd()) + fmt2(stats.practiceKd())
                    + " \u00a78| \u00a77K \u00a7f" + stats.practiceKills
                    + " \u00a78| \u00a77D \u00a7f" + stats.practiceDeaths;
        }
        return "\u00a77Lv " + colorForLevel(stats.bedwarsLevel) + stats.bedwarsLevel
                + " \u00a78| \u00a77FKDR " + bucket(stats.finalKd()) + fmt2(stats.finalKd())
                + " \u00a78| \u00a77WLR " + bucket(stats.wlr()) + fmt2(stats.wlr());
    }

    private static Row ofPending(String name, StatsResult result) {
        String state;
        if (result == null) {
            state = "\u00a78querying";
        } else if (result.isOk()) {
            state = "\u00a78no data";
        } else {
            switch (result.status) {
                case NOT_FOUND:
                case NO_PLAYER:
                    state = "\u00a78no record";
                    break;
                case RATE_LIMITED:
                    state = "\u00a78rate limited";
                    break;
                case NETWORK_ERROR:
                    state = "\u00a78network error";
                    break;
                case UNAUTHORIZED:
                case NO_KEY:
                    state = "\u00a78invalid key";
                    break;
                default:
                    state = "\u00a78lookup failed";
                    break;
            }
        }
        return new Row(name, GRAY + name + " \u00a78| " + state, GRAY, -1.0D, -1.0D, false);
    }

    private static String tierColor(PlayerStats stats, String mode) {
        if (MODE_DUELS.equals(mode)) {
            return bucket(stats.duelsKd());
        }
        if (MODE_PRACTICE.equals(mode)) {
            return bucket(stats.practiceKd());
        }
        return bucket(stats.finalKd());
    }

    private static double sortKey(PlayerStats stats, String mode) {
        if (MODE_DUELS.equals(mode)) {
            return stats.duelsKills;
        }
        if (MODE_PRACTICE.equals(mode)) {
            return stats.practiceKills;
        }
        return stats.bedwarsLevel;
    }

    private static double sortKey2(PlayerStats stats, String mode) {
        if (MODE_DUELS.equals(mode)) {
            return stats.duelsKd();
        }
        if (MODE_PRACTICE.equals(mode)) {
            return stats.practiceKd();
        }
        return stats.bwKills;
    }

    public static String header(String mode) {
        if (MODE_DUELS.equals(mode)) {
            return "Duels";
        }
        if (MODE_PRACTICE.equals(mode)) {
            return "Practice";
        }
        return "Bed Wars";
    }

    public static String levelHead(PlayerStats stats, String mode) {
        if (stats == null) {
            return "";
        }
        if ("FKDR".equalsIgnoreCase(mode)) {
            return "\u00a7fBedwars FKDR: " + bucket(stats.finalKd()) + fmt2(stats.finalKd());
        }
        if ("Wins".equalsIgnoreCase(mode)) {
            return "\u00a7fBedwars Wins: " + colorForWins(stats.bwWins) + stats.bwWins;
        }
        if ("Games".equalsIgnoreCase(mode)) {
            return "\u00a7fBedwars Games: \u00a7e" + stats.bwGames;
        }
        if ("Duels KD".equalsIgnoreCase(mode)) {
            return "\u00a7fDuels KD: \u00a7e" + fmt2(stats.duelsKd());
        }
        if ("Duels Wins".equalsIgnoreCase(mode)) {
            return "\u00a7fDuels Wins: " + colorForWins(stats.duelsWins) + stats.duelsWins;
        }
        if ("Practice Kills".equalsIgnoreCase(mode)) {
            return "\u00a7fPractice Kills: \u00a7e" + stats.practiceKills;
        }
        return "\u00a7fBedwars Lv: " + colorForLevel(stats.bedwarsLevel) + stats.bedwarsLevel;
    }

    public static String describe(StatsResult result) {
        if (result == null) {
            return "\u00a77No result yet, try .stats status in a moment";
        }
        switch (result.status) {
            case OK:
                return "\u00a7akey is valid \u00a77(stats returned)";
            case UNAUTHORIZED:
                return "\u00a7cInvalid key \u00a77(HTTP 401/403, get a new one with /api new)";
            case NO_KEY:
                return "\u00a7cKey is empty \u00a77use .stats key <key>";
            case NOT_FOUND:
            case NO_PLAYER:
                return "\u00a7akey is valid \u00a77(this name has no data)";
            case RATE_LIMITED:
                return "\u00a7ekey works but is rate limited \u00a77retry later";
            case NETWORK_ERROR:
                return "\u00a7cNetwork failed while verifying \u00a77: " + result.message;
            default:
                return "\u00a7cLookup failed \u00a77: " + result.status + (result.message.isEmpty() ? "" : " " + result.message);
        }
    }

    public static String prefix(String rank, String packageRank, String plusColor) {
        String template = template(rank);
        if (template == null || template.isEmpty()) {
            template = template(packageRank);
        }
        if (template == null || template.isEmpty()) {
            return "";
        }
        return applyPlusColor(template, plusColor);
    }

    public static String nameColor(String rank, String packageRank, String plusColor) {
        String prefix = prefix(rank, packageRank, plusColor);
        int index = prefix.lastIndexOf('\u00a7');
        if (index < 0 || index + 1 >= prefix.length()) {
            return GRAY;
        }
        return prefix.substring(index, index + 2);
    }

    public static String nameWithPrefix(PlayerStats stats, String name) {
        String rank = stats.rank;
        String packageRank = stats.packageRank;
        String plusColor = stats.rankPlusColor;
        String prefix = prefix(rank, packageRank, plusColor);
        if (prefix.isEmpty()) {
            return GRAY + name;
        }
        return prefix + " " + nameColor(rank, packageRank, plusColor) + name;
    }

    public static String bucket(double value) {
        if (Double.isNaN(value) || value < BOUND_GRAY) {
            return GRAY;
        }
        if (value < BOUND_WHITE) {
            return WHITE;
        }
        if (value < BOUND_YELLOW) {
            return YELLOW;
        }
        if (value < BOUND_BLUE) {
            return BLUE;
        }
        if (value < BOUND_PURPLE) {
            return PURPLE;
        }
        return RED;
    }

    public static String colorForWins(int wins) {
        return wins > WINS_THRESHOLD ? WHITE : GRAY;
    }

    public static String colorForLevel(int level) {
        if (level < 100 || level >= 1000) {
            return GRAY;
        }
        switch (level / 100) {
            case 1:
                return WHITE;
            case 2:
                return "\u00a76";
            case 3:
                return "\u00a7b";
            case 4:
                return "\u00a72";
            case 5:
                return "\u00a73";
            case 6:
                return "\u00a74";
            case 7:
                return "\u00a7d";
            case 8:
                return "\u00a71";
            default:
                return PURPLE;
        }
    }

    public static int argb(String code, int alpha) {
        int rgb = 0xAAAAAA;
        if (code != null && code.length() >= 2 && code.charAt(0) == '\u00a7') {
            int index = "0123456789abcdef".indexOf(Character.toLowerCase(code.charAt(1)));
            if (index >= 0) {
                int[] table = {0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
                        0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};
                rgb = table[index];
            }
        }
        return (alpha << 24) | rgb;
    }

    public static String fmt2(double value) {
        long scaled = Math.round(value * 100.0D);
        long integer = scaled / 100L;
        long fraction = Math.abs(scaled % 100L);
        return integer + "." + (fraction < 10L ? "0" : "") + fraction;
    }

    private static String template(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        return normalized.isEmpty() ? null : RANKS.get(normalized);
    }

    private static String applyPlusColor(String text, String plusColor) {
        if (plusColor == null || plusColor.trim().isEmpty()) {
            return text;
        }
        String code = COLORS.get(plusColor.trim().toUpperCase(Locale.ROOT));
        if (code == null) {
            return text;
        }
        int plus = text.indexOf('+');
        if (plus < 0) {
            return text;
        }
        int index = text.lastIndexOf('\u00a7', plus);
        if (index < 0 || plus - index != 2) {
            return text;
        }
        return text.substring(0, index) + code + text.substring(plus);
    }
}
