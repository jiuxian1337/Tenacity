package dev.tenacity.commands.impl;

import dev.tenacity.Tenacity;
import dev.tenacity.commands.Command;
import dev.tenacity.module.impl.render.LevelHead;
import dev.tenacity.module.impl.render.StatsOverlay;
import dev.tenacity.utils.player.ChatUtil;
import dev.tenacity.utils.stats.StatsCache;
import dev.tenacity.utils.stats.StatsKey;
import dev.tenacity.utils.stats.StatsSession;
import dev.tenacity.utils.stats.StatsText;

public class StatsCommand extends Command {

    public StatsCommand() {
        super("stats", "Looks up bedwars stats of players", ".stats [key <key>|refresh|status]");
    }

    @Override
    public void execute(String[] args) {
        if (args.length == 0) {
            status();
            return;
        }
        if (args[0].equalsIgnoreCase("key")) {
            if (args.length < 2) {
                usage();
                return;
            }
            String key = StatsKey.normalize(join(args, 1));
            if (!StatsKey.isKeyShape(key)) {
                sendChatError("Invalid key format");
                return;
            }
            StatsSession.apiKey.setString(key);
            Tenacity.INSTANCE.getConfigManager().saveDefaultConfig();
            StatsSession.onKeyChanged();
            sendChatWithPrefix("API key saved: \u00a7f" + StatsKey.mask(key));
            verify(key);
            return;
        }
        if (args[0].equalsIgnoreCase("refresh")) {
            StatsSession.refreshAll();
            sendChatWithPrefix("Refreshing \u00a7f" + StatsSession.names().size() + "\u00a77 players");
            return;
        }
        status();
    }

    private void status() {
        String key = StatsSession.apiKey.getString().trim();
        sendChatWithPrefix(key.isEmpty()
                ? "\u00a7cAPI key not set \u00a77use .stats key <key>"
                : "API key: \u00a7a" + StatsKey.mask(key));
        sendChatWithPrefix("Cache: \u00a7f" + StatsCache.cachedCount() + "\u00a77 players, requests \u00a7f"
                + StatsCache.requestCount() + "\u00a77, hits \u00a7f" + StatsCache.hitCount());
        sendChatWithPrefix("Roster: \u00a7f" + StatsSession.names().size() + "\u00a77 players from /who");
        sendChatWithPrefix("Modules: overlay \u00a7f" + state(StatsOverlay.class) + "\u00a77, level head \u00a7f" + state(LevelHead.class));
    }

    private void verify(String key) {
        if (mc.thePlayer == null) {
            return;
        }
        sendChatWithPrefix("Verifying key \u00a7f" + StatsKey.mask(key) + "\u00a77...");
        StatsCache.request(mc.thePlayer.getName(), true,
                (name, result) -> ChatUtil.print(StatsText.describe(result)));
    }

    private String state(Class<? extends dev.tenacity.module.Module> module) {
        return Tenacity.INSTANCE.isEnabled(module) ? "\u00a7aon" : "\u00a7coff";
    }

    private static String join(String[] args, int from) {
        StringBuilder builder = new StringBuilder();
        for (int i = from; i < args.length; i++) {
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(args[i]);
        }
        return builder.toString();
    }
}
