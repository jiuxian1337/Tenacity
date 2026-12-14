package dev.tenacity.module.impl.movement;

import dev.tenacity.event.api.annotations.EventTarget;
import dev.tenacity.event.impl.player.PreUpdateEvent;
import dev.tenacity.module.Category;
import dev.tenacity.module.Module;

public final class NoJumpDelay extends Module {

    public NoJumpDelay() {
        super("NoJumpDelay", Category.MOVEMENT, "removes the jump delay");
    }

    @EventTarget
    public void onPreUpdate(PreUpdateEvent event) {
        mc.thePlayer.jumpTicks = 0;
    }
}
