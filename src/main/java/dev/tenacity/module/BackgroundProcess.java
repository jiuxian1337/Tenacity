package dev.tenacity.module;

import dev.tenacity.Tenacity;
import dev.tenacity.config.DragManager;
import dev.tenacity.event.api.annotations.EventTarget;
import dev.tenacity.event.impl.game.GameCloseEvent;
import dev.tenacity.event.impl.game.KeyPressEvent;
import dev.tenacity.event.impl.game.TickEvent;
import dev.tenacity.event.impl.game.WorldEvent;
import dev.tenacity.event.impl.player.ChatReceivedEvent;
import dev.tenacity.event.impl.player.PlayerSendMessageEvent;
import dev.tenacity.module.impl.movement.Flight;
import dev.tenacity.module.impl.render.Statistics;
import dev.tenacity.module.impl.render.LevelHead;
import dev.tenacity.module.impl.render.StatsOverlay;
import dev.tenacity.ui.mainmenu.CustomMainMenu;
import dev.tenacity.utils.Utils;
import dev.tenacity.utils.player.ChatUtil;
import dev.tenacity.utils.stats.StatsKey;
import dev.tenacity.utils.stats.StatsSession;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.util.StringUtils;
import net.minecraft.world.World;

import java.util.Arrays;

public class BackgroundProcess implements Utils {

    private World lastStatsWorld;
    private boolean pendingStatsWho;
    private int statsWhoDelay;

    @EventTarget
    public void onKeyPressEvent(KeyPressEvent event) {

        // We should probably have a static arraylist of all the modules instead of creating a new on in getModules()
        for (Module module : Tenacity.INSTANCE.getModuleCollection().getModules()) {
            if (module.getKeybind().getCode() == event.getKey()) {
                module.toggle();
            }
        }
    }

    @EventTarget
    public void onPlayerSendMessageEvent(PlayerSendMessageEvent event) {
        if ("/who".equalsIgnoreCase(event.getMessage().trim())) {
            StatsSession.armWhoEcho();
        }
    }

    @EventTarget
    public void onGameCloseEvent(GameCloseEvent event) {
        Tenacity.INSTANCE.getConfigManager().saveDefaultConfig();
        DragManager.saveDragData();
    }

    @EventTarget
    public void onChatReceivedEvent(ChatReceivedEvent event) {
        if (mc.thePlayer == null) return;
        String message = event.message.getUnformattedText(), strippedMessage = StringUtils.stripControlCodes(message);
        String messageStr = event.message.toString();
        if (!strippedMessage.contains(":") && Arrays.stream(Statistics.KILL_TRIGGERS).anyMatch(strippedMessage.replace(mc.thePlayer.getName(), "*")::contains)) {
            Statistics.killCount++;
        } else if (messageStr.contains("ClickEvent{action=RUN_COMMAND, value='/play ") || messageStr.contains("Want to play again?")) {
            Statistics.gamesPlayed++;
            if (messageStr.contains("You died!")) {
                Statistics.deathCount++;
            }
        }
        StatsSession.onChatLine(strippedMessage);
        String statsKey = StatsKey.capture(event.message);
        if (statsKey != null) {
            StatsSession.apiKey.setString(statsKey);
            StatsSession.onKeyChanged();
            Tenacity.INSTANCE.getConfigManager().saveDefaultConfig();
            ChatUtil.print("Stats API key captured: \u00a7f" + StatsKey.mask(statsKey));
        }
    }

    @EventTarget
    public void onTickEvent(TickEvent event) {
        if (Statistics.endTime == -1 && ((!mc.isSingleplayer() && mc.getCurrentServerData() == null) || mc.currentScreen instanceof CustomMainMenu || mc.currentScreen instanceof GuiMultiplayer || mc.currentScreen instanceof GuiDisconnected)) {
            Statistics.endTime = System.currentTimeMillis();
        } else if (Statistics.endTime != -1 && (mc.isSingleplayer() || mc.getCurrentServerData() != null)) {
            Statistics.reset();
        }
        updateStatsSession();
    }

    private void updateStatsSession() {
        if (mc.theWorld == null || mc.thePlayer == null) {
            if (lastStatsWorld != null) {
                lastStatsWorld = null;
                pendingStatsWho = false;
                StatsSession.reset();
            }
            return;
        }
        if (mc.theWorld != lastStatsWorld) {
            lastStatsWorld = mc.theWorld;
            StatsSession.reset();
            pendingStatsWho = !mc.isSingleplayer() && statsModulesEnabled();
            statsWhoDelay = 40;
            return;
        }
        if (pendingStatsWho && --statsWhoDelay <= 0) {
            pendingStatsWho = false;
            StatsSession.askWho();
        }
    }

    private boolean statsModulesEnabled() {
        return Tenacity.INSTANCE.isEnabled(StatsOverlay.class) || Tenacity.INSTANCE.isEnabled(LevelHead.class);
    }

    @EventTarget
    public void onWorldEvent(WorldEvent event) {
        if (event.isLoad()) {
            Flight.hiddenBlocks.clear();
        }
    }

}
