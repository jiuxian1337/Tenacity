package dev.tenacity.event.impl.player;

import dev.tenacity.event.api.Event;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;

@Getter
@AllArgsConstructor
public class LivingDeathEvent implements Event {

    private final EntityLivingBase entity;
    private final DamageSource source;

}
