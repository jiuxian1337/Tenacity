package dev.tenacity.ui.sidegui.panels.scriptpanel;

import dev.tenacity.Tenacity;
import dev.tenacity.scripting.api.Script;
import dev.tenacity.ui.sidegui.SideGUI;
import dev.tenacity.ui.sidegui.panels.Panel;
import dev.tenacity.ui.sidegui.utils.ActionButton;
import dev.tenacity.ui.sidegui.utils.ToggleButton;
import dev.tenacity.utils.misc.IOUtils;
import dev.tenacity.utils.misc.Multithreading;
import dev.tenacity.utils.objects.Scroll;
import dev.tenacity.utils.render.ColorUtil;
import dev.tenacity.utils.render.RoundedUtil;
import dev.tenacity.utils.render.StencilUtil;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

public class ScriptPanel extends Panel {

    private final ToggleButton compactMode = new ToggleButton("Compact Mode");

    @Getter
    private final List<LocalScriptRect> localScriptRects = new ArrayList<>();

    private final Scroll localScriptScroll = new Scroll();

    private final List<ActionButton> actionButtons;

    @Setter
    private boolean refresh;
    private boolean firstRefresh = true;

    public ScriptPanel() {
        actionButtons = new ArrayList<>();
        actionButtons.add(new ActionButton("Open documentation"));
        actionButtons.add(new ActionButton("Open folder"));
        Multithreading.runAsync(() -> {
            refresh();
            firstRefresh = false;
        });
    }

    @Override
    public void initGui() {
        localScriptScroll.setRawScroll(0);
    }

    @Override
    public void keyTyped(char typedChar, int keyCode) {

    }

    @Override
    public void drawScreen(int mouseX, int mouseY) {
        tenacityBoldFont40.drawString("Scripts", getX() + 8, getY() + 8, getTextColor());

        float spacing = 8;
        float backgroundX = getX() + spacing;
        float backgroundY = getY() + 58;
        float backgroundWidth = getWidth() - (spacing * 2);
        float backgroundHeight = getHeight() - ((backgroundY - getY()) + 1 + spacing);

        int additionalSeparation = 0;
        for (ActionButton button : actionButtons) {
            button.setX(getX() + 10 + additionalSeparation);
            button.setWidth(additionalSeparation == 0 ? 110 : 90);
            button.setHeight(15);
            button.setY(backgroundY - (button.getHeight() + spacing));
            button.setAlpha(getAlpha());

            button.setClickAction(() -> {
                switch (button.getName()) {
                    case "Open documentation":
                        IOUtils.openLink("https://scripting.tenacity.dev");
                        break;
                    case "Open folder":
                        IOUtils.openFolder(Tenacity.INSTANCE.getScriptManager().getScriptDirectory());
                        break;
                }
            });

            button.drawScreen(mouseX, mouseY);

            additionalSeparation += button.getWidth() + spacing;
        }

        compactMode.setX(getX() + getWidth() - (compactMode.getWH() + 8));
        compactMode.setY(backgroundY - (compactMode.getWH() + spacing - 5));
        compactMode.setAlpha(getAlpha());
        compactMode.drawScreen(mouseX, mouseY);

        RoundedUtil.drawRound(backgroundX, backgroundY, backgroundWidth, backgroundHeight, 5, ColorUtil.tripleColor(27, getAlpha()));

        boolean hovering = SideGUI.isHovering(backgroundX, backgroundY, backgroundWidth, backgroundHeight, mouseX, mouseY);
        if (hovering) {
            localScriptScroll.onScroll(35);
        }

        if (firstRefresh) return;

        if (refresh) {
            refresh();
            return;
        }

        float localScriptWidth = (backgroundWidth - 36) / 3f;
        float localScriptHeight = compactMode.isEnabled() ? 38 : 90;

        StencilUtil.initStencilToWrite();
        RoundedUtil.drawRound(backgroundX, backgroundY, backgroundWidth, backgroundHeight, 5, ColorUtil.tripleColor(27, getAlpha()));
        StencilUtil.readStencilBuffer(1);

        int count = 0;
        int rectXSeparation = 0;
        int rectYSeparation = 0;
        for (LocalScriptRect localScriptRect : localScriptRects) {
            localScriptRect.setAlpha(getAlpha());
            localScriptRect.setAccentColor(getAccentColor());

            if (count > 2) {
                rectXSeparation = 0;
                rectYSeparation += localScriptHeight + 12;
                count = 0;
            }

            localScriptRect.setX(backgroundX + 6 + rectXSeparation);
            localScriptRect.setY(backgroundY + 6 + rectYSeparation + localScriptScroll.getScroll());
            localScriptRect.setWidth(localScriptWidth);
            localScriptRect.setHeight(localScriptHeight);
            localScriptRect.setCompact(compactMode.isEnabled());

            if (localScriptRect.getY() + localScriptRect.getHeight() > backgroundY
                    && localScriptRect.getY() < backgroundY + backgroundHeight) {
                localScriptRect.setClickable(true);
                localScriptRect.drawScreen(mouseX, mouseY);
            } else {
                localScriptRect.setClickable(false);
            }

            rectXSeparation += localScriptRect.getWidth() + 12;
            count++;
        }

        localScriptScroll.setMaxScroll(rectYSeparation);

        StencilUtil.uninitStencilBuffer();
    }

    @Override
    public void mouseClicked(int mouseX, int mouseY, int button) {
        localScriptRects.forEach(localScriptRect -> localScriptRect.mouseClicked(mouseX, mouseY, button));
        compactMode.mouseClicked(mouseX, mouseY, button);
        actionButtons.forEach(actionButton -> actionButton.mouseClicked(mouseX, mouseY, button));
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY, int state) {

    }

    public void refresh() {
        Tenacity.INSTANCE.getScriptManager().reloadScripts();

        localScriptRects.clear();
        for (Script script : Tenacity.INSTANCE.getScriptManager().getScripts()) {
            localScriptRects.add(new LocalScriptRect(script));
        }

        initGui();
        refresh = false;
    }

}
