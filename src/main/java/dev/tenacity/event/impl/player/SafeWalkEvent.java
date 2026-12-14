package dev.tenacity.event.impl.player;

import dev.tenacity.event.api.Event;

public class SafeWalkEvent implements Event {

    private boolean safe;

    public boolean isSafe() {
        return this.safe;
    }

    public void setSafe(boolean safe) {
        this.safe = safe;
    }

}
