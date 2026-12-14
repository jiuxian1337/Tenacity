package dev.tenacity.event.impl.game;

import dev.tenacity.event.api.Event;

public class KeyPressEvent implements Event {

    private final int key;

    public KeyPressEvent(int key) {
        this.key = key;
    }

    public int getKey() {
        return key;
    }

}
