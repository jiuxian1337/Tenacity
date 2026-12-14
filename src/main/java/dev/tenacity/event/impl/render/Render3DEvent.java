package dev.tenacity.event.impl.render;

import dev.tenacity.event.api.Event;

public class Render3DEvent implements Event {

    private float ticks;

    public Render3DEvent(float ticks) {
        this.ticks = ticks;
    }

    public float getTicks() {
        return ticks;
    }

    public void setTicks(float ticks) {
        this.ticks = ticks;
    }

}
