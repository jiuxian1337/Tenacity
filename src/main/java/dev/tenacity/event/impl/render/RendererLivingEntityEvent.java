package dev.tenacity.event.impl.render;

import dev.tenacity.event.api.CancellableEvent;
import dev.tenacity.event.api.EventType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.EntityLivingBase;

/**
 * @author cedo
 * @since 03/30/2022
 */
@Getter
@Setter
@AllArgsConstructor
public class RendererLivingEntityEvent extends CancellableEvent {
    private EventType type;
    private final EntityLivingBase entity;
    private final RendererLivingEntity<?> renderer;
    private final float partialTicks;
    private final double x, y, z;
}
