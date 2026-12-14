package dev.tenacity.utils.player;

import dev.tenacity.event.api.annotations.EventPriority;
import dev.tenacity.event.api.annotations.EventTarget;
import dev.tenacity.event.impl.player.PreUpdateEvent;
import dev.tenacity.event.impl.player.SyncCurrentItemEvent;
import dev.tenacity.event.impl.render.Render2DEvent;
import dev.tenacity.event.impl.render.ShaderEvent;
import dev.tenacity.module.impl.render.ScoreboardMod;
import dev.tenacity.utils.Utils;
import dev.tenacity.utils.animations.Direction;
import dev.tenacity.utils.animations.impl.EaseOutExpoAnimation;
import dev.tenacity.utils.font.AbstractFontRenderer;
import dev.tenacity.utils.render.ColorUtil;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

import java.awt.*;

public final class Slot implements Utils {

    private static final EaseOutExpoAnimation animation = new EaseOutExpoAnimation(900, 1);
    private static final int HORIZONTAL_PADDING = 2;
    private static final float ITEM_ICON_SIZE = 16;
    private static final String AMOUNT_LABEL = "Amount: ";
    private static final Color SCOREBOARD_BACKGROUND = ColorUtil.applyOpacity(Color.BLACK, 75 / 255f);
    private static final Color SCOREBOARD_NUMBER_COLOR = new Color(255, 85, 85);
    private static boolean render = true;
    public static boolean finished = true;

    public static void setSlot(final int slot) {
        setSlot(slot, true);
    }

    public static void setSlot(final int slot, final boolean renderEffect) {
        if (slot < 0 || slot >= 9) return;

        InventoryPlayer inventory = mc.thePlayer.inventory;
        inventory.alternativeCurrentItem = slot;
        inventory.alternativeSlot = true;
        render = renderEffect;
        finished = false;

        mc.playerController.syncCurrentPlayItem();
    }

    public static void setSlotDelayed(final int slot, boolean force) {
        setSlotDelayed(slot, force, true);
    }

    public static void setSlotDelayed(final int slot, boolean force, boolean renderEffect) {
        if (Math.random() * Math.random() > 0.25 || force) {
            setSlot(mc.playerController.currentPlayerItem, renderEffect);
        } else {
            setSlot(slot, renderEffect);
        }
    }

    @EventTarget
    @EventPriority(0)
    public void onSyncItem(SyncCurrentItemEvent event) {
        final InventoryPlayer inventoryPlayer = mc.thePlayer.inventory;
        event.setSlot(inventoryPlayer.alternativeSlot ? inventoryPlayer.alternativeCurrentItem : inventoryPlayer.currentItem);
    }

    @EventTarget
    @EventPriority(0)
    public void onPreUpdate(PreUpdateEvent event) {
        final InventoryPlayer inventoryPlayer = mc.thePlayer.inventory;
        inventoryPlayer.alternativeSlot = false;
        inventoryPlayer.alternativeCurrentItem = inventoryPlayer.currentItem;
    }

    @EventTarget
    @EventPriority(0)
    public void onShaderEvent(ShaderEvent event) {
        if (finished || mc.thePlayer == null || !render) {
            return;
        }

        ItemStack itemStack = getRenderedItem();

        if (!isEnabled(itemStack)) {
            return;
        }

        final ScaledResolution sr = new ScaledResolution(mc);
        final AbstractFontRenderer font = getHudFont();
        final float scaleVal = (float) animation.getOutput().doubleValue();
        final float panelWidth = getPanelWidth(font, itemStack);
        final float panelHeight = getPanelHeight(font);
        final float x = sr.getScaledWidth() / 2f - panelWidth / 2f;
        final float y = sr.getScaledHeight() - 90;

        GlStateManager.pushMatrix();
        GlStateManager.translate((x + panelWidth * 0.5f) * (1 - scaleVal), (y + panelHeight * 0.5f) * (1 - scaleVal), 0);
        GlStateManager.scale(scaleVal, scaleVal, scaleVal);

        Gui.drawRect(x, y, x + panelWidth, y + panelHeight, Color.BLACK.getRGB());

        GlStateManager.popMatrix();
    }

    @EventTarget
    @EventPriority(0)
    public void onRender2D(Render2DEvent event) {
        if (finished || mc.thePlayer == null || !render) {
            return;
        }

        ItemStack itemStack = getRenderedItem();
        final boolean enabled = isEnabled(itemStack);

        animation.setDirection(enabled ? Direction.FORWARDS : Direction.BACKWARDS);

        if (!enabled) {
            if (animation.isDone()) {
                finished = true;
            }
            return;
        }

        final ScaledResolution sr = new ScaledResolution(mc);
        final AbstractFontRenderer font = getHudFont();
        final float scaleVal = (float) animation.getOutput().doubleValue();
        final float opacity = getOpacity();
        final float panelWidth = getPanelWidth(font, itemStack);
        final float panelHeight = getPanelHeight(font);
        final float x = sr.getScaledWidth() / 2f - panelWidth / 2f;
        final float y = sr.getScaledHeight() - 90;
        final float iconX = x + HORIZONTAL_PADDING;
        final float iconY = y + (panelHeight - ITEM_ICON_SIZE) / 2f;
        final float fontY = y + (panelHeight - font.getHeight()) / 2f;
        final boolean shadow = ScoreboardMod.textShadow.isEnabled();

        GlStateManager.pushMatrix();
        GlStateManager.translate((x + panelWidth * 0.5f) * (1 - scaleVal), (y + panelHeight * 0.5f) * (1 - scaleVal), 0);
        GlStateManager.scale(scaleVal, scaleVal, scaleVal);

        Gui.drawRect(x, y, x + panelWidth, y + panelHeight, ColorUtil.applyOpacity(SCOREBOARD_BACKGROUND, opacity).getRGB());

        if (itemStack.getItem() instanceof ItemBlock) {
            final float labelX = x + HORIZONTAL_PADDING + ITEM_ICON_SIZE + 2;
            final String countText = String.valueOf(itemStack.stackSize);
            final int labelColor = ColorUtil.applyOpacity(Color.WHITE, opacity).getRGB();
            final Color numberColor = ScoreboardMod.redNumbers.isEnabled() ? SCOREBOARD_NUMBER_COLOR : Color.WHITE;

            font.drawString(AMOUNT_LABEL, labelX, fontY, labelColor, shadow);
            font.drawString(countText, labelX + font.getStringWidth(AMOUNT_LABEL), fontY,
                    ColorUtil.applyOpacity(numberColor, opacity).getRGB(), shadow);
        }

        RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemAndEffectIntoGUI(itemStack, ColorUtil.applyOpacity(Color.WHITE, opacity).getRGB(), (int) iconX, (int) iconY);
        RenderHelper.disableStandardItemLighting();

        GlStateManager.popMatrix();
    }

    private static AbstractFontRenderer getHudFont() {
        return mc.ingameGUI.getScoreboardFontRenderer();
    }

    private static float getPanelHeight(AbstractFontRenderer font) {
        return Math.max(font.getHeight(), ITEM_ICON_SIZE);
    }

    private static float getPanelWidth(AbstractFontRenderer font, ItemStack itemStack) {
        float width = HORIZONTAL_PADDING * 2 + ITEM_ICON_SIZE;

        if (itemStack != null && itemStack.getItem() instanceof ItemBlock) {
            width += 2 + font.getStringWidth(AMOUNT_LABEL) + font.getStringWidth(String.valueOf(itemStack.stackSize));
        }

        return width;
    }

    private static float getOpacity() {
        return Math.min(1, Math.max(0, (float) (1 - 10 * Math.abs(1 - animation.getOutput().doubleValue()))));
    }

    private static ItemStack getRenderedItem() {
        ItemStack stack = getItemStack();
        return (stack != null && mc.thePlayer.inventory.alternativeSlot) ? stack : null;
    }

    private static boolean isEnabled(ItemStack itemStack) {
        return itemStack != null && itemStack.stackSize > 0 && mc.thePlayer.inventory.alternativeSlot &&
                (mc.thePlayer.inventory.alternativeCurrentItem != mc.thePlayer.inventory.currentItem ||
                        getItemStack() == null ||
                        (getItemStack().getItem() instanceof ItemBlock)) &&
                mc.currentScreen == null;
    }

    public static ItemStack getItemStack() {
        return (mc.thePlayer == null || mc.thePlayer.inventoryContainer == null
                ? null
                : mc.thePlayer.inventoryContainer.getSlot(getItemIndex() + 36).getStack());
    }

    public static Item getItem() {
        ItemStack stack = getItemStack();
        return stack == null ? null : stack.getItem();
    }

    public static int getItemIndex() {
        final InventoryPlayer inventoryPlayer = mc.thePlayer.inventory;
        return inventoryPlayer.alternativeSlot ? inventoryPlayer.alternativeCurrentItem : inventoryPlayer.currentItem;
    }
}
