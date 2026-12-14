package dev.tenacity.module.impl.combat;

import dev.tenacity.Tenacity;
import dev.tenacity.commands.impl.FriendCommand;
import dev.tenacity.event.api.annotations.EventPriority;
import dev.tenacity.event.impl.network.PacketEvent;
import dev.tenacity.event.impl.network.PacketReceiveEvent;
import dev.tenacity.event.impl.network.PacketSendEvent;
import dev.tenacity.utils.player.ChatUtil;
import dev.tenacity.utils.rotation.RotationManager;
import dev.tenacity.utils.rotation.MovementFix;
import dev.tenacity.event.api.EventType;
import dev.tenacity.event.api.annotations.EventTarget;
import dev.tenacity.event.impl.player.AttackEvent;
import dev.tenacity.event.impl.player.KeepSprintEvent;
import dev.tenacity.event.impl.player.MotionEvent;
import dev.tenacity.event.impl.player.PreUpdateEvent;
import dev.tenacity.event.impl.render.Render3DEvent;
import dev.tenacity.module.Category;
import dev.tenacity.module.Module;
import dev.tenacity.module.impl.movement.Scaffold;
import dev.tenacity.module.impl.render.HUDMod;
import dev.tenacity.module.settings.impl.*;
import dev.tenacity.utils.rotation.RayCastUtil;
import dev.tenacity.utils.animations.Animation;
import dev.tenacity.utils.animations.Direction;
import dev.tenacity.utils.animations.impl.DecelerateAnimation;
import dev.tenacity.utils.misc.MathUtils;
import dev.tenacity.utils.player.InventoryUtils;
import dev.tenacity.utils.player.MoveUtil;
import dev.tenacity.utils.rotation.RotationUtil;
import dev.tenacity.utils.render.RenderUtil;
import dev.tenacity.utils.server.PacketUtils;
import dev.tenacity.utils.server.PingerUtils;
import dev.tenacity.utils.time.TimerUtil;
import dev.tenacity.utils.vector.Vector2f;
import dev.tenacity.utils.vector.Vector3d;
import dev.tenacity.viamcp.utils.AttackOrder;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemSword;
import net.minecraft.network.Packet;
import net.minecraft.network.play.client.C00PacketKeepAlive;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;

import java.awt.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

public final class KillAura extends Module {

    public static boolean attacking;
    public static boolean blocking;
    public static boolean wasBlocking;
    private int cps;
    public static EntityLivingBase target;
    public static final List<EntityLivingBase> targets = new ArrayList<>();
    private final TimerUtil attackTimer = new TimerUtil();
    private final TimerUtil switchTimer = new TimerUtil();
    private long lag;
    private final ConcurrentLinkedQueue<Packet<?>> packets = new ConcurrentLinkedQueue<>();

    private final MultipleBoolSetting targetsSetting = new MultipleBoolSetting("Targets",
            new BooleanSetting("Players", true),
            new BooleanSetting("Animals", false),
            new BooleanSetting("Mobs", false),
            new BooleanSetting("Invisibles", false));

    private final ModeSetting mode = new ModeSetting("Mode", "Single", "Single", "Multi");

    private final NumberSetting switchDelay = new NumberSetting("Switch Delay", 50, 500, 1, 1);
    private final NumberSetting maxTargetAmount = new NumberSetting("Max Target Amount", 3, 50, 2, 1);

    private final BooleanSetting hitSel = new BooleanSetting("Hit Select", true);
    private final NumberSetting minCPS = new NumberSetting("Min CPS", 10, 20, 1, 1);
    private final NumberSetting maxCPS = new NumberSetting("Max CPS", 10, 20, 1, 1);
    private final NumberSetting aimRange = new NumberSetting("Aim Range", 4, 6, 3, 0.1);
    private final NumberSetting reach = new NumberSetting("Reach", 3, 6, 3, 0.1);

    private final BooleanSetting autoblock = new BooleanSetting("Autoblock", false);

    private final ModeSetting autoblockMode = new ModeSetting("Autoblock Mode", "Watchdog", "Fake", "Watchdog");
    private final NumberSetting watchdogABTicks = new NumberSetting("WatchDog AB Ticks", 3, 10, 2, 1);

    private final BooleanSetting rotations = new BooleanSetting("Rotations", true);
    private final ModeSetting rotationMode = new ModeSetting("Rotation Mode", "Legit/Normal", "Legit/Normal", "NCP", "Snap");
    private final NumberSetting rotationSpeed = new NumberSetting("Rotation Speed", 8, 10, 0, 1);
    private final ModeSetting movementCorrection = new ModeSetting("Movement Fix", "Off", "Off", "Normal", "Traditional", "Backwards Sprint");

    private final ModeSetting sortMode = new ModeSetting("Sort Mode", "Range", "Range", "Hurt Time", "Health", "Armor");

    private final MultipleBoolSetting addons = new MultipleBoolSetting("Addons",
            new BooleanSetting("Keep Sprint", true),
            new BooleanSetting("Through Walls", true),
            new BooleanSetting("Allow Scaffold", false),
            new BooleanSetting("Ray Cast", false));

    private final MultipleBoolSetting auraESP = new MultipleBoolSetting("Target ESP",
            new BooleanSetting("Circle", true),
            new BooleanSetting("Tracer", false),
            new BooleanSetting("Box", false),
            new BooleanSetting("Custom Color", false));
    private final ColorSetting customColor = new ColorSetting("Custom Color", Color.WHITE);
    private EntityLivingBase auraESPTarget;

    public KillAura() {
        super("KillAura", Category.COMBAT, "Automatically attacks players");
        autoblockMode.addParent(autoblock, a -> autoblock.isEnabled());
        watchdogABTicks.addParent(autoblockMode, m -> m.is("Watchdog"));
        rotationMode.addParent(rotations, r -> rotations.isEnabled());
        rotationSpeed.addParent(rotations, r -> rotations.isEnabled());
        movementCorrection.addParent(rotations, r -> rotations.isEnabled());
        switchDelay.addParent(mode, m -> mode.is("Switch"));
        maxTargetAmount.addParent(mode, m -> mode.is("Multi"));
        customColor.addParent(auraESP, r -> r.isEnabled("Custom Color"));
        this.addSettings(targetsSetting, mode, maxTargetAmount, switchDelay, minCPS, maxCPS, aimRange, reach, autoblock, autoblockMode, watchdogABTicks,
                rotations, rotationMode, rotationSpeed, movementCorrection, sortMode, addons, auraESP, customColor);
    }

    @Override
    public String getSuffix() {
        return autoblockMode.getMode();
    }

    @Override
    public void onDisable() {
        target = null;
        targets.clear();
        blocking = false;
        attacking = false;
        if (wasBlocking) {
            PacketUtils.sendPacketNoEvent(new C07PacketPlayerDigging(C07PacketPlayerDigging.Action.RELEASE_USE_ITEM, BlockPos.ORIGIN, EnumFacing.DOWN));
        }
        wasBlocking = false;
        packets.forEach(PacketUtils::sendPacketNoEvent);
        packets.clear();
        super.onDisable();
    }

    @EventTarget
    public void onPacketReceiveEvent(PacketReceiveEvent event) {

        Packet<?> packet = event.getPacket();
        if (packet instanceof S08PacketPlayerPosLook) {
            lag = System.currentTimeMillis();
        }
    }

    @EventTarget
    public void onPreUpdateEvent(PreUpdateEvent event) {
        if (System.currentTimeMillis() - lag <= 200) {
            PacketUtils.sendPacket(new C07PacketPlayerDigging(C07PacketPlayerDigging.Action.RELEASE_USE_ITEM, BlockPos.ORIGIN, EnumFacing.DOWN));
            mc.thePlayer.stopUsingItem();
            wasBlocking = false;
            packets.forEach(PacketUtils::sendPacketNoEvent);
            packets.clear();
            return;
        }

        if (minCPS.getValue() > maxCPS.getValue()) {
            minCPS.setValue(minCPS.getValue() - 1);
        }

        sortTargets();

        attacking = !targets.isEmpty() && (addons.getSetting("Allow Scaffold").isEnabled() || !Tenacity.INSTANCE.isEnabled(Scaffold.class));
        blocking = autoblock.isEnabled() && attacking && InventoryUtils.isHoldingSword();
        if (attacking) {
            target = targets.get(0);
            if (rotations.isEnabled()) {
                rotations();
            }

            if (target != null) {
                if (!hitSel.isEnabled() || !(target instanceof EntityPlayer) || target.hurtTime <= (3 + (Tenacity.INSTANCE.getPingerUtils().getServerPing().intValue() / 50.0)) || mc.thePlayer.hurtTime >= 8) {
                    if (!addons.getSetting("Ray Cast").isEnabled() || (isMouseOverTarget() && !wasBlocking)) {
                        if (attackTimer.hasTimeElapsed(cps, true)) {
                            final int maxValue = (int) ((minCPS.getMaxValue() - maxCPS.getValue()) * 20);
                            final int minValue = (int) ((minCPS.getMaxValue() - minCPS.getValue()) * 20);
                            cps = MathUtils.getRandomInRange(minValue, maxValue);
                            if (mode.is("Multi")) {
                                for (EntityLivingBase entityLivingBase : targets) {
                                    AttackEvent attackEvent = new AttackEvent(entityLivingBase);
                                    Tenacity.INSTANCE.getEventManager().call(attackEvent);

                                    if (!attackEvent.isCancelled()) {
                                        AttackOrder.sendFixedAttack(mc.thePlayer, entityLivingBase);
                                    }
                                }
                            } else {
                                AttackEvent attackEvent = new AttackEvent(target);
                                Tenacity.INSTANCE.getEventManager().call(attackEvent);

                                if (!attackEvent.isCancelled()) {
                                    AttackOrder.sendFixedAttack(mc.thePlayer, target);
                                }
                            }
                        }
                    }
                }
            }
        } else {
            target = null;
            switchTimer.reset();
        }
        if (blocking && autoblockMode.is("Watchdog") && mc.thePlayer.getHeldItem() != null && mc.thePlayer.getHeldItem().getItem() instanceof ItemSword) {
            switch (mc.thePlayer.ticksExisted % watchdogABTicks.getValue().intValue()) {
                case 0 -> {
                    PacketUtils.sendPacket(new C08PacketPlayerBlockPlacement(mc.thePlayer.inventory.getCurrentItem()));
                    mc.thePlayer.getHeldItem().useItemRightClick(mc.theWorld, mc.thePlayer);
                    packets.forEach(PacketUtils::sendPacketNoEvent);
                    packets.clear();
//                    ChatUtil.print(true, "Tick 0 Blocking");
                }
                case 1 -> {
                    PacketUtils.sendPacket(new C07PacketPlayerDigging(C07PacketPlayerDigging.Action.RELEASE_USE_ITEM, BlockPos.ORIGIN, EnumFacing.DOWN));
                    mc.thePlayer.stopUsingItem();
                    wasBlocking = false;
//                    ChatUtil.print(true, "Tick 1 Stopped Blocking");
                }
            }
            if (mc.thePlayer.ticksExisted % watchdogABTicks.getValue().intValue() == watchdogABTicks.getValue().intValue() - 1) {
                wasBlocking = true;
            }
        } else {
            if (wasBlocking) {
                PacketUtils.sendPacket(new C07PacketPlayerDigging(C07PacketPlayerDigging.Action.RELEASE_USE_ITEM, BlockPos.ORIGIN, EnumFacing.DOWN));
                mc.thePlayer.stopUsingItem();
                wasBlocking = false;
            }
        }
    }


    @EventTarget
    public void onPacketSendEvent(PacketSendEvent event) {
        if (mc.thePlayer == null || mc.thePlayer.isDead || mc.isSingleplayer() || mc.thePlayer.ticksExisted < 50) {
            packets.clear();
            return;
        }
        if (blocking && autoblockMode.is("Watchdog") && mc.thePlayer.getHeldItem() != null && mc.thePlayer.getHeldItem().getItem() instanceof ItemSword){
            if (!(event.getPacket() instanceof C00PacketKeepAlive) && PacketUtils.isPacketValid(event.getPacket())) {
                packets.add(event.getPacket());
                event.setCancelled(true);
            }
        } else {
            packets.forEach(PacketUtils::sendPacketNoEvent);
            packets.clear();
        }
    }

    private MovementFix getMovementFix() {
        switch (movementCorrection.getMode()) {
            case "Normal":
                return MovementFix.NORMAL;
            case "Traditional":
                return MovementFix.TRADITIONAL;
            case "Backwards Sprint":
                return MovementFix.BACKWARDS_SPRINT;
            default:
                return MovementFix.OFF;
        }
    }

    private void rotations() {
        final float rotationSpeed = this.rotationSpeed.getValue().floatValue();
        final MovementFix movementFix = getMovementFix();

        String rotationModeName = rotationMode.getMode();
        if (!rotationModeName.equals("NCP") && !rotationModeName.equals("Snap")) {
            rotationModeName = "Legit/Normal";
        }

        switch (rotationModeName) {
            case "Legit/Normal": {
                Vector2f targetRotations = RotationUtil.calculate(target, true, reach.getValue());

                if (rotationSpeed != 0) {
                    if (addons.getSetting("Ray Cast").isEnabled()) {
                        RotationManager.setRotations(targetRotations, rotationSpeed, movementFix,
                                rotations -> {
                                    MovingObjectPosition movingObjectPosition = RayCastUtil.rayCast(rotations, aimRange.getValue().floatValue());

                                    return movingObjectPosition != null && movingObjectPosition.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY;
                                });
                    } else {
                        RotationManager.setRotations(targetRotations, rotationSpeed, movementFix);
                    }
                }
                break;
            }

            case "NCP": {
                int predict = (int) (Math.random() * 1);
                Vector3d position = new Vector3d(target.posX, target.posY, target.posZ);
                Vector3d playerPosition = new Vector3d(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ);
                Vector3d predictedPosition = MoveUtil.predictMovement(target, new Vector2f(0, 1), predict, mc.thePlayer.isSprinting());
                target.setPosition(predictedPosition.x, predictedPosition.y, predictedPosition.z);
                mc.thePlayer.setPosition(mc.thePlayer.posX + mc.thePlayer.motionX * predict, mc.thePlayer.posY + (mc.thePlayer.motionY + 0.17) * predict, mc.thePlayer.posZ + mc.thePlayer.motionZ * predict);
                final Vector2f axis = RotationUtil.applySensitivityPatch(RotationUtil.calculate(target, true, reach.getValue()));
                target.setPosition(position.x, position.y, position.z);
                mc.thePlayer.setPosition(playerPosition.x, playerPosition.y, playerPosition.z);

                if (rotationSpeed != 0) {
                    if (Math.random() > 0.1 || RotationManager.targetRotations == null) {
                        RotationManager.setRotations(axis, rotationSpeed, movementFix);
                    } else {
                        RotationManager.setRotations(RotationManager.targetRotations.add((float) ((Math.random() - 0.5) * 10), (float) ((Math.random() - 0.5) * 3)), rotationSpeed, movementFix);
                    }
                }
                break;
            }

            case "Snap": {
                final Vector2f targetRotations = RotationUtil.calculate(target, true, reach.getValue());

                if (rotationSpeed != 0) {
                    RotationManager.setSmoothed(false);
                    RotationManager.setRotations(targetRotations, rotationSpeed, movementFix);
                } else {
                    RotationManager.setRotations(new Vector2f(mc.thePlayer.rotationYaw, mc.thePlayer.rotationPitch), rotationSpeed, movementFix);
                }
                break;
            }
        }
    }

    private boolean isMouseOverTarget() {
        if (RotationManager.rotations == null) {
            return true;
        }

        MovingObjectPosition movingObjectPosition = RayCastUtil.rayCast(RotationManager.rotations, reach.getValue().floatValue());
        return movingObjectPosition != null
                && movingObjectPosition.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY
                && movingObjectPosition.entityHit == target;
    }

//    @EventTarget
//    public void onMotionEvent(MotionEvent event) {
//        if (event.getType() == EventType.PRE) {
//        } else {
//            if (blocking && autoblockMode.is("Watchdog") && !wasBlocking) {
//                PacketUtils.sendPacketNoEvent(new C08PacketPlayerBlockPlacement(BlockPos.ORIGIN, 255, mc.thePlayer.getHeldItem(), 255, 255, 255));
//                wasBlocking = true;
//            }
//        }
//    }

    private void sortTargets() {
        targets.clear();
        for (Entity entity : mc.theWorld.getLoadedEntityList()) {
            if (entity instanceof EntityLivingBase) {
                EntityLivingBase entityLivingBase = (EntityLivingBase) entity;
                if (mc.thePlayer.getDistanceToEntity(entity) <= aimRange.getValue() && isValid(entity) && mc.thePlayer != entityLivingBase && !FriendCommand.isFriend(entityLivingBase.getName())) {
                    targets.add(entityLivingBase);
                }
            }
        }
        switch (sortMode.getMode()) {
            case "Range":
                targets.sort(Comparator.comparingDouble(mc.thePlayer::getDistanceToEntity));
                break;
            case "Hurt Time":
                targets.sort(Comparator.comparingInt(EntityLivingBase::getHurtTime));
                break;
            case "Health":
                targets.sort(Comparator.comparingDouble(EntityLivingBase::getHealth));
                break;
            case "Armor":
                targets.sort(Comparator.comparingInt(EntityLivingBase::getTotalArmorValue));
                break;
        }
    }

    public boolean isValid(Entity entity) {
        if (!targetsSetting.getSetting("Invisibles").isEnabled() && entity.isInvisible()) return false;

        if (entity instanceof EntityPlayer && targetsSetting.getSetting("Players").isEnabled() && !entity.isInvisible() && mc.thePlayer.canEntityBeSeen(entity))
            return true;

        if (entity instanceof EntityPlayer && addons.getSetting("Through Walls").isEnabled() && !mc.thePlayer.canEntityBeSeen(entity))
            return true;

        if (entity instanceof EntityAnimal && targetsSetting.getSetting("Animals").isEnabled())
            return true;

        if (entity instanceof EntityMob && targetsSetting.getSetting("Mobs").isEnabled())
            return true;

        return false;
    }

    @EventTarget
    public void onKeepSprintEvent(KeepSprintEvent event) {
        if (addons.getSetting("Keep Sprint").isEnabled()) {
            event.setCancelled(true);
        }
    }

    private final Animation auraESPAnim = new DecelerateAnimation(300, 1);

    @EventTarget
    public void onRender3DEvent(Render3DEvent event) {
        auraESPAnim.setDirection(target != null ? Direction.FORWARDS : Direction.BACKWARDS);
        if (target != null) {
            auraESPTarget = target;
        }

        if (auraESPAnim.finished(Direction.BACKWARDS)) {
            auraESPTarget = null;
        }

        Color color = HUDMod.getClientColors().getFirst();

        if (auraESP.isEnabled("Custom Color")) {
            color = customColor.getColor();
        }


        if (auraESPTarget != null) {
            if (auraESP.getSetting("Box").isEnabled()) {
                RenderUtil.renderBoundingBox(auraESPTarget, color, auraESPAnim.getOutput().floatValue());
            }
            if (auraESP.getSetting("Circle").isEnabled()) {
                RenderUtil.drawCircle(auraESPTarget, event.getTicks(), .75f, color.getRGB(), auraESPAnim.getOutput().floatValue());
            }

            if (auraESP.getSetting("Tracer").isEnabled()) {
                RenderUtil.drawTracerLine(auraESPTarget, 4f, Color.BLACK, auraESPAnim.getOutput().floatValue());
                RenderUtil.drawTracerLine(auraESPTarget, 2.5f, color, auraESPAnim.getOutput().floatValue());
            }
        }
    }
}
