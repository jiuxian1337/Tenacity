package dev.tenacity.utils.player;

import dev.tenacity.event.api.annotations.EventPriority;
import dev.tenacity.event.api.annotations.EventTarget;
import dev.tenacity.event.impl.player.PreUpdateEvent;
import dev.tenacity.event.impl.player.SyncCurrentItemEvent;
import dev.tenacity.event.impl.render.Render2DEvent;
import dev.tenacity.event.impl.render.ShaderEvent;
import dev.tenacity.module.impl.render.HUDMod;
import dev.tenacity.utils.Utils;
import dev.tenacity.utils.animations.Direction;
import dev.tenacity.utils.animations.impl.DecelerateAnimation;
import dev.tenacity.utils.render.ColorUtil;
import dev.tenacity.utils.render.RoundedUtil;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

import java.awt.*;

public final class Slot implements Utils {

    private static final DecelerateAnimation animation = new DecelerateAnimation(900, 1);
    private static final int EDGE_OFFSET = 3;
    private static final float ITEM_BOX_HEIGHT = 22;
    private static final float ITEM_BOX_RADIUS = 4;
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
        final float scaleVal = (float) animation.getOutput().doubleValue();
        final float opacity = getOpacity();
        final float itemBoxWidth = getItemBoxWidth(itemStack);
        final float x = sr.getScaledWidth() / 2f - itemBoxWidth / 2f;
        final float y = sr.getScaledHeight() - 90;

        GlStateManager.pushMatrix();
        GlStateManager.translate((x + itemBoxWidth * 0.5f) * (1 - scaleVal), (y + ITEM_BOX_HEIGHT * 0.5f) * (1 - scaleVal), 0);
        GlStateManager.scale(scaleVal, scaleVal, scaleVal);

        if (event.isBloom()) {
            if (event.getBloomOptions().getSetting("AutoTool").isEnabled()) {
                RoundedUtil.drawRound(x - 0.5f, y - 0.5f, itemBoxWidth + 1, ITEM_BOX_HEIGHT + 1, ITEM_BOX_RADIUS + 0.5f,
                        ColorUtil.applyOpacity(HUDMod.getClientColors().getFirst(), 0.5f * opacity));
            }
        } else {
            RoundedUtil.drawRound(x, y, itemBoxWidth, ITEM_BOX_HEIGHT, ITEM_BOX_RADIUS, Color.BLACK);
        }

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

        if (enabled) {
            final ScaledResolution sr = new ScaledResolution(mc);
            final float scaleVal = (float) animation.getOutput().doubleValue();
            final float opacity = getOpacity();
            final float itemBoxWidth = getItemBoxWidth(itemStack);
            final float x = sr.getScaledWidth() / 2f - itemBoxWidth / 2f;
            final float y = sr.getScaledHeight() - 90;
            final float amountWidth = tenacityFont16.getStringWidth("Amount:") + 2;
            final float fontY = y + ITEM_BOX_HEIGHT / 2f - tenacityFont16.getHeight() / 2f + 3;
            final Color firstColor = HUDMod.getClientColors().getFirst();
            final Item item = itemStack.getItem();

            GlStateManager.pushMatrix();
            GlStateManager.translate((x + itemBoxWidth * 0.5f) * (1 - scaleVal), (y + ITEM_BOX_HEIGHT * 0.5f) * (1 - scaleVal), 0);
            GlStateManager.scale(scaleVal, scaleVal, scaleVal);

            RoundedUtil.drawRound(x - 0.5f, y - 0.5f, itemBoxWidth + 1, ITEM_BOX_HEIGHT + 1, ITEM_BOX_RADIUS + 0.5f,
                    ColorUtil.applyOpacity(Color.BLACK, 0.35f * opacity));
            RoundedUtil.drawRound(x, y, itemBoxWidth, ITEM_BOX_HEIGHT, ITEM_BOX_RADIUS,
                    ColorUtil.tripleColor(20, 0.45f * opacity));

            if (item instanceof ItemBlock) {
                tenacityFont16.drawStringWithShadow("Amount:", x + EDGE_OFFSET * 2 + 16, fontY,
                        ColorUtil.applyOpacity(Color.WHITE, opacity).getRGB());
                tenacityFont16.drawStringWithShadow(String.valueOf(itemStack.stackSize), x + EDGE_OFFSET * 2 + 16 + amountWidth, fontY,
                        ColorUtil.applyOpacity(firstColor, opacity).getRGB());
            }

            RenderHelper.enableGUIStandardItemLighting();
            mc.getRenderItem().renderItemAndEffectIntoGUI(itemStack, (int) (x + EDGE_OFFSET), (int) (y + EDGE_OFFSET));
            RenderHelper.disableStandardItemLighting();

            GlStateManager.popMatrix();
        } else if (animation.isDone()) {
            finished = true;
        }
    }

    private static float getOpacity() {
        return Math.min(1, Math.max(0, (float) (1 - 10 * Math.abs(1 - animation.getOutput().doubleValue()))));
    }

    private static float getItemBoxWidth(ItemStack itemStack) {
        float width = 16 + EDGE_OFFSET * 2;

        if (itemStack != null && itemStack.getItem() instanceof ItemBlock) {
            width += tenacityFont16.getStringWidth("Amount:") + 2 + tenacityFont16.getStringWidth(String.valueOf(itemStack.stackSize)) + 2 + EDGE_OFFSET;
        }

        return width;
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
