package dev.tenacity.utils.stats;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public final class StatsApi {

    public static final String BASE_URL = "https://api.trystage.cn";

    private static final int CONNECT_TIMEOUT = 1500;
    private static final int READ_TIMEOUT = 2500;
    private static final String USER_AGENT = "Tenacity";

    private StatsApi() {
    }

    public static StatsResult fetch(String name, String apiKey) {
        if (name == null || name.trim().isEmpty()) {
            return StatsResult.of(StatsResult.Status.BAD_REQUEST, "empty name");
        }
        String key = apiKey == null ? "" : apiKey.trim();
        if (key.isEmpty()) {
            return StatsResult.of(StatsResult.Status.NO_KEY, "api key not set");
        }

        int code;
        String body;
        try {
            HttpURLConnection connection = (HttpURLConnection) new URL(playerUrl(name.trim(), key)).openConnection();
            connection.setRequestProperty("User-Agent", USER_AGENT);
            connection.setRequestProperty("Accept", "application/json");
            connection.setConnectTimeout(CONNECT_TIMEOUT);
            connection.setReadTimeout(READ_TIMEOUT);
            code = connection.getResponseCode();
            body = read(code / 100 == 2 ? connection.getInputStream() : connection.getErrorStream());
            connection.disconnect();
        } catch (IOException | RuntimeException e) {
            return StatsResult.of(StatsResult.Status.NETWORK_ERROR, shortReason(e));
        }

        StatsResult mapped = mapHttp(code);
        if (mapped != null) {
            return mapped;
        }

        JsonObject root;
        try {
            JsonElement element = JsonParser.parseString(body);
            if (element == null || !element.isJsonObject()) {
                return StatsResult.of(StatsResult.Status.BAD_RESPONSE, "root is not object");
            }
            root = element.getAsJsonObject();
        } catch (RuntimeException e) {
            return StatsResult.of(StatsResult.Status.BAD_RESPONSE, "invalid json");
        }

        if (!bool(root, "success", false)) {
            String cause = string(root, "cause", "");
            if (cause.toLowerCase(Locale.ROOT).contains("key")) {
                return StatsResult.of(StatsResult.Status.UNAUTHORIZED, code, cause);
            }
            return StatsResult.of(StatsResult.Status.NO_PLAYER, cause.isEmpty() ? "success=false" : cause);
        }

        JsonElement playerElement = root.get("player");
        if (playerElement == null || !playerElement.isJsonObject()) {
            return StatsResult.of(StatsResult.Status.NO_PLAYER, "player=null");
        }
        try {
            return StatsResult.ok(PlayerStats.from(playerElement.getAsJsonObject()));
        } catch (RuntimeException e) {
            return StatsResult.of(StatsResult.Status.BAD_RESPONSE, "model");
        }
    }

    public static String playerUrl(String name, String key) {
        return BASE_URL + "/v1/player?key=" + encode(key) + "&name=" + encode(name);
    }

    private static StatsResult mapHttp(int code) {
        if (code >= 200 && code < 300) {
            return null;
        }
        if (code == 400) {
            return StatsResult.of(StatsResult.Status.BAD_REQUEST, code, "bad request");
        }
        if (code == 401 || code == 403) {
            return StatsResult.of(StatsResult.Status.UNAUTHORIZED, code, "api key rejected");
        }
        if (code == 404) {
            return StatsResult.of(StatsResult.Status.NOT_FOUND, code, "endpoint not found");
        }
        if (code == 429) {
            return StatsResult.of(StatsResult.Status.RATE_LIMITED, code, "rate limited");
        }
        return StatsResult.of(StatsResult.Status.HTTP_ERROR, code, "http " + code);
    }

    private static String read(InputStream stream) {
        if (stream == null) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line);
            }
        } catch (IOException ignored) {
        }
        return builder.toString();
    }

    private static String encode(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (IOException e) {
            return value;
        }
    }

    private static boolean bool(JsonObject object, String key, boolean fallback) {
        JsonElement element = object.get(key);
        try {
            return element == null || element.isJsonNull() ? fallback : element.getAsBoolean();
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static String string(JsonObject object, String key, String fallback) {
        JsonElement element = object.get(key);
        try {
            return element == null || element.isJsonNull() ? fallback : element.getAsString();
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static String shortReason(Throwable throwable) {
        String message = throwable.getMessage();
        if (message == null || message.isEmpty()) {
            message = throwable.getClass().getSimpleName();
        }
        return message.length() > 80 ? message.substring(0, 80) : message;
    }
}
