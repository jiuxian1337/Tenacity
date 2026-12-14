package dev.tenacity.event.impl.game;

import dev.tenacity.event.api.Event;
import dev.tenacity.event.api.EventType;
import lombok.Setter;

public class TickEvent implements Event {

    private final int ticks;
    @Setter
    private EventType type;

    public TickEvent(EventType type, int ticks) {
        this.type = type;
        this.ticks = ticks;
    }

    public int getTicks() {
        return ticks;
    }

    public EventType getType() {
        return type;
    }

}
