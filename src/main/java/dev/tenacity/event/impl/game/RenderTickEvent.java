package dev.tenacity.event.impl.game;

import dev.tenacity.event.api.Event;
import dev.tenacity.event.api.EventType;
import lombok.Getter;
import lombok.Setter;

/**
 * @author cedo
 * @since 03/30/2022
 */
@Getter
public class RenderTickEvent implements Event {
    private final float ticks;
    @Setter
    private EventType type;

    public RenderTickEvent(EventType type, float ticks) {
        this.type = type;
        this.ticks = ticks;
    }
}
