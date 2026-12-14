package dev.tenacity.ui.sidegui.panels.searchpanel;

import dev.tenacity.Tenacity;
import dev.tenacity.config.ConfigManager;
import dev.tenacity.config.LocalConfig;
import dev.tenacity.scripting.api.Script;
import dev.tenacity.ui.sidegui.SideGUI;
import dev.tenacity.ui.sidegui.panels.Panel;
import dev.tenacity.ui.sidegui.utils.ToggleButton;
import dev.tenacity.utils.objects.Scroll;
import dev.tenacity.utils.render.ColorUtil;
import dev.tenacity.utils.render.RoundedUtil;
import dev.tenacity.utils.render.StencilUtil;

import java.util.ArrayList;
import java.util.List;

public class SearchPanel extends Panel {

    private String searchType = "";
    private String searchTypeHold = "";
    private String searchHold = "";

    private final ToggleButton compactMode = new ToggleButton("Compact Mode");
    private final Scroll searchScroll = new Scroll();

    @Override
    public void initGui() {

    }

    @Override
    public void keyTyped(char typedChar, int keyCode) {

    }

    @Override
    public void drawScreen(int mouseX, int mouseY) {
        tenacityFont18.drawString("Press ESC to return to the menu", getX() + 8,
                getY() + 8 + tenacityBoldFont40.getHeight() + 2, ColorUtil.applyOpacity(getTextColor(), .3f));

        tenacityBoldFont40.drawString("Search Results", getX() + 8, getY() + 8, getTextColor());

        float spacing = 8;
        float backgroundX = getX() + spacing;
        float backgroundY = getY() + (45 + spacing);
        float backgroundWidth = getWidth() - (spacing * 2);
        float backgroundHeight = getHeight() - (45 + spacing * 2);

        RoundedUtil.drawRound(backgroundX, backgroundY, backgroundWidth, backgroundHeight, 5, ColorUtil.tripleColor(27, getAlpha()));

        compactMode.setX(getX() + getWidth() - (compactMode.getWH() + 15));
        compactMode.setY(getY() + 33);
        compactMode.setAlpha(getAlpha());
        compactMode.drawScreen(mouseX, mouseY);

        String search = Tenacity.INSTANCE.getSideGui().getHotbar().searchField.getText();
        List<String> results = collect(search);

        boolean hovering = SideGUI.isHovering(backgroundX, backgroundY, backgroundWidth, backgroundHeight, mouseX, mouseY);
        if (hovering) {
            searchScroll.onScroll(35);
        }

        float lineHeight = 22;
        int maxLines = Math.max(1, (int) ((backgroundHeight - 12) / lineHeight));

        StencilUtil.initStencilToWrite();
        RoundedUtil.drawRound(backgroundX, backgroundY, backgroundWidth, backgroundHeight, 5, ColorUtil.tripleColor(27, getAlpha()));
        StencilUtil.readStencilBuffer(1);

        float y = backgroundY + 6 + searchScroll.getScroll();
        for (String result : results) {
            if (y + lineHeight > backgroundY && y < backgroundY + backgroundHeight) {
                tenacityFont20.drawString(result, backgroundX + 8, y + (lineHeight - tenacityFont20.getHeight()) / 2f, getTextColor());
            }
            y += lineHeight;
        }

        if (results.isEmpty()) {
            tenacityFont20.drawString("No local " + (searchType.equals("Configs") ? "configs" : "scripts") + " found",
                    backgroundX + 8, backgroundY + 8, ColorUtil.applyOpacity(getTextColor(), .4f));
        }

        searchScroll.setMaxScroll(Math.max(0, results.size() * lineHeight - maxLines * lineHeight));

        StencilUtil.uninitStencilBuffer();
    }

    @Override
    public void mouseClicked(int mouseX, int mouseY, int button) {
        compactMode.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY, int state) {

    }

    public void setSearchType(String searchType) {
        this.searchType = searchType;
    }

    private List<String> collect(String search) {
        if (!searchHold.equals(search)) {
            searchScroll.setRawScroll(0);
            searchHold = search;
        }
        if (!searchTypeHold.equals(searchType)) {
            searchScroll.setRawScroll(0);
            searchTypeHold = searchType;
        }

        String query = search == null ? "" : search.toLowerCase();
        List<String> results = new ArrayList<>();

        if ("Configs".equals(searchType)) {
            if (Tenacity.INSTANCE.getConfigManager() != null) {
                Tenacity.INSTANCE.getConfigManager().collectConfigs();
            }
            for (LocalConfig config : ConfigManager.localConfigs) {
                if (matches(config.getName(), query)) {
                    results.add(config.getName());
                }
            }
        } else {
            if (Tenacity.INSTANCE.getScriptManager() != null) {
                for (Script script : Tenacity.INSTANCE.getScriptManager().getScripts()) {
                    if (matches(script.getName(), query)) {
                        results.add(script.getName() + " §7- " + script.getAuthor());
                    }
                }
            }
        }

        results.sort(String.CASE_INSENSITIVE_ORDER);
        return results;
    }

    private boolean matches(String text, String query) {
        return text != null && (query.isEmpty() || text.toLowerCase().contains(query));
    }

}
