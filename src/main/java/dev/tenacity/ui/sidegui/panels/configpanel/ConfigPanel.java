package dev.tenacity.ui.sidegui.panels.configpanel;

import dev.tenacity.Tenacity;
import dev.tenacity.config.ConfigManager;
import dev.tenacity.config.LocalConfig;
import dev.tenacity.ui.sidegui.SideGUI;
import dev.tenacity.ui.sidegui.forms.Form;
import dev.tenacity.ui.sidegui.panels.Panel;
import dev.tenacity.ui.sidegui.utils.ActionButton;
import dev.tenacity.ui.sidegui.utils.ToggleButton;
import dev.tenacity.utils.misc.Multithreading;
import dev.tenacity.utils.objects.Scroll;
import dev.tenacity.utils.render.ColorUtil;
import dev.tenacity.utils.render.RoundedUtil;
import dev.tenacity.utils.render.StencilUtil;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ConfigPanel extends Panel {

    private final ToggleButton loadVisuals = new ToggleButton("Load visuals");
    private final ActionButton saveButton = new ActionButton("Save current config");

    @Getter
    private final List<LocalConfigRect> localConfigRects = new ArrayList<>();

    private final Scroll localConfigScroll = new Scroll();

    @Setter
    private boolean refresh = false;

    public ConfigPanel() {
        refresh();
    }

    @Override
    public void initGui() {
        localConfigScroll.setRawScroll(0);
    }

    @Override
    public void keyTyped(char typedChar, int keyCode) {

    }

    @Override
    public void drawScreen(int mouseX, int mouseY) {
        tenacityBoldFont40.drawString("Configs", getX() + 8, getY() + 8, getTextColor());

        float spacing = 8;
        float headerY = getY() + 58;

        loadVisuals.setX(getX() + getWidth() - (loadVisuals.getWH() + 8));
        loadVisuals.setY(headerY - (loadVisuals.getWH() / 2f));
        loadVisuals.setAlpha(getAlpha());
        loadVisuals.drawScreen(mouseX, mouseY);

        saveButton.setX(getX() + 10);
        saveButton.setWidth(110);
        saveButton.setHeight(15);
        saveButton.setY(headerY - (saveButton.getHeight() / 2f));
        saveButton.setAlpha(getAlpha());
        saveButton.setClickAction(() -> {
            Form saveForm = Tenacity.INSTANCE.getSideGui().displayForm("Save Config");
            saveForm.setUploadAction((name, description) ->
                    Multithreading.runAsync(() -> Tenacity.INSTANCE.getConfigManager().saveConfig(name)));
        });
        saveButton.drawScreen(mouseX, mouseY);

        float backgroundX = getX() + spacing;
        float backgroundY = headerY + 14;
        float backgroundWidth = getWidth() - (spacing * 2);
        float backgroundHeight = getHeight() - ((backgroundY - getY()) + 1 + spacing);

        RoundedUtil.drawRound(backgroundX, backgroundY, backgroundWidth, backgroundHeight, 5, ColorUtil.tripleColor(27, getAlpha()));

        boolean hovering = SideGUI.isHovering(backgroundX, backgroundY, backgroundWidth, backgroundHeight, mouseX, mouseY);
        if (hovering) {
            localConfigScroll.onScroll(35);
        }

        if (refresh) {
            refresh();
            return;
        }

        float configWidth = (backgroundWidth - 36) / 3f;
        float configHeight = 38;

        StencilUtil.initStencilToWrite();
        RoundedUtil.drawRound(backgroundX, backgroundY, backgroundWidth, backgroundHeight, 5, ColorUtil.tripleColor(27, getAlpha()));
        StencilUtil.readStencilBuffer(1);

        int count = 0;
        int rectXSeparation = 0;
        int rectYSeparation = 0;
        for (LocalConfigRect localConfigRect : localConfigRects) {
            localConfigRect.setAlpha(getAlpha());
            localConfigRect.setAccentColor(getAccentColor());

            if (count > 2) {
                rectXSeparation = 0;
                rectYSeparation += configHeight + 12;
                count = 0;
            }

            localConfigRect.setX(backgroundX + 6 + rectXSeparation);
            localConfigRect.setY(backgroundY + 6 + rectYSeparation + localConfigScroll.getScroll());
            localConfigRect.setWidth(configWidth);
            localConfigRect.setHeight(configHeight);

            if (localConfigRect.getY() + localConfigRect.getHeight() > backgroundY
                    && localConfigRect.getY() < backgroundY + backgroundHeight) {
                localConfigRect.setClickable(true);
                localConfigRect.drawScreen(mouseX, mouseY);
            } else {
                localConfigRect.setClickable(false);
            }

            rectXSeparation += localConfigRect.getWidth() + 12;
            count++;
        }

        localConfigScroll.setMaxScroll(rectYSeparation);

        StencilUtil.uninitStencilBuffer();

        ConfigManager.loadVisuals = loadVisuals.isEnabled();
    }

    @Override
    public void mouseClicked(int mouseX, int mouseY, int button) {
        localConfigRects.forEach(localConfigRect -> localConfigRect.mouseClicked(mouseX, mouseY, button));
        loadVisuals.mouseClicked(mouseX, mouseY, button);
        saveButton.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY, int state) {

    }

    public void refresh() {
        Tenacity.INSTANCE.getConfigManager().collectConfigs();

        localConfigRects.clear();
        for (LocalConfig localConfig : ConfigManager.localConfigs) {
            localConfigRects.add(new LocalConfigRect(localConfig));
        }
        localConfigRects.sort(Comparator.<LocalConfigRect>comparingLong(
                rect -> rect.getBfa() == null ? 0L : rect.getBfa().lastModifiedTime().toMillis()).reversed());

        initGui();
        refresh = false;
    }

}
