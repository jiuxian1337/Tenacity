package dev.tenacity.module.impl.combat;

import dev.tenacity.event.api.annotations.EventTarget;
import dev.tenacity.event.impl.network.PacketReceiveEvent;
import dev.tenacity.event.impl.player.AttackEvent;
import dev.tenacity.event.impl.player.MoveInputEvent;
import dev.tenacity.module.Category;
import dev.tenacity.module.Module;
import dev.tenacity.utils.server.PacketUtils;
import net.minecraft.network.play.client.C0BPacketEntityAction;
import net.minecraft.network.play.server.S12PacketEntityVelocity;

public final class SuperKnockback extends Module {

    private boolean attack;
    private int hurt;
    private long last;

    public SuperKnockback() {
        super("SuperKnockback", Category.COMBAT, "Makes the player your attacking take extra knockback");
    }

    @EventTarget
    public void onPacketReceiveEvent(PacketReceiveEvent event) {
        if (event.isCancelled()) return;
        if (event.getPacket() instanceof S12PacketEntityVelocity s12 && s12.entityID == mc.thePlayer.getEntityId() && s12.getMotionY() > 0) {
            hurt = 11;
        }
    }

    @EventTarget
    public void onAttackEvent(AttackEvent event) {
        attack = true;
    }

    @EventTarget
    public void onMoveInput(MoveInputEvent event) {
        if (attack) {
            attack = false;
            if (hurt == 0 && System.currentTimeMillis() - last > 75) {
                event.setForward(0);
                last = System.currentTimeMillis();
            }
        }
        if (hurt > 0) {
            hurt--;
        }

    }
}
