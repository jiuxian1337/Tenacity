package dev.tenacity.utils.stats;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public final class PlayerStats {

    public final String uuid;
    public final String name;
    public final String rank;
    public final String packageRank;
    public final String rankPlusColor;

    public final int networkLevel;
    public final int bedwarsLevel;

    public final int bwWins;
    public final int bwLosses;
    public final int bwKills;
    public final int bwDeaths;
    public final int bwGames;
    public final int bwFinalKills;
    public final int bwFinalDeaths;
    public final int bwBedsBroken;

    public final int duelsKills;
    public final int duelsDeaths;
    public final int duelsWins;
    public final int duelsLosses;
    public final int duelsElo;

    public final int practiceKills;
    public final int practiceDeaths;

    private PlayerStats(JsonObject player) {
        JsonObject stats = object(player, "stats");
        JsonObject bedwars = object(stats, "Bedwars");
        JsonObject duels = object(stats, "Duels");
        JsonObject practice = object(stats, "Practice");
        JsonObject level = object(player, "level");
        JsonObject bedwarsLevel = object(player, "bedwarsLevel");

        this.uuid = string(player, "uuid", "");
        this.name = string(player, "name", "");
        this.rank = string(player, "rank", "");
        this.packageRank = string(player, "packageRank", "");
        this.rankPlusColor = string(player, "rankPlusColor", "");

        this.networkLevel = integer(level, "lastlevel", -1);
        this.bedwarsLevel = integer(bedwarsLevel, "level", 0);

        this.bwWins = integer(bedwars, "wins_bedwars", 0);
        this.bwLosses = integer(bedwars, "losses_bedwars", 0);
        this.bwKills = integer(bedwars, "kills_bedwars", 0);
        this.bwDeaths = integer(bedwars, "deaths_bedwars", 0);
        this.bwGames = integer(bedwars, "games_played_bedwars", 0);
        this.bwFinalKills = integer(bedwars, "final_kills_bedwars", 0);
        this.bwFinalDeaths = integer(bedwars, "final_deaths_bedwars", 0);
        this.bwBedsBroken = integer(bedwars, "beds_broken_bedwars", 0);

        this.duelsKills = integer(duels, "kills", 0);
        this.duelsDeaths = integer(duels, "deaths", 0);
        this.duelsWins = integer(duels, "wins", 0);
        this.duelsLosses = integer(duels, "losses", 0);
        this.duelsElo = integer(duels, "elo", 0);

        this.practiceKills = integer(practice, "kills", 0);
        this.practiceDeaths = integer(practice, "deaths", 0);
    }

    public static PlayerStats from(JsonObject player) {
        return new PlayerStats(player);
    }

    public double finalKd() {
        if (bwFinalKills <= 0) {
            return 0.0D;
        }
        return (double) bwFinalKills / (double) Math.max(1, bwFinalDeaths);
    }

    public double wlr() {
        return bwLosses > 0 ? (double) bwWins / (double) bwLosses : (double) bwWins;
    }

    public double winRate() {
        return bwGames > 0 ? (double) bwWins / (double) bwGames : 0.0D;
    }

    public double duelsKd() {
        if (duelsKills <= 0) {
            return 0.0D;
        }
        return (double) duelsKills / (double) Math.max(1, duelsDeaths);
    }

    public double duelsWlr() {
        return duelsLosses > 0 ? (double) duelsWins / (double) duelsLosses : (double) duelsWins;
    }

    public double practiceKd() {
        if (practiceKills <= 0) {
            return 0.0D;
        }
        return (double) practiceKills / (double) Math.max(1, practiceDeaths);
    }

    private static JsonObject object(JsonObject parent, String key) {
        if (parent == null) {
            return new JsonObject();
        }
        JsonElement element = parent.get(key);
        return element != null && element.isJsonObject() ? element.getAsJsonObject() : new JsonObject();
    }

    private static String string(JsonObject parent, String key, String fallback) {
        JsonElement element = parent == null ? null : parent.get(key);
        try {
            return element == null || element.isJsonNull() ? fallback : element.getAsString();
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static int integer(JsonObject parent, String key, int fallback) {
        JsonElement element = parent == null ? null : parent.get(key);
        try {
            return element == null || element.isJsonNull() ? fallback : element.getAsInt();
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    @Override
    public String toString() {
        return "PlayerStats{" + name + " level=" + bedwarsLevel + " fkdr=" + StatsText.fmt2(finalKd()) + "}";
    }
}
