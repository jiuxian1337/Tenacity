package dev.tenacity.event.impl.player;

import dev.tenacity.event.api.CancellableEvent;
import lombok.AllArgsConstructor;
import net.minecraft.entity.EntityLivingBase;

@AllArgsConstructor
public class AttackEvent extends CancellableEvent {

    private final EntityLivingBase targetEntity;

    public EntityLivingBase getTargetEntity() {
        return targetEntity;
    }

}
