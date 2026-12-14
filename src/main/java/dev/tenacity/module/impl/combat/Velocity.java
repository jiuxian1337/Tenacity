package dev.tenacity.module.impl.combat;

import dev.tenacity.event.api.annotations.EventPriority;
import dev.tenacity.event.api.annotations.EventTarget;
import dev.tenacity.event.impl.network.PacketReceiveEvent;
import dev.tenacity.event.impl.player.MoveInputEvent;
import dev.tenacity.event.impl.player.PreUpdateEvent;
import dev.tenacity.module.Category;
import dev.tenacity.module.Module;
import dev.tenacity.module.settings.Setting;
import dev.tenacity.module.settings.impl.ModeSetting;
import dev.tenacity.module.settings.impl.NumberSetting;
import dev.tenacity.utils.rotation.MovementFix;
import dev.tenacity.utils.rotation.RotationManager;
import dev.tenacity.utils.server.PacketUtils;
import dev.tenacity.utils.vector.Vector2f;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.util.MathHelper;

import java.util.concurrent.ConcurrentLinkedQueue;

public class Velocity extends Module {

    private final ModeSetting mode = new ModeSetting("Mode", "WatchDog", "WatchDog", "Normal", "Cancel", "Jump Reset");
    private final NumberSetting horizontal = new NumberSetting("Horizontal", 0, 100, 0, 1);
    private final NumberSetting vertical = new NumberSetting("Vertical", 0, 100, 0, 1);

    private final ConcurrentLinkedQueue<Packet<?>> packets = new ConcurrentLinkedQueue<>();
    private long lag;
    private boolean delay;
    private int jump;
    private float yaw;

    public Velocity() {
        super("Velocity", Category.COMBAT, "Reduces your knockback");
        Setting.addParent(mode, m -> m.is("Normal"), horizontal, vertical);
        this.addSettings(mode, horizontal, vertical);
    }

    @Override
    public String getSuffix() {
        return mode.getMode();
    }

    private static float yawFromMotion(int motionX, int motionZ) {
        float yaw = (float) (Math.toDegrees(Math.atan2(motionZ, motionX)) + 90.0);
        return MathHelper.wrapAngleTo180_float(yaw);
    }

    @EventTarget
    @EventPriority(5)
    public void onPacketReceiveEvent(PacketReceiveEvent event) {
        if (mc.thePlayer == null || mc.thePlayer.isDead || mc.isSingleplayer() || mc.thePlayer.ticksExisted < 50) {
            reset();
            return;
        }
        if (!mode.is("WatchDog") && delay) {
            delay = false;
            jump = 0;
            flush();
        }
        Packet<?> packet = event.getPacket();
        if (packet instanceof S08PacketPlayerPosLook) {
            lag = System.currentTimeMillis();
        }
        if (mode.is("WatchDog")) {
            handleWatchDog(packet, event);
            return;
        }
        if (!(packet instanceof S12PacketEntityVelocity s12) || s12.entityID != mc.thePlayer.getEntityId()) {
            return;
        }
        if (mode.is("Cancel")) {
            event.setCancelled(true);
        } else if (mode.is("Normal")) {
            if (horizontal.getValue() == 0 && vertical.getValue() == 0) {
                event.setCancelled(true);
            } else {
                s12.motionX = (int) (s12.motionX * horizontal.getValue() / 100.0);
                s12.motionZ = (int) (s12.motionZ * horizontal.getValue() / 100.0);
                s12.motionY = (int) (s12.motionY * vertical.getValue() / 100.0);
            }
        } else if (mode.is("Jump Reset")) {
            yaw = yawFromMotion(s12.motionX, s12.motionZ);
            jump = 3;
        }
    }

    private void handleWatchDog(Packet<?> packet, PacketReceiveEvent event) {
        if (!delay) {
            if (packet instanceof S12PacketEntityVelocity s12 && s12.entityID == mc.thePlayer.getEntityId() && s12.getMotionY() > 0 && System.currentTimeMillis() - lag >= 200) {
                delay = true;
                yaw = yawFromMotion(s12.motionX, s12.motionZ);
                event.setCancelled(true);
                packets.add(packet);
            }
            return;
        }
        event.setCancelled(true);
        packets.add(packet);
        if (mc.thePlayer.onGround || System.currentTimeMillis() - lag < 200) {
            jump = 3;
            delay = false;
            flush();
        }
    }

    @EventTarget
    @EventPriority(20)
    public void onPreUpdate(PreUpdateEvent event) {
        if (jump > 0) {
            RotationManager.setRotations(new Vector2f(yaw, RotationManager.getRotation().y), 10, MovementFix.NORMAL);
        }
    }

    @EventTarget
    @EventPriority(20)
    public void onMoveInput(MoveInputEvent event) {
        if (jump > 0) {
            jump--;
            event.setForward(1);
            event.setStrafe(0);
            event.setJump(true);
        }
    }

    private void flush() {
        packets.forEach(PacketUtils::receivePacketNoEvent);
        packets.clear();
    }

    private void reset() {
        lag = 0;
        delay = false;
        jump = 0;
        packets.clear();
    }

    @Override
    public void onDisable() {
        flush();
        reset();
        super.onDisable();
    }
}
