package dev.tenacity.module.impl.movement;

import dev.tenacity.event.api.EventType;
import dev.tenacity.event.api.annotations.EventTarget;
import dev.tenacity.event.impl.game.TickEvent;
import dev.tenacity.event.impl.player.JumpEvent;
import dev.tenacity.event.impl.player.MoveInputEvent;
import dev.tenacity.event.impl.player.PreUpdateEvent;
import dev.tenacity.event.impl.player.StrafeEvent;
import dev.tenacity.event.impl.render.Render3DEvent;
import dev.tenacity.module.Category;
import dev.tenacity.module.Module;
import dev.tenacity.module.impl.render.HUDMod;
import dev.tenacity.module.settings.impl.BooleanSetting;
import dev.tenacity.module.settings.impl.ColorSetting;
import dev.tenacity.module.settings.impl.ModeSetting;
import dev.tenacity.module.settings.impl.NumberSetting;
import dev.tenacity.utils.player.ChatUtil;
import dev.tenacity.utils.player.FallingPlayer;
import dev.tenacity.utils.player.MovementUtils;
import dev.tenacity.utils.render.ColorUtil;
import dev.tenacity.utils.rotation.MovementFix;
import dev.tenacity.utils.rotation.RotationManager;
import dev.tenacity.utils.tuples.Pair;
import dev.tenacity.utils.vector.Vector2f;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBanner;
import net.minecraft.block.BlockBush;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockFlower;
import net.minecraft.block.BlockMushroom;
import net.minecraft.block.BlockSign;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C0APacketAnimation;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class Scaffold extends Module {

    private static final List<Block> BLACKLISTED_BLOCKS = Arrays.asList(
            Blocks.air,
            Blocks.water,
            Blocks.lava,
            Blocks.enchanting_table,
            Blocks.glass_pane,
            Blocks.iron_bars,
            Blocks.snow_layer,
            Blocks.coal_ore,
            Blocks.diamond_ore,
            Blocks.emerald_ore,
            Blocks.chest,
            Blocks.trapped_chest,
            Blocks.torch,
            Blocks.anvil,
            Blocks.noteblock,
            Blocks.jukebox,
            Blocks.tnt,
            Blocks.gold_ore,
            Blocks.iron_ore,
            Blocks.lapis_ore,
            Blocks.stone_pressure_plate,
            Blocks.light_weighted_pressure_plate,
            Blocks.heavy_weighted_pressure_plate,
            Blocks.stone_button,
            Blocks.lever,
            Blocks.tallgrass,
            Blocks.tripwire,
            Blocks.tripwire_hook,
            Blocks.rail,
            Blocks.red_mushroom,
            Blocks.brown_mushroom,
            Blocks.vine,
            Blocks.double_plant,
            Blocks.ladder,
            Blocks.furnace,
            Blocks.lit_furnace,
            Blocks.sand,
            Blocks.cactus,
            Blocks.dispenser,
            Blocks.dropper,
            Blocks.crafting_table,
            Blocks.web,
            Blocks.pumpkin,
            Blocks.cobblestone_wall,
            Blocks.oak_fence,
            Blocks.unlit_redstone_torch,
            Blocks.redstone_torch,
            Blocks.flower_pot
    );

    private static final Set<Block> MENU_BLOCKS = new HashSet<>(Arrays.asList(
            Blocks.chest,
            Blocks.trapped_chest,
            Blocks.ender_chest,
            Blocks.furnace,
            Blocks.lit_furnace,
            Blocks.crafting_table,
            Blocks.enchanting_table,
            Blocks.beacon,
            Blocks.anvil,
            Blocks.hopper,
            Blocks.brewing_stand,
            Blocks.command_block
    ));

    private static final int ESP_LIFE = 14;
    private static final double ROTATION_SPEED_SCALE = 18.0D;
    private static final Random RANDOM = new Random();

    private final BooleanSetting telly = new BooleanSetting("Telly", false);
    private final BooleanSetting esp = new BooleanSetting("ESP", true);
    private final BooleanSetting espSync = new BooleanSetting("ESP Sync Color", false);
    private final ColorSetting espColor = new ColorSetting("ESP Color", new Color(150, 0, 0, 180));
    private final NumberSetting indexMultiplier = new NumberSetting("ESP Sync Color Index Multiplier", 2.0, 5.0, 0.0, 0.01);
    private final BooleanSetting espFill = new BooleanSetting("ESP Fill", true);
    private final BooleanSetting espOutline = new BooleanSetting("ESP Outline", true);
    private final NumberSetting espCount = new NumberSetting("ESP Count", 5, 10, 1, 1);
    private final BooleanSetting snap = new BooleanSetting("Snap", false);
    private final NumberSetting snapDist = new NumberSetting("Snap Dist", 0.1, 1, 0, 0.01);
    private final BooleanSetting degrees45 = new BooleanSetting("45 Degrees", false);
    private final BooleanSetting swing = new BooleanSetting("Swing", true);
    private final ModeSetting rotMod = new ModeSetting("RotationMode", "Rise", "Rise", "Heypixel");
    private final ModeSetting rayCast = new ModeSetting("RayCast", "Normal", "Normal", "Strict");
    private final NumberSetting rotateSpeed = new NumberSetting("RotSpeed", 127, 180, 1, 1);
    private final NumberSetting rotateSpeed2 = new NumberSetting("RotSpeed2", 36, 180, 1, 1);
    private final NumberSetting rotateBackSpeed = new NumberSetting("BackSpeed", 180, 180, 1, 1);
    private final NumberSetting tellyTick = new NumberSetting("TellyTicks", 1, 6, 0, 1);
    private final BooleanSetting safeWalk = new BooleanSetting("SafeWalk", false);
    private final NumberSetting edgeDist = new NumberSetting("Edge Dist", 0.1, 1, 0, 0.01);

    private final List<EspBox> espTrail = new ArrayList<>();

    private int airTick;
    private int yLevel;
    private BlockPos blockPos;
    private EnumFacing enumFacing;
    private int oldSlot = -1;
    private Vector2f rotation;
    private int rotateCount;
    private float forwardInput;
    private float strafeInput;
    private float inputYaw;
    private float rawInputYaw;
    private double lengthSqr = 4.5D * 4.5D;

    public Scaffold() {
        super("Scaffold", Category.MOVEMENT, "Automatically places blocks under you");

        espSync.addParent(esp, BooleanSetting::isEnabled);
        espColor.addParent(esp, setting -> setting.isEnabled() && !espSync.isEnabled());
        indexMultiplier.addParent(esp, setting -> setting.isEnabled() && espSync.isEnabled());
        espFill.addParent(esp, BooleanSetting::isEnabled);
        espOutline.addParent(esp, BooleanSetting::isEnabled);
        espCount.addParent(esp, BooleanSetting::isEnabled);
        snap.addParent(telly, setting -> !setting.isEnabled());
        snapDist.addParent(snap, setting -> setting.isEnabled() && !telly.isEnabled());
        rotateSpeed2.addParent(rotMod, setting -> setting.is("Heypixel"));
        rotateBackSpeed.addParent(telly, BooleanSetting::isEnabled);
        tellyTick.addParent(telly, BooleanSetting::isEnabled);
        safeWalk.addParent(telly, setting -> !setting.isEnabled());
        edgeDist.addParent(safeWalk, setting -> setting.isEnabled() && !telly.isEnabled());

        addSettings(telly, esp, espSync, espColor, indexMultiplier, espFill, espOutline, espCount, snap, snapDist, degrees45,
                swing, rotMod, rayCast, rotateSpeed, rotateSpeed2, rotateBackSpeed, tellyTick, safeWalk, edgeDist);
    }

    @Override
    public boolean hasMode() {
        return true;
    }

    @Override
    public String getSuffix() {
        return telly.isEnabled() ? "Telly" : snap.isEnabled() ? "Snap" : "Normal";
    }

    @EventTarget
    public void onPreUpdate(PreUpdateEvent event) {
        if (mc.thePlayer == null || mc.theWorld == null) {
            return;
        }

        int slotId = findBlockSlot();
        if (slotId != -1 && mc.thePlayer.inventory.currentItem != slotId) {
            mc.thePlayer.inventory.currentItem = slotId;
        }

        if (mc.thePlayer.onGround) {
            airTick = 0;
            yLevel = MathHelper.floor_double(mc.thePlayer.posY) - 1;
        } else {
            airTick++;
        }

        getBlockInfo();
        recordEspTrail();

        boolean reachable = true;
        if (mc.thePlayer.motionY < -0.1D && blockPos != null) {
            FallingPlayer fallingPlayer = new FallingPlayer(mc.thePlayer);
            fallingPlayer.calculate(2);
            if (blockPos.getY() > fallingPlayer.getY()) {
                reachable = false;
            }
        }

        double strength = Math.sqrt(mc.thePlayer.motionX * mc.thePlayer.motionX + mc.thePlayer.motionZ * mc.thePlayer.motionZ);
        if (strength >= 1.5D) {
            ChatUtil.print(true, "你也是要飞了: " + strength);
        }

        if ((!reachable || strength >= 1.5D) && rotateCount <= 8 && getBlockCount() >= 1 && isValidStack(mc.thePlayer.inventory.getCurrentItem())) {
            rotateCount++;
            if (blockPos == null) {
                return;
            }

            rotation = getRotation(blockPos, enumFacing);
            RotationManager.rotations = rotation;
            RotationManager.setActive(true);
            mc.getNetHandler().addToSendQueue(new C03PacketPlayer.C05PacketPlayerLook(rotation.x, rotation.y, mc.thePlayer.onGround));

            boolean result = mc.playerController.onPlayerRightClick(mc.thePlayer, mc.theWorld, mc.thePlayer.inventory.getCurrentItem(), blockPos, enumFacing, getVec3(blockPos, enumFacing));
            if (swing.isEnabled() && result) {
                mc.getNetHandler().addToSendQueue(new C0APacketAnimation());
            }

            onPreUpdate(event);
            return;
        } else {
            rotateCount = 0;
        }

        if (telly.isEnabled()) {
            handleTelly();
        } else {
            handleNormal();
        }
    }

    @EventTarget
    public void onMoveInput(MoveInputEvent event) {
        if (mc.thePlayer == null) {
            return;
        }

        forwardInput = event.getForward();
        strafeInput = event.getStrafe();
        inputYaw = MathHelper.wrapAngleTo180_float(Math.round((mc.thePlayer.rotationYaw + (float) Math.toDegrees(Math.atan2(-strafeInput, forwardInput))) / 45.0F) * 45.0F);
        rawInputYaw = MathHelper.wrapAngleTo180_float(Math.round(mc.thePlayer.rotationYaw + (float) Math.toDegrees(Math.atan2(-strafeInput, forwardInput))));

        if (mc.thePlayer.onGround && !mc.gameSettings.keyBindJump.isKeyDown() && (forwardInput != 0.0F || strafeInput != 0.0F) && telly.isEnabled()) {
            event.setJump(true);
        }

        if (mc.thePlayer.onGround && isOnBlockEdge(edgeDist.getValue().floatValue()) && safeWalk.isEnabled() && !telly.isEnabled()) {
            event.setSneak(true);
        }

        if (RotationManager.isActive() && RotationManager.rotations != null) {
            fixMovement(event, RotationManager.rotations.x);
        }
    }

    private static void fixMovement(MoveInputEvent event, float yaw) {
        float forward = event.getForward();
        float strafe = event.getStrafe();
        int angleUnit = 45;
        float angleTolerance = 22.5F;
        float directionFactor = Math.max(Math.abs(forward), Math.abs(strafe));
        double angleDifference = MathHelper.wrapAngleTo180_double(direction(forward, strafe) - yaw);
        double angleDistance = Math.abs(angleDifference);
        forward = 0.0F;
        strafe = 0.0F;

        if (angleDistance <= (double) ((float) angleUnit + angleTolerance)) {
            forward++;
        } else if (angleDistance >= (double) (180.0F - (float) angleUnit - angleTolerance)) {
            forward--;
        }

        if (angleDifference >= (double) ((float) angleUnit - angleTolerance) && angleDifference <= (double) (180.0F - (float) angleUnit + angleTolerance)) {
            strafe--;
        } else if (angleDifference <= (double) ((float) (-angleUnit) + angleTolerance) && angleDifference >= (double) (-180.0F + (float) angleUnit - angleTolerance)) {
            strafe++;
        }

        forward *= directionFactor;
        strafe *= directionFactor;
        event.setForward(forward);
        event.setStrafe(strafe);
    }

    private static float direction(float forward, float strafe) {
        float direction = mc.thePlayer.rotationYaw;
        boolean isMovingForward = forward > 0.0F;
        boolean isMovingBack = forward < 0.0F;
        boolean isMovingRight = strafe > 0.0F;
        boolean isMovingLeft = strafe < 0.0F;
        boolean isMovingSideways = isMovingRight || isMovingLeft;
        boolean isMovingStraight = isMovingForward || isMovingBack;

        if (forward != 0.0F || strafe != 0.0F) {
            if (isMovingBack && !isMovingSideways) {
                return direction + 180.0F;
            }
            if (isMovingForward && isMovingLeft) {
                return direction + 45.0F;
            }
            if (isMovingForward && isMovingRight) {
                return direction - 45.0F;
            }
            if (!isMovingStraight && isMovingLeft) {
                return direction + 90.0F;
            }
            if (!isMovingStraight && isMovingRight) {
                return direction - 90.0F;
            }
            if (isMovingBack && isMovingLeft) {
                return direction + 135.0F;
            }
            if (isMovingBack) {
                return direction - 135.0F;
            }
        }

        return direction;
    }

    @EventTarget
    public void onStrafe(StrafeEvent event) {
        if (RotationManager.isActive() && RotationManager.rotations != null) {
            event.setYaw(RotationManager.rotations.x);
        }
    }

    @EventTarget
    public void onJump(JumpEvent event) {
        if (RotationManager.isActive() && RotationManager.rotations != null) {
            event.setYaw(RotationManager.rotations.x);
        }
    }

    private void handleTelly() {
        if (mc.thePlayer.onGround && (strafeInput != 0.0F || forwardInput != 0.0F)) {
            RotationManager.setRotations(new Vector2f(rawInputYaw, rotation == null ? mc.thePlayer.rotationPitch : rotation.y), rotateBackSpeed.getValue().floatValue() / ROTATION_SPEED_SCALE, MovementFix.OFF);
            return;
        }

        rotation = getRotation(blockPos, enumFacing);
        int speed = rotateSpeed.getValue().intValue();
        if (rotMod.is("Heypixel")) {
            if (airTick == 1) {
                speed = rotateSpeed.getValue().intValue();
            } else {
                speed = rotateSpeed2.getValue().intValue();
            }
        }
        RotationManager.setRotations(rotation, speed / ROTATION_SPEED_SCALE, MovementFix.OFF);
        if (airTick > tellyTick.getValue().intValue()) {
            place();
        }
    }

    private void handleNormal() {
        if (isOnBlockEdge(snapDist.getValue().floatValue()) || !snap.isEnabled() || !mc.thePlayer.onGround) {
            rotation = getRotation(blockPos, enumFacing);
            RotationManager.setRotations(rotation, rotateSpeed.getValue().doubleValue() / ROTATION_SPEED_SCALE, MovementFix.OFF);
        }

        place();
    }

    private int findBlockSlot() {
        for (int i = 0; i < 9; i++) {
            if (isValidStack(mc.thePlayer.inventory.getStackInSlot(i))) {
                return i;
            }
        }
        return -1;
    }

    private int getBlockCount() {
        if (mc.thePlayer == null) {
            return 0;
        }

        int total = 0;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = mc.thePlayer.inventory.getStackInSlot(i);
            if (isValidStack(stack)) {
                total += stack.stackSize;
            }
        }
        return total;
    }

    private void place() {
        if (!onAir() || blockPos == null || enumFacing == null || !isValidStack(mc.thePlayer.inventory.getCurrentItem())) {
            return;
        }

        if (rayCast.is("Normal") && !overBlock(RotationManager.getRotation(), blockPos, null, false)) {
            return;
        }
        if (rayCast.is("Strict") && !overBlock(RotationManager.getRotation(), blockPos, enumFacing, true)) {
            return;
        }

        boolean result = mc.playerController.onPlayerRightClick(mc.thePlayer, mc.theWorld, mc.thePlayer.inventory.getCurrentItem(), blockPos, enumFacing, getVec3(blockPos, enumFacing));

        if (swing.isEnabled() && result) {
            mc.getNetHandler().addToSendQueue(new C0APacketAnimation());
        }
    }

    private int getYLevel() {
        if ((!mc.gameSettings.keyBindJump.isKeyDown() && MovementUtils.isMoving() && telly.isEnabled())
                && Math.abs(yLevel - (MathHelper.floor_double(mc.thePlayer.posY) - 1)) <= 1.25D) {
            return yLevel;
        }

        return MathHelper.floor_double(mc.thePlayer.posY) - 1;
    }

    private void getBlockInfo() {
        lengthSqr = 4.5D * 4.5D;
        blockPos = null;
        enumFacing = null;

        Vec3 baseVec = mc.thePlayer.getPositionEyes(1.0F);
        BlockPos base = new BlockPos(baseVec.xCoord, getYLevel(), baseVec.zCoord);
        int baseX = base.getX();
        int baseZ = base.getZ();

        if (!onAir()) {
            return;
        }

        if (checkBlock(baseVec, base)) {
            return;
        }

        for (int d = 1; d <= 6; d++) {
            if (checkBlock(baseVec, new BlockPos(baseX, getYLevel() - d, baseZ))) {
                return;
            }

            for (int x = 0; x <= d; x++) {
                for (int z = 0; z <= d - x; z++) {
                    int y = d - x - z;
                    for (int rev1 = 0; rev1 <= 1; rev1++) {
                        for (int rev2 = 0; rev2 <= 1; rev2++) {
                            BlockPos pos = new BlockPos(
                                    baseX + (rev1 == 0 ? x : -x),
                                    getYLevel() - y,
                                    baseZ + (rev2 == 0 ? z : -z)
                            );
                            checkBlock(baseVec, pos);
                        }
                    }
                }
            }
        }
    }

    private boolean checkBlock(Vec3 baseVec, BlockPos pos) {
        if (!onAir()) {
            return false;
        }

        if (pos.getY() > getYLevel()) {
            return false;
        }

        Vec3 center = new Vec3(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        for (EnumFacing direction : EnumFacing.values()) {
            Vec3 normal = new Vec3(direction.getDirectionVec());
            Vec3 hit = center.addVector(normal.xCoord * 0.5D, normal.yCoord * 0.5D, normal.zCoord * 0.5D);
            BlockPos baseBlockPos = pos.offset(direction);

            IBlockState state = mc.theWorld.getBlockState(baseBlockPos);
            Block block = state.getBlock();
            if (block.getCollisionBoundingBox(mc.theWorld, baseBlockPos, state) == null || MENU_BLOCKS.contains(block)) {
                continue;
            }

            Vec3 relevant = hit.subtract(baseVec);
            double distanceSqr = relevant.xCoord * relevant.xCoord + relevant.yCoord * relevant.yCoord + relevant.zCoord * relevant.zCoord;
            if (distanceSqr <= lengthSqr && relevant.dotProduct(normal) >= 0.0D) {
                if (direction.getOpposite() == EnumFacing.UP && MovementUtils.isMoving() && !mc.gameSettings.keyBindJump.isKeyDown()) {
                    continue;
                }
                lengthSqr = distanceSqr;
                blockPos = baseBlockPos;
                enumFacing = direction.getOpposite();
                return true;
            }
        }

        return false;
    }

    private boolean onAir() {
        Vec3 baseVec = mc.thePlayer.getPositionEyes(1.0F);
        BlockPos base = new BlockPos(baseVec.xCoord, getYLevel(), baseVec.zCoord);
        return mc.theWorld.getBlockState(base).getBlock().isReplaceable(mc.theWorld, base);
    }

    private Vector2f getRotation(BlockPos pos, EnumFacing direction) {
        if (rotation == null) {
            return new Vector2f(MathHelper.wrapAngleTo180_float(mc.thePlayer.rotationYaw - 135.0F), 82.0F);
        }

        if (!onAir() || pos == null || direction == null) {
            return rotation;
        }

        Vector2f calculated = calculate(pos, direction);
        float[] yawArray = new float[]{-135F, -90F, -45F, 0F, 45F, 90F, 135F, 180F};
        float baseYaw = MathHelper.wrapAngleTo180_float(inputYaw - 180.0F);

        for (int i = 1; i < yawArray.length; i++) {
            float key = yawArray[i];
            int j = i - 1;
            while (j >= 0 && Math.abs(MathHelper.wrapAngleTo180_float(baseYaw - yawArray[j])) > Math.abs(MathHelper.wrapAngleTo180_float(baseYaw - key))) {
                yawArray[j + 1] = yawArray[j];
                j = j - 1;
            }
            yawArray[j + 1] = key;
        }

        float[] pitchArray = {75.0F, 82.0F, 87.0F};

        float[] finalYawArray = new float[yawArray.length + 1];
        System.arraycopy(yawArray, 0, finalYawArray, 0, yawArray.length);
        finalYawArray[yawArray.length] = calculated.x;

        for (float yaw : finalYawArray) {
            if (degrees45.isEnabled() && yaw % 90.0F == 0.0F) {
                continue;
            }
            for (float pitch : pitchArray) {
                Vector2f candidate = new Vector2f(yaw + random(-0.3F, 0.3F), pitch + random(-0.3F, 0.3F));
                boolean matches = rayCast.is("Normal")
                        ? overBlock(candidate, pos, null, false)
                        : overBlock(candidate, pos, direction, true);
                if (matches) {
                    return candidate;
                }
            }

            for (int pitch = -90; pitch < 90; pitch++) {
                Vector2f candidate = new Vector2f(yaw, pitch);
                boolean matches = rayCast.is("Normal")
                        ? overBlock(candidate, pos, null, false)
                        : overBlock(candidate, pos, direction, true);
                if (matches) {
                    return candidate;
                }
            }
        }

        return calculated;
    }

    private Vector2f calculate(BlockPos position, EnumFacing facing) {
        double x = position.getX() + 0.5D;
        double y = position.getY() + 0.5D;
        double z = position.getZ() + 0.5D;

        x += (double) facing.getDirectionVec().getX() * 0.5D;
        y += (double) facing.getDirectionVec().getY() * 0.5D;
        z += (double) facing.getDirectionVec().getZ() * 0.5D;

        Vec3 eye = mc.thePlayer.getPositionEyes(1.0F);
        double diffX = x - eye.xCoord;
        double diffY = y - eye.yCoord;
        double diffZ = z - eye.zCoord;
        double distance = Math.hypot(diffX, diffZ);
        float yaw = (float) (Math.atan2(diffZ, diffX) * (180.0D / Math.PI)) - 90.0F;
        float pitch = (float) (-(Math.atan2(diffY, distance) * (180.0D / Math.PI)));
        return new Vector2f(yaw, pitch);
    }

    private boolean overBlock(Vector2f rotation, BlockPos pos, EnumFacing facing, boolean strict) {
        Vec3 eye = mc.thePlayer.getPositionEyes(1.0F);
        Vec3 look = mc.thePlayer.getVectorForRotation(rotation.y, rotation.x);
        Vec3 end = eye.addVector(look.xCoord * 4.5D, look.yCoord * 4.5D, look.zCoord * 4.5D);
        MovingObjectPosition result = mc.theWorld.rayTraceBlocks(eye, end, false, true, false);

        if (result == null || result.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) {
            return false;
        }

        return result.getBlockPos().equals(pos) && (!strict || result.sideHit == facing);
    }

    private boolean isOnBlockEdge(float sensitivity) {
        if (!mc.thePlayer.onGround) {
            return false;
        }

        double posX = mc.thePlayer.posX;
        double posZ = mc.thePlayer.posZ;
        double relX = posX - Math.floor(posX);
        double relZ = posZ - Math.floor(posZ);

        double distToMinX = relX;
        double distToMaxX = 1.0D - relX;
        double distToMinZ = relZ;
        double distToMaxZ = 1.0D - relZ;

        double closestX = Math.min(distToMinX, distToMaxX);
        double closestZ = Math.min(distToMinZ, distToMaxZ);

        return Math.min(closestX, closestZ) <= sensitivity;
    }

    private static float random(float min, float max) {
        return min >= max ? min : RANDOM.nextFloat() * (max - min) + min;
    }

    private static double random(double min, double max) {
        return min >= max ? min : RANDOM.nextDouble() * (max - min) + min;
    }

    private static Vec3 getVec3(BlockPos pos, EnumFacing face) {
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;

        if (face != EnumFacing.UP && face != EnumFacing.DOWN) {
            y += 0.08D;
        } else {
            x += random(-0.3D, 0.3D);
            z += random(-0.3D, 0.3D);
        }

        if (face == EnumFacing.WEST || face == EnumFacing.EAST) {
            z += random(-0.3D, 0.3D);
        }

        if (face == EnumFacing.SOUTH || face == EnumFacing.NORTH) {
            x += random(-0.3D, 0.3D);
        }

        return new Vec3(x, y, z);
    }

    private static boolean isValidStack(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0 || !(stack.getItem() instanceof ItemBlock)) {
            return false;
        }

        String name = stack.getDisplayName();
        if (name != null && (name.contains("Click") || name.contains("点击"))) {
            return false;
        }

        Block block = ((ItemBlock) stack.getItem()).getBlock();
        if (block instanceof BlockSign || block instanceof BlockBanner) {
            return false;
        }

        if (block instanceof BlockFlower || block instanceof BlockBush || block instanceof BlockMushroom || block instanceof BlockCrops) {
            return false;
        }

        return !(block instanceof BlockSlab) && !BLACKLISTED_BLOCKS.contains(block);
    }

    @EventTarget
    public void onEspAge(TickEvent event) {
        if (event.getType() != EventType.PRE) {
            return;
        }
        espTrail.removeIf(box -> --box.life <= 0);
    }

    private void recordEspTrail() {
        if (blockPos == null || enumFacing == null) {
            return;
        }

        BlockPos placed = blockPos.offset(enumFacing);
        int idx = -1;
        for (int i = 0; i < espTrail.size(); i++) {
            if (espTrail.get(i).pos.equals(placed)) {
                idx = i;
                break;
            }
        }

        EspBox box = (idx >= 0) ? espTrail.remove(idx) : new EspBox(placed, ESP_LIFE);
        box.life = ESP_LIFE;
        espTrail.add(0, box);

        int max = Math.max(1, espCount.getValue().intValue());
        while (espTrail.size() > max) {
            espTrail.remove(espTrail.size() - 1);
        }
    }

    @EventTarget
    public void onRender3D(Render3DEvent event) {
        if (!esp.isEnabled() || mc.thePlayer == null || mc.theWorld == null) {
            return;
        }
        if (!espFill.isEnabled() && !espOutline.isEnabled()) {
            return;
        }

        List<EspBox> blocks = new ArrayList<>(espTrail);
        int max = Math.max(1, espCount.getValue().intValue());
        if (blocks.size() > max) {
            blocks = blocks.subList(0, max);
        }
        if (blocks.isEmpty()) {
            if (blockPos == null || enumFacing == null) {
                return;
            }
            blocks.add(new EspBox(blockPos.offset(enumFacing), ESP_LIFE));
        }

        Color base = espColor.getColor();
        double camX = mc.getRenderManager().renderPosX;
        double camY = mc.getRenderManager().renderPosY;
        double camZ = mc.getRenderManager().renderPosZ;

        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        GL11.glLineWidth(1.5F);

        for (int i = 0; i < blocks.size(); i++) {
            EspBox box = blocks.get(i);
            float lifeFrac = Math.max(0.0F, Math.min(1.0F, box.life / (float) ESP_LIFE));
            Color color = espSync.isEnabled() ? themeColor((int) (-i * indexMultiplier.getValue().floatValue())) : base;
            float r = color.getRed() / 255.0F;
            float g = color.getGreen() / 255.0F;
            float b = color.getBlue() / 255.0F;
            float baseA = espSync.isEnabled() ? 0.7F : 180.0F / 255.0F;
            float a = baseA * lifeFrac;

            if (espFill.isEnabled()) {
                GlStateManager.color(r, g, b, a);
                drawSolidBox(box.pos, camX, camY, camZ);
            }
            if (espOutline.isEnabled()) {
                GlStateManager.color(r, g, b, Math.min(1.0F, a * 1.6F));
                drawOutlinedBox(box.pos, camX, camY, camZ);
            }
        }

        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.enableCull();
        GL11.glLineWidth(1.0F);
        GlStateManager.popMatrix();
    }

    private static Color themeColor(int index) {
        Pair<Color, Color> colors = HUDMod.getClientColors();
        if (HUDMod.isRainbowTheme()) {
            return HUDMod.color1.getRainbow().getColor(index);
        }
        return ColorUtil.interpolateColorsBackAndForth(7, index, colors.getFirst(), colors.getSecond(), false);
    }

    private static void drawSolidBox(BlockPos pos, double camX, double camY, double camZ) {
        double minX = pos.getX() - camX;
        double minY = pos.getY() - camY;
        double minZ = pos.getZ() - camZ;
        double maxX = minX + 1.0D;
        double maxY = minY + 1.0D;
        double maxZ = minZ + 1.0D;

        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex3d(minX, minY, minZ);
        GL11.glVertex3d(maxX, minY, minZ);
        GL11.glVertex3d(maxX, minY, maxZ);
        GL11.glVertex3d(minX, minY, maxZ);
        GL11.glVertex3d(minX, maxY, minZ);
        GL11.glVertex3d(minX, maxY, maxZ);
        GL11.glVertex3d(maxX, maxY, maxZ);
        GL11.glVertex3d(maxX, maxY, minZ);
        GL11.glVertex3d(minX, minY, minZ);
        GL11.glVertex3d(minX, maxY, minZ);
        GL11.glVertex3d(maxX, maxY, minZ);
        GL11.glVertex3d(maxX, minY, minZ);
        GL11.glVertex3d(maxX, minY, minZ);
        GL11.glVertex3d(maxX, maxY, minZ);
        GL11.glVertex3d(maxX, maxY, maxZ);
        GL11.glVertex3d(maxX, minY, maxZ);
        GL11.glVertex3d(minX, minY, maxZ);
        GL11.glVertex3d(maxX, minY, maxZ);
        GL11.glVertex3d(maxX, maxY, maxZ);
        GL11.glVertex3d(minX, maxY, maxZ);
        GL11.glVertex3d(minX, minY, minZ);
        GL11.glVertex3d(minX, minY, maxZ);
        GL11.glVertex3d(minX, maxY, maxZ);
        GL11.glVertex3d(minX, maxY, minZ);
        GL11.glEnd();
    }

    private static void drawOutlinedBox(BlockPos pos, double camX, double camY, double camZ) {
        double minX = pos.getX() - camX;
        double minY = pos.getY() - camY;
        double minZ = pos.getZ() - camZ;
        double maxX = minX + 1.0D;
        double maxY = minY + 1.0D;
        double maxZ = minZ + 1.0D;

        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex3d(minX, minY, minZ);
        GL11.glVertex3d(maxX, minY, minZ);
        GL11.glVertex3d(maxX, minY, minZ);
        GL11.glVertex3d(maxX, minY, maxZ);
        GL11.glVertex3d(maxX, minY, maxZ);
        GL11.glVertex3d(minX, minY, maxZ);
        GL11.glVertex3d(minX, minY, maxZ);
        GL11.glVertex3d(minX, minY, minZ);
        GL11.glVertex3d(minX, minY, minZ);
        GL11.glVertex3d(minX, maxY, minZ);
        GL11.glVertex3d(maxX, minY, minZ);
        GL11.glVertex3d(maxX, maxY, minZ);
        GL11.glVertex3d(maxX, minY, maxZ);
        GL11.glVertex3d(maxX, maxY, maxZ);
        GL11.glVertex3d(minX, minY, maxZ);
        GL11.glVertex3d(minX, maxY, maxZ);
        GL11.glVertex3d(minX, maxY, minZ);
        GL11.glVertex3d(maxX, maxY, minZ);
        GL11.glVertex3d(maxX, maxY, minZ);
        GL11.glVertex3d(maxX, maxY, maxZ);
        GL11.glVertex3d(maxX, maxY, maxZ);
        GL11.glVertex3d(minX, maxY, maxZ);
        GL11.glVertex3d(minX, maxY, maxZ);
        GL11.glVertex3d(minX, maxY, minZ);
        GL11.glEnd();
    }

    @Override
    public void onEnable() {
        super.onEnable();
        if (mc.thePlayer != null) {
            oldSlot = mc.thePlayer.inventory.currentItem;
        }

        airTick = 0;
        blockPos = null;
        enumFacing = null;
        rotation = null;
        rotateCount = 0;
        espTrail.clear();
    }

    @Override
    public void onDisable() {
        if (mc.thePlayer != null) {
            boolean isHoldingShift = GameSettings.isKeyDown(mc.gameSettings.keyBindSneak);
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindSneak.getKeyCode(), isHoldingShift);

            if (oldSlot != -1) {
                mc.thePlayer.inventory.currentItem = oldSlot;
            }
        }

        yLevel = 0;
        espTrail.clear();
        super.onDisable();
    }

    private static final class EspBox {
        private final BlockPos pos;
        private int life;

        private EspBox(BlockPos pos, int life) {
            this.pos = pos;
            this.life = life;
        }
    }
}
