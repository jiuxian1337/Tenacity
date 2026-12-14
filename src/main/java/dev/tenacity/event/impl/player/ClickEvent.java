package dev.tenacity.event.impl.player;

import dev.tenacity.event.api.Event;

public class ClickEvent implements Event
{
    boolean fake;

    public ClickEvent(boolean fake) { this.fake = fake; }

    public boolean isFake() { return fake; }
}
