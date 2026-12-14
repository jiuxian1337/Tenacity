package dev.tenacity.utils.stats;

public final class StatsResult {

    public enum Status {
        OK,
        NO_PLAYER,
        NO_KEY,
        UNAUTHORIZED,
        BAD_REQUEST,
        NOT_FOUND,
        RATE_LIMITED,
        HTTP_ERROR,
        NETWORK_ERROR,
        BAD_RESPONSE
    }

    public final Status status;
    public final PlayerStats stats;
    public final int httpCode;
    public final String message;
    public final long fetchedAt;

    private StatsResult(Status status, PlayerStats stats, int httpCode, String message) {
        this.status = status;
        this.stats = stats;
        this.httpCode = httpCode;
        this.message = message == null ? "" : message;
        this.fetchedAt = System.currentTimeMillis();
    }

    public static StatsResult ok(PlayerStats stats) {
        return new StatsResult(Status.OK, stats, 200, "");
    }

    public static StatsResult of(Status status, String message) {
        return new StatsResult(status, null, -1, message);
    }

    public static StatsResult of(Status status, int httpCode, String message) {
        return new StatsResult(status, null, httpCode, message);
    }

    public boolean isOk() {
        return status == Status.OK && stats != null;
    }

    public boolean isTransient() {
        return status == Status.NETWORK_ERROR || status == Status.HTTP_ERROR || status == Status.RATE_LIMITED;
    }

    public boolean isNoData() {
        return status == Status.NO_PLAYER || status == Status.OK && stats == null;
    }

    @Override
    public String toString() {
        return "StatsResult{" + status + (httpCode > 0 ? " http=" + httpCode : "") + (message.isEmpty() ? "" : " " + message) + "}";
    }
}
