package dev.tenacity.event.impl.render;

import dev.tenacity.event.api.CancellableEvent;
import net.minecraft.tileentity.TileEntityChest;

public class RenderChestEvent extends CancellableEvent {

    private final TileEntityChest entity;
    private final Runnable chestRenderer;

    public RenderChestEvent(TileEntityChest entity, Runnable chestRenderer) {
        this.entity = entity;
        this.chestRenderer = chestRenderer;
    }

    public TileEntityChest getEntity() {
        return entity;
    }

    public void drawChest() {
        this.chestRenderer.run();
    }

}
