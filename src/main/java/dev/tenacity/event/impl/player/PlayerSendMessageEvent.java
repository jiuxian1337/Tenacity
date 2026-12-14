package dev.tenacity.event.impl.player;

import dev.tenacity.event.api.CancellableEvent;

public class PlayerSendMessageEvent extends CancellableEvent {
    private final String message;

    public PlayerSendMessageEvent(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }

}
