package dev.tenacity.module.impl.render;

import dev.tenacity.Tenacity;
import dev.tenacity.event.api.annotations.EventTarget;
import dev.tenacity.event.impl.render.Render2DEvent;
import dev.tenacity.module.Category;
import dev.tenacity.module.Module;
import dev.tenacity.module.settings.impl.ModeSetting;
import dev.tenacity.module.settings.impl.NumberSetting;
import dev.tenacity.utils.objects.Dragging;
import dev.tenacity.utils.render.RoundedUtil;
import dev.tenacity.utils.stats.StatsSession;
import dev.tenacity.utils.stats.StatsText;
import net.minecraft.client.gui.Gui;

import java.awt.*;
import java.util.List;

public class StatsOverlay extends Module {

    private final ModeSetting mode = new ModeSetting("Mode", StatsText.MODE_BEDWARS, StatsText.MODES);
    private final NumberSetting maxRows = new NumberSetting("Max Rows", 8, 30, 1, 1);
    private final Dragging dragging = Tenacity.INSTANCE.createDrag(this, "statsOverlay", 4, 220);

    private float width;
    private float height;

    public StatsOverlay() {
        super("StatsOverlay", Category.RENDER, "Shows bedwars stats of players in your game");
        this.addSettings(mode, maxRows, StatsSession.autoWho, StatsSession.apiKey);
    }

    @EventTarget
    public void onRender2DEvent(Render2DEvent event) {
        if (!isInGame()) {
            return;
        }

        String selected = StatsText.mode(mode.getMode());
        List<StatsText.Row> rows = StatsText.rows(StatsSession.names(), selected, maxRows.getValue().intValue());
        boolean waiting = rows.isEmpty();
        boolean hasKey = !StatsSession.apiKey.getString().trim().isEmpty();
        String header = hasKey ? StatsText.header(selected) : "\u00a7cNo API Key";
        String waitingText = hasKey ? "\u00a77Waiting for /who..." : "\u00a77Set a key: .stats key <key>";

        float x = dragging.getX();
        float y = dragging.getY();
        float headerHeight = tenacityBoldFont18.getHeight() + 7;
        float rowHeight = tenacityFont16.getHeight() + 4;
        float contentWidth = tenacityBoldFont18.getStringWidth(header);
        if (waiting) {
            contentWidth = Math.max(contentWidth, tenacityFont16.getStringWidth(waitingText));
        } else {
            for (StatsText.Row row : rows) {
                contentWidth = Math.max(contentWidth, tenacityFont16.getStringWidth(row.text));
            }
        }

        width = contentWidth + 14;
        height = headerHeight + (waiting ? 1 : rows.size()) * rowHeight + 3;
        dragging.setWidth(width);
        dragging.setHeight(height);

        RoundedUtil.drawRound(x, y, width, height, 4, new Color(0, 0, 0, 140));
        Gui.drawRect2(x, y + 1, width, 1, HUDMod.getClientColors().getFirst().getRGB());
        tenacityBoldFont18.drawString(header, x + 6, y + 3, -1, true);

        float rowY = y + headerHeight;
        if (waiting) {
            tenacityFont16.drawString(waitingText, x + 8, rowY, -1);
        } else {
            for (StatsText.Row row : rows) {
                Gui.drawRect2(x + 3, rowY + 1, 1.5, rowHeight - 2, StatsText.argb(row.tierColor, 255));
                tenacityFont16.drawString(row.text, x + 8, rowY + 1, -1);
                rowY += rowHeight;
            }
        }
    }

    @Override
    public void onEnable() {
        super.onEnable();
        StatsSession.ensureRoster();
    }
}
