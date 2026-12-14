package dev.tenacity.event.impl.render;

import dev.tenacity.event.api.Event;
import dev.tenacity.event.api.EventType;
import net.minecraft.entity.EntityLivingBase;

public class RenderModelEvent implements Event {

    private EventType type;
    private final EntityLivingBase entity;
    private final Runnable modelRenderer;
    private final Runnable layerRenderer;

    public RenderModelEvent(EventType type, EntityLivingBase entity, Runnable modelRenderer, Runnable layerRenderer) {
        this.type = type;
        this.entity = entity;
        this.modelRenderer = modelRenderer;
        this.layerRenderer = layerRenderer;
    }

    public EventType getType() {
        return type;
    }

    public void setType(EventType type) {
        this.type = type;
    }

    public EntityLivingBase getEntity() {
        return entity;
    }

    public void drawModel() {
        this.modelRenderer.run();
    }

    public void drawLayers() {
        this.layerRenderer.run();
    }

}
